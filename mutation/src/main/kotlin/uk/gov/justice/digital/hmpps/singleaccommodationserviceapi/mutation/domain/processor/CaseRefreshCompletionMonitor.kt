package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshFailure
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshRequestService
import java.time.Duration

private const val MILLIS_PER_SECOND = 1000.0

@Component
class CaseRefreshCompletionMonitor(
  private val telemetryService: TelemetryService,
) {
  @Scheduled(cron = $$"${case-refresh.completion-monitor.cron}", zone = $$"${case-refresh.completion-monitor.zone}")
  @SchedulerLock(
    name = "CaseRefreshCompletionMonitor",
    lockAtMostFor = $$"${shedlock.case-refresh-completion-monitor.lock-at-most-for}",
    lockAtLeastFor = $$"${shedlock.case-refresh-completion-monitor.lock-at-least-for}",
  )
  fun publishHeartbeat() {
    telemetryService.trackEvent(name = "CaseRefreshCompletionMonitor")
  }

  fun publishCompleted(completion: Completion) {
    telemetryService.trackEvent(
      name = "CaseRefreshCompleted",
      properties = mapOf(
        "outcome" to completion.outcome.name,
        "priority" to completion.claim.priority.name,
        "failureCategory" to completion.failure?.category?.name,
        "failedUpstreamCalls" to completion.failure?.upstreamCallKeys?.joinToString(","),
        "willRetry" to completion.willRetry?.toString(),
        "reclaimedAbandoned" to completion.claim.reclaimedAbandoned.toString(),
      ),
      measurements = mapOf(
        "attemptNumber" to (completion.claim.attemptCount + 1).toDouble(),
        "queueWaitSeconds" to completion.claim.queueWaitSeconds(),
        "queueAgeSeconds" to completion.claim.queueAgeSeconds(),
        "loadDataMillis" to completion.loadDuration.toMillis().toDouble(),
        "transactionMillis" to completion.transactionDuration.toMillis().toDouble(),
        "processingMillis" to (completion.loadDuration + completion.transactionDuration).toMillis().toDouble(),
      ),
    )
  }

  data class Completion(
    val claim: CaseRefreshRequestService.Claim,
    val outcome: Outcome,
    val failure: CaseRefreshFailure? = null,
    val willRetry: Boolean? = null,
    val loadDuration: Duration = Duration.ZERO,
    val transactionDuration: Duration = Duration.ZERO,
  )

  enum class Outcome {
    REFRESHED,
    FAILED,
    IGNORED_STALE_CLAIM,
    CASE_NOT_FOUND,
    UNKNOWN,
  }

  private fun CaseRefreshRequestService.Claim.queueWaitSeconds(): Double {
    val queuedFrom = nextAttemptAt ?: requestedAt
    val queueWaitMillis = Duration.between(queuedFrom, claimedAt).toMillis().coerceAtLeast(0L)
    return queueWaitMillis / MILLIS_PER_SECOND
  }

  private fun CaseRefreshRequestService.Claim.queueAgeSeconds(): Double {
    val queueAgeMillis = Duration.between(requestedAt, claimedAt).toMillis().coerceAtLeast(0L)
    return queueAgeMillis / MILLIS_PER_SECOND
  }
}
