package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshRequestEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshRequestStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRefreshRequestRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.*

@Service
class CaseRefreshRequestService(
  private val caseRefreshRequestRepository: CaseRefreshRequestRepository,
  private val lifecycleService: CaseRefreshRequestLifecycleService,
  private val retryPolicy: CaseRefreshRetryPolicy,
  private val telemetryService: TelemetryService,
  private val clock: Clock,
) {

  private val log = LoggerFactory.getLogger(this.javaClass)

  @Transactional
  fun requestLiveRefresh(caseId: UUID) {
    log.info("Requesting refresh for case [id=$caseId]")
    caseRefreshRequestRepository.upsertRequests(
      caseIds = arrayOf(caseId),
      priority = CaseRefreshPriority.LIVE,
      requestedAt = Instant.now(clock),
      resetExistingAttempts = false,
    )
    trackRequestsReceived(CaseRefreshPriority.LIVE, caseIdCount = 1)
  }

  @Transactional
  fun requestBulkRefresh(caseIds: List<UUID>, resetExistingAttempts: Boolean = false) {
    if (caseIds.isEmpty()) return
    val distinctCaseIds = caseIds.distinct().toTypedArray()
    val requestedAt = Instant.now(clock)
    if (resetExistingAttempts) {
      caseRefreshRequestRepository.upsertRequests(
        caseIds = distinctCaseIds,
        priority = CaseRefreshPriority.BULK,
        requestedAt = requestedAt,
        resetExistingAttempts = true,
      )
    } else {
      caseRefreshRequestRepository.insertBulkRequests(distinctCaseIds, CaseRefreshPriority.BULK, requestedAt)
    }
    trackRequestsReceived(CaseRefreshPriority.BULK, caseIdCount = distinctCaseIds.size)
  }

  @Transactional
  fun replayFailedRequests(): Int = caseRefreshRequestRepository.replayFailedRequests(
    nextAttemptAt = Instant.now(clock),
  )

  @Transactional
  fun claimPending(maxRequests: Int, abandonedClaimTimeout: Duration): List<Claim> {
    val claimedAt = Instant.now(clock)
    return caseRefreshRequestRepository.findClaimable(
      pendingStatus = CaseRefreshRequestStatus.PENDING,
      processingStatus = CaseRefreshRequestStatus.PROCESSING,
      livePriority = CaseRefreshPriority.LIVE,
      now = claimedAt,
      abandonedClaimedBefore = claimedAt.minus(abandonedClaimTimeout),
      pageable = PageRequest.of(0, maxRequests),
    ).map { request ->
      val claimId = UUID.randomUUID()
      // if status is PROCESSING then its a previously abandoned claim that we are reclaiming
      val reclaimedAbandoned = request.status == CaseRefreshRequestStatus.PROCESSING
      lifecycleService.claim(request, claimId, claimedAt)
      Claim(
        caseId = request.caseId,
        generation = request.generation,
        claimId = claimId,
        priority = request.priority,
        requestedAt = request.requestedAt,
        nextAttemptAt = request.nextAttemptAt,
        claimedAt = claimedAt,
        attemptCount = request.attemptCount,
        reclaimedAbandoned = reclaimedAbandoned,
      )
    }
  }

  @Transactional
  fun findOwnedRequest(claim: Claim): CaseRefreshRequestEntity? {
    val request = caseRefreshRequestRepository.findByCaseId(claim.caseId) ?: return null
    return request.takeIf { lifecycleService.isOwnedBy(it, claim) }
  }

  @Transactional
  fun deleteOwnedRequest(claim: Claim) {
    findOwnedRequest(claim)?.let { caseRefreshRequestRepository.delete(it) }
  }

  @Transactional
  fun deleteOwnedRequestOrReleaseForNewerGeneration(
    claim: Claim,
  ): FailureDisposition = when (val request = findOwnedRequest(claim)) {
    null -> FailureDisposition.IGNORED_STALE_CLAIM

    else -> {
      if (request.generation != claim.generation) {
        lifecycleService.releaseForNewerGeneration(request)
      } else {
        caseRefreshRequestRepository.delete(request)
      }
      FailureDisposition.HANDLED
    }
  }

  @Transactional
  fun recordFailure(
    claim: Claim,
    failure: CaseRefreshFailure,
  ): FailureDisposition = recordFailureWithOutcome(claim, failure).disposition

  @Transactional
  fun recordFailureWithOutcome(
    claim: Claim,
    failure: CaseRefreshFailure,
  ): FailureRecordingOutcome = when (val request = findOwnedRequest(claim)) {
    null ->
      FailureDisposition.IGNORED_STALE_CLAIM
        .asOutcome()

    else -> {
      if (request.generation != claim.generation) {
        lifecycleService.releaseForNewerGeneration(request)
        FailureDisposition.HANDLED.asOutcome()
      } else {
        val failedAt = Instant.now(clock)
        when (val decision = retryPolicy.decide(failure, request.attemptCount, failedAt)) {
          is CaseRefreshRetryDecision.RetryAt -> {
            lifecycleService.scheduleRetry(request, failure.category, failure.detail, decision.nextAttemptAt)
            FailureDisposition.HANDLED.asOutcome(willRetry = true)
          }

          CaseRefreshRetryDecision.FailPermanently -> {
            lifecycleService.failPermanently(request, failure.category, failure.detail, failedAt)
            FailureDisposition.HANDLED.asOutcome(willRetry = false)
          }
        }
      }
    }
  }

  private fun trackRequestsReceived(priority: CaseRefreshPriority, caseIdCount: Int) {
    telemetryService.trackEvent(
      name = "CaseRefreshRequestsReceived",
      properties = mapOf("priority" to priority.name),
      measurements = mapOf("caseIds" to caseIdCount.toDouble()),
    )
  }

  data class Claim(
    val caseId: UUID,
    val generation: Long,
    val claimId: UUID,
    val priority: CaseRefreshPriority,
    val requestedAt: Instant,
    val nextAttemptAt: Instant?,
    val claimedAt: Instant,
    val attemptCount: Int,
    val reclaimedAbandoned: Boolean,
  )

  enum class FailureDisposition {
    HANDLED,
    IGNORED_STALE_CLAIM,
  }

  data class FailureRecordingOutcome(
    val disposition: FailureDisposition,
    val willRetry: Boolean?,
  )

  private fun FailureDisposition.asOutcome(willRetry: Boolean? = null) = FailureRecordingOutcome(
    disposition = this,
    willRetry = willRetry,
  )
}
