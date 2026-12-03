package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.config.MutableTestClock
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshHealthMonitor
import java.time.Duration
import java.time.Instant

class CaseRefreshHealthMonitorIT : IntegrationTestBase() {

  @Autowired
  private lateinit var caseRefreshHealthMonitor: CaseRefreshHealthMonitor

  @Autowired
  private lateinit var clock: MutableTestClock

  private val now = Instant.parse("2026-11-18T10:00:00Z")
  private var savedCases = 0

  @BeforeEach
  fun setup() {
    clock.freezeAt(now)
  }

  @AfterEach
  fun teardown() {
    clock.reset()
  }

  @Test
  fun `sends zero counts when there are no cases`() {
    caseRefreshHealthMonitor.publishHealth()

    val event = testTelemetryService.events.single()
    assertThat(event.name).isEqualTo("CaseRefreshHealth")
    assertThat(event.measurements).hasSize(6)
    assertThat(event.measurements.values).containsOnly(0.0)
  }

  @Test
  fun `counts cases by how long ago they were last refreshed`() {
    saveCase(lastRefreshedAt = null)
    saveCase(lastRefreshedAt = null)
    saveCase(lastRefreshedAt = now.minus(Duration.ofHours(1)))
    saveCase(lastRefreshedAt = now.minus(Duration.ofDays(1)))
    saveCase(lastRefreshedAt = now.minus(Duration.ofDays(3)))
    saveCase(lastRefreshedAt = now.minus(Duration.ofDays(7)))
    saveCase(lastRefreshedAt = now.minus(Duration.ofDays(10)))

    caseRefreshHealthMonitor.publishHealth()

    assertThat(testTelemetryService.events.single().measurements).containsExactlyInAnyOrderEntriesOf(
      mapOf(
        "cases" to 7.0,
        "neverRefreshed" to 2.0,
        "refreshedWithin1Day" to 2.0,
        "refreshed1To7DaysAgo" to 2.0,
        "refreshedOver7DaysAgo" to 1.0,
        "oldestRefreshAgeSeconds" to Duration.ofDays(10).seconds.toDouble(),
      ),
    )
  }

  @Test
  fun `excludes archived cases`() {
    saveCase(lastRefreshedAt = now.minus(Duration.ofHours(1)))
    saveCase(lastRefreshedAt = null, archived = true)
    saveCase(lastRefreshedAt = now.minus(Duration.ofDays(10)), archived = true)

    caseRefreshHealthMonitor.publishHealth()

    assertThat(testTelemetryService.events.single().measurements).containsAllEntriesOf(
      mapOf(
        "cases" to 1.0,
        "neverRefreshed" to 0.0,
        "refreshedWithin1Day" to 1.0,
        "refreshedOver7DaysAgo" to 0.0,
        "oldestRefreshAgeSeconds" to Duration.ofHours(1).seconds.toDouble(),
      ),
    )
  }

  private fun saveCase(lastRefreshedAt: Instant?, archived: Boolean = false) {
    caseRepository.save(
      buildCaseEntity(lastRefreshedAt = lastRefreshedAt, archived = archived) {
        withCrn("CRN${++savedCases}")
      },
    )
  }
}
