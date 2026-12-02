package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository

@Service
class CaseRefreshProcessor(
  private val caseRepository: CaseRepository,
  private val caseOrchestrationService: CaseMutationOrchestrationService,
  private val caseRefreshCompletionService: CaseRefreshCompletionService,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  private val failureClassifier: CaseRefreshFailureClassifier,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  fun process(claim: CaseRefreshRequestService.Claim): Result = when (val loadOutcome = loadProjection(claim)) {
    is LoadOutcome.Loaded -> complete(claim, loadOutcome.projection)
    is LoadOutcome.Failed -> when (loadOutcome.failure.category) {
      CaseRefreshFailureCategory.CORE_PERSON_RECORD_NOT_FOUND -> handleMissingCorePersonRecord(claim)
      else -> recordFailure(claim, loadOutcome.failure)
    }
    LoadOutcome.CaseNotFound -> {
      // the case was archived/deleted before processing; drop the request so it isn't reclaimed repeatedly
      caseRefreshRequestService.deleteOwnedRequest(claim)
      Result.CaseNotFound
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
  ): Result = try {
    when (caseRefreshCompletionService.completeRefresh(claim, projection)) {
      CaseRefreshCompletionService.Result.APPLIED -> Result.Refreshed
      CaseRefreshCompletionService.Result.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
      CaseRefreshCompletionService.Result.IGNORED_CASE_NOT_FOUND -> Result.CaseNotFound
    }
  } catch (exception: Exception) {
    log.error("Unexpected error completing Case projection refresh [caseId={}]", claim.caseId, exception)
    recordFailure(claim, failureClassifier.unexpected(exception))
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
  ): Result = when (caseRefreshRequestService.recordFailure(claim, failure)) {
    CaseRefreshRequestService.FailureDisposition.HANDLED -> Result.Failed
    CaseRefreshRequestService.FailureDisposition.IGNORED_STALE_CLAIM -> Result.IgnoredStaleClaim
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
}
