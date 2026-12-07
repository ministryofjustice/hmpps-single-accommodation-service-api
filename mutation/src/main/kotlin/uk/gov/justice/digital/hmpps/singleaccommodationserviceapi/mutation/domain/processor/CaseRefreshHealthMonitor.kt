package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import java.time.Clock
import java.time.Duration
import java.time.Instant

@Component
class CaseRefreshHealthMonitor(
  private val caseRepository: CaseRepository,
  private val telemetryService: TelemetryService,
  private val clock: Clock,
) {
  @Scheduled(cron = $$"${case-refresh.health-monitor.cron}", zone = $$"${case-refresh.health-monitor.zone}")
  @SchedulerLock(
    name = "CaseRefreshHealthMonitor",
    lockAtMostFor = $$"${shedlock.case-refresh-health-monitor.lock-at-most-for}",
    lockAtLeastFor = $$"${shedlock.case-refresh-health-monitor.lock-at-least-for}",
  )
  fun publishHealth() {
    val now = Instant.now(clock)
    val freshness = caseRepository.findCaseFreshness(
      now = now,
      oneDayAgo = now.minus(Duration.ofDays(1)),
      sevenDaysAgo = now.minus(Duration.ofDays(7)),
    )

    telemetryService.trackEvent(
      name = "CaseRefreshHealth",
      measurements = mapOf(
        "cases" to freshness.getCases().toDouble(),
        "neverRefreshed" to freshness.getNeverRefreshed().toDouble(),
        "refreshedWithin1Day" to freshness.getRefreshedWithin1Day().toDouble(),
        "refreshed1To7DaysAgo" to freshness.getRefreshed1To7DaysAgo().toDouble(),
        "refreshedOver7DaysAgo" to freshness.getRefreshedOver7DaysAgo().toDouble(),
        "oldestRefreshAgeSeconds" to freshness.getOldestRefreshAgeSeconds(),
      ),
    )
  }
}
