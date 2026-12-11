package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.domain.processor

import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.junit5.MockKExtension
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.UserContextService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.sentry.SentryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshFailure
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshFailureClassifier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshProcessor
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshProperties
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshRequestService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshWorker
import java.time.Clock
import java.time.Instant
import java.util.UUID

@ExtendWith(MockKExtension::class)
class CaseRefreshWorkerTest {

  @MockK
  lateinit var caseRefreshRequestService: CaseRefreshRequestService

  @MockK
  lateinit var caseRefreshProcessor: CaseRefreshProcessor

  @RelaxedMockK
  lateinit var userContextService: UserContextService

  @RelaxedMockK
  lateinit var sentryService: SentryService

  @MockK
  lateinit var failureClassifier: CaseRefreshFailureClassifier

  @MockK
  lateinit var telemetryService: TelemetryService

  @MockK
  lateinit var clock: Clock

  private val properties = CaseRefreshProperties()
  private val now = Instant.parse("2026-07-20T10:00:00Z")
  private val measurements = mutableListOf<Map<String, Double?>>()

  @InjectMockKs
  lateinit var caseRefreshWorker: CaseRefreshWorker

  @BeforeEach
  fun setUp() {
    every { clock.instant() } returns now
    every { telemetryService.trackEvent(any(), any(), capture(measurements)) } just runs
  }

  @Test
  fun `returns zero stats when there are no pending claims`() {
    every { caseRefreshRequestService.claimPending(any(), any()) } returns emptyList()

    val stats = caseRefreshWorker.process()

    assertThat(stats.withoutDuration()).isEqualTo(CaseRefreshWorker.Stats())
    verify(exactly = 0) { caseRefreshProcessor.process(any()) }
    verify(exactly = 0) { userContextService.setUserContextAsSasSystemUser() }
    verify(exactly = 0) { userContextService.clearContext() }
  }

  @Test
  fun `counts refreshed and failed outcomes across claims`() {
    val refreshedClaim = claim()
    val failedClaim = claim()
    every { caseRefreshRequestService.claimPending(any(), any()) } returns listOf(refreshedClaim, failedClaim)
    every { caseRefreshProcessor.process(refreshedClaim) } returns CaseRefreshProcessor.Result.Refreshed
    every { caseRefreshProcessor.process(failedClaim) } returns CaseRefreshProcessor.Result.Failed

    val stats = caseRefreshWorker.process()

    assertThat(stats.withoutDuration()).isEqualTo(
      CaseRefreshWorker.Stats(claimedCount = 2, refreshedCount = 1, failedCount = 1),
    )
    verify(exactly = 2) { userContextService.setUserContextAsSasSystemUser() }
    verify(exactly = 2) { userContextService.clearContext() }
  }

  @Test
  fun `counts case not found and stale claim outcomes separately from failures`() {
    val caseNotFoundClaim = claim()
    val staleClaim = claim()
    every { caseRefreshRequestService.claimPending(any(), any()) } returns listOf(caseNotFoundClaim, staleClaim)
    every { caseRefreshProcessor.process(caseNotFoundClaim) } returns CaseRefreshProcessor.Result.CaseNotFound
    every { caseRefreshProcessor.process(staleClaim) } returns CaseRefreshProcessor.Result.IgnoredStaleClaim

    val stats = caseRefreshWorker.process()

    assertThat(stats.withoutDuration()).isEqualTo(
      CaseRefreshWorker.Stats(claimedCount = 2, caseNotFoundCount = 1, staleClaimCount = 1),
    )
    verify(exactly = 0) { caseRefreshRequestService.recordFailure(any(), any()) }
    verify(exactly = 0) { sentryService.captureException(any()) }
    verify(exactly = 2) { userContextService.clearContext() }
  }

  @Test
  fun `records an unexpected processor exception through the retry policy`() {
    val claim = claim()
    val exception = IllegalStateException("Unexpected failure")
    val failure = CaseRefreshFailure(
      category = CaseRefreshFailureCategory.UNEXPECTED_ERROR,
      detail = exception.message!!,
    )
    every { caseRefreshRequestService.claimPending(any(), any()) } returns listOf(claim)
    every { caseRefreshProcessor.process(claim) } throws exception
    every { failureClassifier.unexpected(exception) } returns failure
    every {
      caseRefreshRequestService.recordFailure(claim, failure)
    } returns CaseRefreshRequestService.FailureRecordingOutcome(
      disposition = CaseRefreshRequestService.FailureDisposition.HANDLED,
      willRetry = true,
    )

    val stats = caseRefreshWorker.process()

    assertThat(stats.withoutDuration()).isEqualTo(
      CaseRefreshWorker.Stats(claimedCount = 1, failedCount = 1),
    )
    verify { caseRefreshRequestService.recordFailure(claim, failure) }
    verify { sentryService.captureException(exception) }
    verify { userContextService.clearContext() }
  }

  @Test
  fun `captures error when recording unexpected failure also fails`() {
    val claim = claim()
    val processingException = IllegalStateException("Unexpected failure")
    val failure = CaseRefreshFailure(
      category = CaseRefreshFailureCategory.UNEXPECTED_ERROR,
      detail = processingException.message!!,
    )
    val recordingException = RuntimeException("Database unavailable")

    every { caseRefreshRequestService.claimPending(any(), any()) } returns listOf(claim)
    every { caseRefreshProcessor.process(claim) } throws processingException
    every { failureClassifier.unexpected(processingException) } returns failure
    every { caseRefreshRequestService.recordFailure(claim, failure) } throws recordingException

    val stats = caseRefreshWorker.process()

    assertThat(stats.withoutDuration()).isEqualTo(
      CaseRefreshWorker.Stats(claimedCount = 1, failedCount = 1),
    )
    verify { sentryService.captureException(processingException) }
    verify { sentryService.captureException(recordingException) }
    verify { userContextService.clearContext() }
  }

