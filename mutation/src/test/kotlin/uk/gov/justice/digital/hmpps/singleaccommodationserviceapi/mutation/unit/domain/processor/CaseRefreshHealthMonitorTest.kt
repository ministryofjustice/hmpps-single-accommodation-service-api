package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.domain.processor

import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseFreshnessRow
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshHealthMonitor
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@ExtendWith(MockKExtension::class)
class CaseRefreshHealthMonitorTest {

  @MockK
  lateinit var caseRepository: CaseRepository

  @MockK
  lateinit var telemetryService: TelemetryService

  private val now = Instant.parse("2026-11-18T10:00:00Z")
  private val events = mutableListOf<TrackedEvent>()

  private lateinit var monitor: CaseRefreshHealthMonitor

  @BeforeEach
  fun setUp() {
    every { telemetryService.trackEvent(any(), any(), any()) } answers {
      events.add(TrackedEvent(firstArg(), secondArg(), thirdArg()))
    }
    monitor = CaseRefreshHealthMonitor(
      caseRepository = caseRepository,
      telemetryService = telemetryService,
      clock = Clock.fixed(now, ZoneOffset.UTC),
    )
  }

  @Test
  fun `maps the case refresh health to measurements`() {
    every { caseRepository.findCaseFreshness(any(), any(), any()) } returns caseFreshnessRow(
      cases = 10,
      neverRefreshed = 1,
      refreshedWithin1Day = 2,
      refreshed1To7DaysAgo = 3,
      refreshedOver7DaysAgo = 4,
      oldestRefreshAgeSeconds = 864000.5,
    )

    monitor.publishHealth()

    val event = events.single()
    assertThat(event.name).isEqualTo("CaseRefreshHealth")
    assertThat(event.properties).isEmpty()
    assertThat(event.measurements).containsExactlyInAnyOrderEntriesOf(
      mapOf(
        "cases" to 10.0,
        "neverRefreshed" to 1.0,
        "refreshedWithin1Day" to 2.0,
        "refreshed1To7DaysAgo" to 3.0,
        "refreshedOver7DaysAgo" to 4.0,
        "oldestRefreshAgeSeconds" to 864000.5,
      ),
    )
  }

  @Test
  fun `asks the repository for cases refreshed within one and seven days of now`() {
    every { caseRepository.findCaseFreshness(any(), any(), any()) } returns caseFreshnessRow()

    monitor.publishHealth()

    verify {
      caseRepository.findCaseFreshness(
        now = now,
        oneDayAgo = Instant.parse("2026-11-17T10:00:00Z"),
        sevenDaysAgo = Instant.parse("2026-11-11T10:00:00Z"),
      )
    }
  }

  private fun caseFreshnessRow(
    cases: Long = 0,
    neverRefreshed: Long = 0,
    refreshedWithin1Day: Long = 0,
    refreshed1To7DaysAgo: Long = 0,
    refreshedOver7DaysAgo: Long = 0,
    oldestRefreshAgeSeconds: Double = 0.0,
  ) = mockk<CaseFreshnessRow> {
    every { getCases() } returns cases
    every { getNeverRefreshed() } returns neverRefreshed
    every { getRefreshedWithin1Day() } returns refreshedWithin1Day
    every { getRefreshed1To7DaysAgo() } returns refreshed1To7DaysAgo
    every { getRefreshedOver7DaysAgo() } returns refreshedOver7DaysAgo
    every { getOldestRefreshAgeSeconds() } returns oldestRefreshAgeSeconds
  }

  private data class TrackedEvent(
    val name: String,
    val properties: Map<String, String?>,
    val measurements: Map<String, Double?>,
  )
}
