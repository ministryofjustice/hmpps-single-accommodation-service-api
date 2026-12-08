package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshCompletionMonitor
import java.time.Duration

@Service
class CaseRefreshProcessor(
  private val caseRepository: CaseRepository,
  private val caseOrchestrationService: CaseMutationOrchestrationService,
  private val caseRefreshCompletionService: CaseRefreshCompletionService,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  private val failureClassifier: CaseRefreshFailureClassifier,
  private val caseRefreshCompletionMonitor: CaseRefreshCompletionMonitor,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  @Suppress("TooGenericExceptionCaught")
  fun process(claim: CaseRefreshRequestService.Claim): Result {
    val telemetry = CompletionTelemetry()
    return try {
      val (loadOutcome, loadDuration) = measureDuration { loadProjection(claim) }
      telemetry.loadDuration = loadDuration

      when (loadOutcome) {
        is LoadOutcome.Loaded -> {
          val (result, completeDuration) = measureDuration { complete(claim, loadOutcome.projection, telemetry) }
          telemetry.completeDuration = completeDuration
          telemetry.result = result
          result
        }

        is LoadOutcome.Failed -> {
          telemetry.failure = loadOutcome.failure
          val (result, completeDuration) = measureDuration {
            when (loadOutcome.failure.category) {
              CaseRefreshFailureCategory.CORE_PERSON_RECORD_NOT_FOUND -> {
                telemetry.willRetry = false
                handleMissingCorePersonRecord(claim)
              }
              else -> recordFailure(claim, loadOutcome.failure, telemetry)
            }
          }
          telemetry.completeDuration = completeDuration
          telemetry.result = result
          result
        }

        LoadOutcome.CaseNotFound -> {
          // the case was archived/deleted before processing; drop the request so it isn't reclaimed repeatedly
          val (_, completeDuration) = measureDuration { caseRefreshRequestService.deleteOwnedRequest(claim) }
          telemetry.completeDuration = completeDuration
          telemetry.result = Result.CaseNotFound
          Result.CaseNotFound
        }
      }
    } catch (exception: Exception) {
      telemetry.result = Result.Failed
      telemetry.failure = telemetry.failure ?: failureClassifier.unexpected(exception)
      throw exception
    } finally {
      caseRefreshCompletionMonitor.publishCompleted(
        CaseRefreshCompletionMonitor.Completion(
          claim = claim,
          outcome = telemetry.result.toMonitorOutcome(),
          failure = telemetry.failure,
          willRetry = telemetry.willRetry,
          loadDuration = telemetry.loadDuration,
          transactionDuration = telemetry.completeDuration,
        ),
      )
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
    telemetry: CompletionTelemetry,
  ): Result = try {
    when (caseRefreshCompletionService.completeRefresh(claim, projection)) {
      CaseRefreshCompletionService.Result.APPLIED -> Result.Refreshed
      CaseRefreshCompletionService.Result.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
      CaseRefreshCompletionService.Result.IGNORED_CASE_NOT_FOUND -> Result.CaseNotFound
    }
  } catch (exception: Exception) {
    log.error("Unexpected error completing Case projection refresh [caseId={}]", claim.caseId, exception)
    val failure = failureClassifier.unexpected(exception)
    telemetry.failure = failure
    recordFailure(claim, failure, telemetry)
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
    telemetry: CompletionTelemetry,
  ): Result {
    val outcome = caseRefreshRequestService.recordFailureWithOutcome(claim, failure)
    telemetry.willRetry = outcome.willRetry
    return when (outcome.disposition) {
      CaseRefreshRequestService.FailureDisposition.HANDLED -> Result.Failed
      CaseRefreshRequestService.FailureDisposition.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
    }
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

  private data class CompletionTelemetry(
    var result: Result? = null,
    var failure: CaseRefreshFailure? = null,
    var willRetry: Boolean? = null,
    var loadDuration: Duration = Duration.ZERO,
    var completeDuration: Duration = Duration.ZERO,
  )

  private fun Result?.toMonitorOutcome(): CaseRefreshCompletionMonitor.Outcome = when (this) {
    Result.Refreshed -> CaseRefreshCompletionMonitor.Outcome.REFRESHED
    Result.Failed -> CaseRefreshCompletionMonitor.Outcome.FAILED
    Result.IgnoredStaleClaim -> CaseRefreshCompletionMonitor.Outcome.IGNORED_STALE_CLAIM
    Result.CaseNotFound -> CaseRefreshCompletionMonitor.Outcome.CASE_NOT_FOUND
    null -> CaseRefreshCompletionMonitor.Outcome.UNKNOWN
  }

  private fun <T> measureDuration(block: () -> T): Pair<T, Duration> {
    val startedAt = System.nanoTime()
    val result = block()
    return result to Duration.ofNanos(System.nanoTime() - startedAt)
  }
}
