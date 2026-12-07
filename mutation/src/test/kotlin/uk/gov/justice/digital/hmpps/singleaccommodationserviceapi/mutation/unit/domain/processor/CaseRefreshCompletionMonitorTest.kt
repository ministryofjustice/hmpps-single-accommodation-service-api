package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.domain.processor

import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshFailure
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshRequestService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshCompletionMonitor
import java.time.Duration
import java.time.Instant
import java.util.UUID

@ExtendWith(MockKExtension::class)
class CaseRefreshCompletionMonitorTest {

  @MockK
  lateinit var telemetryService: TelemetryService

  private val now = Instant.parse("2026-07-20T10:00:00Z")
  private val events = mutableListOf<TrackedEvent>()

  private lateinit var monitor: CaseRefreshCompletionMonitor

  @BeforeEach
  fun setUp() {
    every { telemetryService.trackEvent(any(), any(), any()) } answers {
      events += TrackedEvent(
        name = firstArg(),
        properties = secondArg(),
        measurements = thirdArg(),
      )
    }
    monitor = CaseRefreshCompletionMonitor(telemetryService)
  }

  @Test
  fun `publishes completion monitor heartbeat event`() {
    monitor.publishHeartbeat()

    val event = events.single()
    assertThat(event.name).isEqualTo("CaseRefreshCompletionMonitor")
    assertThat(event.properties).isEmpty()
    assertThat(event.measurements).isEmpty()
  }

  @Test
  fun `publishes completion outcome with queue and timing metrics`() {
    monitor.publishCompleted(
      CaseRefreshCompletionMonitor.Completion(
        claim = claim(
          requestedAt = now.minusSeconds(45),
          nextAttemptAt = now.minusSeconds(20),
          attemptCount = 1,
        ),
        outcome = CaseRefreshCompletionMonitor.Outcome.REFRESHED,
        loadDuration = Duration.ofMillis(120),
        transactionDuration = Duration.ofMillis(80),
      ),
    )

    val event = events.single()
    assertThat(event.name).isEqualTo("CaseRefreshCompleted")
    assertThat(event.properties).containsAllEntriesOf(
      mapOf(
        "outcome" to "REFRESHED",
        "priority" to CaseRefreshPriority.BULK.name,
        "reclaimedAbandoned" to "false",
      ),
    )
    assertThat(event.measurements).containsAllEntriesOf(
      mapOf(
        "attemptNumber" to 2.0,
        "queueWaitSeconds" to 20.0,
        "queueAgeSeconds" to 45.0,
        "loadDataMillis" to 120.0,
        "transactionMillis" to 80.0,
        "processingMillis" to 200.0,
      ),
    )
  }

  @Test
  fun `publishes failure category calls and retry intent for failures`() {
    monitor.publishCompleted(
      CaseRefreshCompletionMonitor.Completion(
        claim = claim(attemptCount = 2),
        outcome = CaseRefreshCompletionMonitor.Outcome.FAILED,
        failure = CaseRefreshFailure(
          category = CaseRefreshFailureCategory.UPSTREAM_SERVER_ERROR,
          detail = "500",
          upstreamCallKeys = listOf("getTierV3ByCrn", "getCas1CurrentApplication"),
        ),
        willRetry = true,
      ),
    )

    val event = events.single()
    assertThat(event.properties).containsAllEntriesOf(
      mapOf(
        "outcome" to "FAILED",
        "failureCategory" to CaseRefreshFailureCategory.UPSTREAM_SERVER_ERROR.name,
        "failedUpstreamCalls" to "getTierV3ByCrn,getCas1CurrentApplication",
        "willRetry" to "true",
      ),
    )
    assertThat(event.measurements["attemptNumber"]).isEqualTo(3.0)
  }

  private fun claim(
    requestedAt: Instant = now,
    nextAttemptAt: Instant? = now,
    attemptCount: Int = 0,
  ) = CaseRefreshRequestService.Claim(
    caseId = UUID.randomUUID(),
    generation = 1L,
    claimId = UUID.randomUUID(),
    priority = CaseRefreshPriority.BULK,
    requestedAt = requestedAt,
    nextAttemptAt = nextAttemptAt,
    claimedAt = now,
    attemptCount = attemptCount,
    reclaimedAbandoned = false,
  )

  private data class TrackedEvent(
    val name: String,
    val properties: Map<String, String?>,
    val measurements: Map<String, Double?>,
  )
}
