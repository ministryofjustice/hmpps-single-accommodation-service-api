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

  @Suppress("TooGenericExceptionCaught")
  fun process(claim: CaseRefreshRequestService.Claim): Result {
    var loadDuration = Duration.ZERO
    var completeDuration = Duration.ZERO
    var failure: CaseRefreshFailure? = null
    var willRetry: Boolean? = null
    return try {
      val (loadOutcome, measuredLoadDuration) = measureDuration { loadProjection(claim) }
      loadDuration = measuredLoadDuration

      when (loadOutcome) {
        is LoadOutcome.Loaded -> {
          val (completionOutcome, measuredCompleteDuration) = measureDuration {
            complete(claim, loadOutcome.projection)
          }
          val result = completionOutcome.result
          failure = completionOutcome.failure
          willRetry = completionOutcome.willRetry
          completeDuration = measuredCompleteDuration
          trackCompleted(claim, result, failure, willRetry, loadDuration, completeDuration)
          result
        }

        is LoadOutcome.Failed -> {
          failure = loadOutcome.failure
          val result = when (loadOutcome.failure.category) {
            CaseRefreshFailureCategory.CORE_PERSON_RECORD_NOT_FOUND -> {
              willRetry = false
              handleMissingCorePersonRecord(claim)
            }
            else -> recordFailure(claim, loadOutcome.failure).also { willRetry = it.willRetry }.result
          }
          trackCompleted(claim, result, failure, willRetry, loadDuration, completeDuration)
          result
        }

        LoadOutcome.CaseNotFound -> {
          // the case was archived/deleted before processing; drop the request so it isn't reclaimed repeatedly
          caseRefreshRequestService.deleteOwnedRequest(claim)
          trackCompleted(claim, Result.CaseNotFound, failure, willRetry, loadDuration, completeDuration)
          Result.CaseNotFound
        }
      }
    } catch (exception: Exception) {
      failure = failure ?: failureClassifier.unexpected(exception)
      trackCompleted(claim, Result.Failed, failure, willRetry, loadDuration, completeDuration)
      throw exception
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
  ): CompletionOutcome = try {
    val result = when (caseRefreshCompletionService.completeRefresh(claim, projection)) {
      CaseRefreshCompletionService.Result.APPLIED -> Result.Refreshed
      CaseRefreshCompletionService.Result.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
      CaseRefreshCompletionService.Result.IGNORED_CASE_NOT_FOUND -> Result.CaseNotFound
    }
    CompletionOutcome(result = result)
  } catch (exception: Exception) {
    log.error("Unexpected error completing Case projection refresh [caseId={}]", claim.caseId, exception)
    val failure = failureClassifier.unexpected(exception)
    val recordFailureResult = recordFailure(claim, failure)
    CompletionOutcome(
      result = recordFailureResult.result,
      failure = failure,
      willRetry = recordFailureResult.willRetry,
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
  ): RecordFailureResult {
    val outcome = caseRefreshRequestService.recordFailureWithOutcome(claim, failure)
    val result = when (outcome.disposition) {
      CaseRefreshRequestService.FailureDisposition.HANDLED -> Result.Failed
      CaseRefreshRequestService.FailureDisposition.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
    }
    return RecordFailureResult(result = result, willRetry = outcome.willRetry)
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

  private data class RecordFailureResult(
    val result: Result,
    val willRetry: Boolean?,
  )

  private data class CompletionOutcome(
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
          ?.takeIf { it.isNotEmpty() }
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

  private fun CaseRefreshRequestService.Claim.queueWaitSeconds(): Double {
    val queuedFrom = nextAttemptAt ?: requestedAt
    val queueWaitMillis = Duration.between(queuedFrom, claimedAt).toMillis().coerceAtLeast(0L)
    return queueWaitMillis / MILLIS_PER_SECOND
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