  @Test
  fun `does not send a run event when there are no pending claims`() {
    every { caseRefreshRequestService.claimPending(any(), any()) } returns emptyList()

    caseRefreshWorker.process()

    verify(exactly = 0) { telemetryService.trackEvent(any(), any(), any()) }
  }

  @Test
  fun `sends a run event with the counts for the run`() {
    val refreshedClaim = claim(priority = CaseRefreshPriority.LIVE)
    val failedClaim = claim()
    val caseNotFoundClaim = claim()
    val staleClaim = claim(reclaimedAbandoned = true)
    every { caseRefreshRequestService.claimPending(any(), any()) } returns
      listOf(refreshedClaim, failedClaim, caseNotFoundClaim, staleClaim)
    every { caseRefreshProcessor.process(refreshedClaim) } returns CaseRefreshProcessor.Result.Refreshed
    every { caseRefreshProcessor.process(failedClaim) } returns CaseRefreshProcessor.Result.Failed
    every { caseRefreshProcessor.process(caseNotFoundClaim) } returns CaseRefreshProcessor.Result.CaseNotFound
    every { caseRefreshProcessor.process(staleClaim) } returns CaseRefreshProcessor.Result.IgnoredStaleClaim

    caseRefreshWorker.process()

    verify(exactly = 1) { telemetryService.trackEvent("CaseRefreshRun", emptyMap(), any()) }
    assertThat(measurements.single()).hasSize(15)
    assertThat(measurements.single()).containsKey("durationMs")
    assertThat(measurements.single()).containsAllEntriesOf(
      mapOf(
        "claimed" to 4.0,
        "claimedLive" to 1.0,
        "claimedBulk" to 3.0,
        "refreshed" to 1.0,
        "failed" to 1.0,
        "caseNotFound" to 1.0,
        "staleClaim" to 1.0,
        "reclaimedAbandoned" to 1.0,
        "maxRequestsPerRun" to 10.0,
        "fullRun" to 0.0,
      ),
    )
  }

  @Test
  fun `marks the run as full when it claims the maximum number of requests`() {
    val claims = List(properties.maxRequestsPerRun) { claim() }
    every { caseRefreshRequestService.claimPending(any(), any()) } returns claims
    every { caseRefreshProcessor.process(any()) } returns CaseRefreshProcessor.Result.Refreshed

    caseRefreshWorker.process()

    assertThat(measurements.single()).containsAllEntriesOf(
      mapOf(
        "claimed" to 10.0,
        "fullRun" to 1.0,
      ),
    )
  }

  @Test
  fun `reports queue wait across all claims and end to end age across refreshed claims only`() {
    val firstRefreshedClaim = claim(requestedAt = now.minusSeconds(90), nextAttemptAt = now.minusSeconds(20))
    val secondRefreshedClaim = claim(requestedAt = now.minusSeconds(30), nextAttemptAt = now.minusSeconds(10))
    val failedClaim = claim(requestedAt = now.minusSeconds(600), nextAttemptAt = now.minusSeconds(30))
    every { caseRefreshRequestService.claimPending(any(), any()) } returns
      listOf(firstRefreshedClaim, secondRefreshedClaim, failedClaim)
    every { caseRefreshProcessor.process(firstRefreshedClaim) } returns CaseRefreshProcessor.Result.Refreshed
    every { caseRefreshProcessor.process(secondRefreshedClaim) } returns CaseRefreshProcessor.Result.Refreshed
    every { caseRefreshProcessor.process(failedClaim) } returns CaseRefreshProcessor.Result.Failed

    caseRefreshWorker.process()

    assertThat(measurements.single()).containsAllEntriesOf(
      mapOf(
        "maxQueueWaitSeconds" to 30.0,
        "avgQueueWaitSeconds" to 20.0,
        "maxEndToEndSeconds" to 90.0,
        "avgEndToEndSeconds" to 60.0,
      ),
    )
  }

  @Test
  fun `leaves claims without a next attempt time out of the queue wait`() {
    val claimWithoutNextAttempt = claim(nextAttemptAt = null)
    val claimWithNextAttempt = claim(nextAttemptAt = now.minusSeconds(10))
    every { caseRefreshRequestService.claimPending(any(), any()) } returns
      listOf(claimWithoutNextAttempt, claimWithNextAttempt)
    every { caseRefreshProcessor.process(claimWithoutNextAttempt) } returns CaseRefreshProcessor.Result.Failed
    every { caseRefreshProcessor.process(claimWithNextAttempt) } returns CaseRefreshProcessor.Result.Failed

    caseRefreshWorker.process()

    assertThat(measurements.single()).containsAllEntriesOf(
      mapOf(
        "maxQueueWaitSeconds" to 10.0,
        "avgQueueWaitSeconds" to 10.0,
        "maxEndToEndSeconds" to 0.0,
        "avgEndToEndSeconds" to 0.0,
      ),
    )
  }

  private fun claim(
    priority: CaseRefreshPriority = CaseRefreshPriority.BULK,
    requestedAt: Instant = now,
    nextAttemptAt: Instant? = now,
    reclaimedAbandoned: Boolean = false,
  ) = CaseRefreshRequestService.Claim(
    caseId = UUID.randomUUID(),
    generation = 1,
    claimId = UUID.randomUUID(),
    priority = priority,
    requestedAt = requestedAt,
    nextAttemptAt = nextAttemptAt,
    claimedAt = now,
    attemptCount = 0,
    reclaimedAbandoned = reclaimedAbandoned,
  )

  private fun CaseRefreshWorker.Stats.withoutDuration() = copy(durationMillis = 0)
}
