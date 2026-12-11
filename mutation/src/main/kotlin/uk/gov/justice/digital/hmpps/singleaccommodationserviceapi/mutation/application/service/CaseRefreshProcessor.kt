package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import java.time.Clock
import java.time.Duration
import java.time.Instant

@Service
class CaseRefreshProcessor(
  private val caseRepository: CaseRepository,
  private val caseOrchestrationService: CaseMutationOrchestrationService,
  private val caseRefreshCompletionService: CaseRefreshCompletionService,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  private val failureClassifier: CaseRefreshFailureClassifier,
  private val telemetryService: TelemetryService,
  private val clock: Clock,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  fun process(claim: CaseRefreshRequestService.Claim): Result {
    val (loadOutcome, loadDuration) = measureDuration { loadProjection(claim) }
    val (outcome, completeDuration) = measureDuration { handle(claim, loadOutcome) }
    trackCompleted(claim, outcome.result, outcome.failure, outcome.willRetry, loadDuration, completeDuration)
    return outcome.result
  }

  private fun handle(
    claim: CaseRefreshRequestService.Claim,
    loadOutcome: LoadOutcome,
  ): ProcessOutcome = when (loadOutcome) {
    is LoadOutcome.Loaded -> complete(claim, loadOutcome.projection)
    is LoadOutcome.Failed -> when (loadOutcome.failure.category) {
      CaseRefreshFailureCategory.CORE_PERSON_RECORD_NOT_FOUND ->
        ProcessOutcome(handleMissingCorePersonRecord(claim), failure = loadOutcome.failure, willRetry = false)

      else -> recordFailure(claim, loadOutcome.failure)
    }

    LoadOutcome.CaseNotFound -> {
      // the case was archived/deleted before processing; drop the request so it isn't reclaimed repeatedly
      caseRefreshRequestService.deleteOwnedRequest(claim)
      ProcessOutcome(Result.CaseNotFound)
    }
  }

  // Resilience boundary: any unexpected failure is classified and recorded rather than propagated
  @Suppress("TooGenericExceptionCaught")
  private fun loadProjection(claim: CaseRefreshRequestService.Claim): LoadOutcome = try {
    val caseEntity = caseRepository.findWithIdentifiersById(claim.caseId)
      ?: return LoadOutcome.CaseNotFound
    val crn = caseEntity.latestCrn()
    val orchestrationResult = caseOrchestrationService.getCurrentCaseResult(
      crn = crn,
      prisonNumber = caseEntity.latestPrisonNumber(),
    )

    if (orchestrationResult.upstreamFailures.isEmpty()) {
      LoadOutcome.Loaded(orchestrationResult.data)
    } else {
      log.warn(
        "Unable to refresh Case projection [caseId={}, crn={}, failedCalls={}]",
        claim.caseId,
        crn,
        orchestrationResult.upstreamFailures.map { it.callKey },
      )
      LoadOutcome.Failed(failureClassifier.classify(orchestrationResult.upstreamFailures))
    }
  } catch (exception: Exception) {
    log.error("Unexpected error loading Case projection [caseId={}]", claim.caseId, exception)
    LoadOutcome.Failed(failureClassifier.unexpected(exception))
  }

  // Resilience boundary: any unexpected failure is classified and recorded rather than propagated
  @Suppress("TooGenericExceptionCaught")
  private fun complete(
    claim: CaseRefreshRequestService.Claim,
    projection: CaseMutationOrchestrationDto,
  ): ProcessOutcome = try {
    val result = when (caseRefreshCompletionService.completeRefresh(claim, projection)) {
      CaseRefreshCompletionService.Result.APPLIED -> Result.Refreshed
      CaseRefreshCompletionService.Result.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
      CaseRefreshCompletionService.Result.IGNORED_CASE_NOT_FOUND -> Result.CaseNotFound
    }
    ProcessOutcome(result = result)
  } catch (exception: Exception) {
    log.error("Unexpected error completing Case projection refresh [caseId={}]", claim.caseId, exception)
    val failure = failureClassifier.unexpected(exception)
    val outcome = recordFailure(claim, failure)
    ProcessOutcome(
      result = outcome.result,
      failure = failure,
      willRetry = outcome.willRetry,
    )
  }

  private fun handleMissingCorePersonRecord(claim: CaseRefreshRequestService.Claim): Result = when (
    caseRefreshRequestService.deleteOwnedRequestOrReleaseForNewerGeneration(claim)
  ) {
    CaseRefreshRequestService.FailureDisposition.HANDLED -> {
      log.info("Treating case refresh as CaseNotFound after CPR returned 404 caseId={}", claim.caseId)
      Result.CaseNotFound
    }
    CaseRefreshRequestService.FailureDisposition.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
  }

  private fun recordFailure(
    claim: CaseRefreshRequestService.Claim,
    failure: CaseRefreshFailure,
  ): ProcessOutcome {
    val outcome = caseRefreshRequestService.recordFailure(claim, failure)
    val result = when (outcome.disposition) {
      CaseRefreshRequestService.FailureDisposition.HANDLED -> Result.Failed
      CaseRefreshRequestService.FailureDisposition.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
    }
    return ProcessOutcome(result = result, failure = failure, willRetry = outcome.willRetry)
  }

  sealed interface Result {
    data object Refreshed : Result
    data object Failed : Result
    data object IgnoredStaleClaim : Result
    data object CaseNotFound : Result
  }

  private sealed interface LoadOutcome {
    data class Loaded(val projection: CaseMutationOrchestrationDto) : LoadOutcome
    data class Failed(val failure: CaseRefreshFailure) : LoadOutcome
    data object CaseNotFound : LoadOutcome
  }

  private data class ProcessOutcome(
    val result: Result,
    val failure: CaseRefreshFailure? = null,
    val willRetry: Boolean? = null,
  )

  private fun <T> measureDuration(block: () -> T): Pair<T, Duration> {
    val startedAt = System.nanoTime()
    val result = block()
    return result to Duration.ofNanos(System.nanoTime() - startedAt)
  }

  private fun trackCompleted(
    claim: CaseRefreshRequestService.Claim,
    result: Result,
    failure: CaseRefreshFailure?,
    willRetry: Boolean?,
    loadDuration: Duration,
    completeDuration: Duration,
  ) {
    telemetryService.trackEvent(
      name = "CaseRefreshCompleted",
      properties = mapOf(
        "outcome" to result.toTelemetryOutcome(),
        "priority" to claim.priority.name,
        "failureCategory" to failure.takeIf { result == Result.Failed }?.category?.name,
        "failedUpstreamCalls" to failure?.upstreamCallKeys
          ?.takeIf { result == Result.Failed && it.isNotEmpty() }
          ?.sorted()
          ?.joinToString(","),
        "willRetry" to willRetry.takeIf { result == Result.Failed }?.toString(),
        "reclaimedAbandoned" to claim.reclaimedAbandoned.toString(),
      ),
      measurements = mapOf(
        "attemptNumber" to (claim.attemptCount + 1).toDouble(),
        "queueWaitSeconds" to claim.queueWaitSeconds(),
        "endToEndSeconds" to endToEndSeconds(claim, result),
        "loadDataMillis" to loadDuration.toMillis().toDouble(),
        "transactionMillis" to completeDuration.toMillis().toDouble(),
        "processingMillis" to (loadDuration + completeDuration).toMillis().toDouble(),
      ),
    )
  }

  private fun Result.toTelemetryOutcome(): String = when (this) {
    Result.Refreshed -> "REFRESHED"
    Result.Failed -> "FAILED"
    Result.IgnoredStaleClaim -> "IGNORED_STALE_CLAIM"
    Result.CaseNotFound -> "CASE_NOT_FOUND"
  }

  private fun CaseRefreshRequestService.Claim.queueWaitSeconds(): Double? = nextAttemptAt?.let {
    Duration.between(it, claimedAt).toMillis().coerceAtLeast(0L) / MILLIS_PER_SECOND
  }

  private fun endToEndSeconds(claim: CaseRefreshRequestService.Claim, result: Result): Double? {
    if (result != Result.Refreshed) return null

    val endToEndMillis = Duration.between(claim.requestedAt, Instant.now(clock)).toMillis().coerceAtLeast(0L)
    return endToEndMillis / MILLIS_PER_SECOND
  }

  private companion object {
    const val MILLIS_PER_SECOND = 1000.0
  }
}
