package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.DomainEventIntegrationTestBase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.config.MutableTestClock
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildTier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.CorePersonRecordStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.HmppsAuthStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.TierStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.processor.CaseRefreshWorker
import java.time.Duration
import java.time.Instant
import java.util.UUID

class CaseRefreshCompletedTelemetryIT : DomainEventIntegrationTestBase() {

  @Autowired
  lateinit var caseRefreshWorker: CaseRefreshWorker

  @Autowired
  lateinit var clock: MutableTestClock

  private lateinit var crn: String
  private val now = Instant.parse("2026-07-23T10:00:00Z")

  @BeforeEach
  fun setup() {
    clock.freezeAt(now)
    crn = UUID.randomUUID().toString()
    HmppsAuthStubs.stubGrantToken()
    CorePersonRecordStubs.getCorePersonRecordOKResponse(crn, buildCorePersonRecord())
    createSasSystemUser()
  }

  @AfterEach
  fun teardown() {
    clock.reset()
  }

  @Test
  fun `sends a completion event for a successful refresh`() {
    val case = caseRepository.save(buildCaseEntity(tierScore = "B") { withCrn(crn) })
    caseRefreshRequestService.requestLiveRefresh(case.id)
    TierStubs.getTierOKResponse(crn, buildTier(tierScore = "A"))
    clock.freezeAt(now.plus(Duration.ofSeconds(30)))

    caseRefreshWorker.process()

    val event = testTelemetryService.events.single { it.name == "CaseRefreshCompleted" }
    assertThat(event.properties).containsAllEntriesOf(
      mapOf(
        "outcome" to "REFRESHED",
        "priority" to CaseRefreshPriority.LIVE.name,
        "reclaimedAbandoned" to "false",
      ),
    )
    assertThat(event.measurements).containsAllEntriesOf(
      mapOf(
        "attemptNumber" to 1.0,
        "queueWaitSeconds" to 30.0,
        "endToEndSeconds" to 30.0,
      ),
    )
    assertThat(event.measurements["loadDataMillis"]).isNotNull()
    assertThat(event.measurements["transactionMillis"]).isNotNull()
    assertThat(event.measurements["processingMillis"]).isNotNull()
  }

  @Test
  fun `sends a completion event with failure details and retry intent`() {
    val case = caseRepository.save(buildCaseEntity(tierScore = "A") { withCrn(crn) })
    caseRefreshRequestService.requestLiveRefresh(case.id)
    TierStubs.getTierServerErrorResponse(crn)

    caseRefreshWorker.process()

    val event = testTelemetryService.events.single { it.name == "CaseRefreshCompleted" }
    assertThat(event.properties).containsAllEntriesOf(
      mapOf(
        "outcome" to "FAILED",
        "failureCategory" to CaseRefreshFailureCategory.UPSTREAM_SERVER_ERROR.name,
        "failedUpstreamCalls" to "getTierV3ByCrn",
        "willRetry" to "true",
      ),
    )
    assertThat(event.measurements["attemptNumber"]).isEqualTo(1.0)
    assertThat(event.measurements["endToEndSeconds"]).isNull()
  }

  @Test
  fun `sends a completion event with willRetry false when refresh fails permanently`() {
    val case = caseRepository.save(buildCaseEntity(tierScore = "A") { withCrn(crn) })
    caseRefreshRequestService.requestLiveRefresh(case.id)
    TierStubs.getTierServerErrorResponse(crn)

    caseRefreshWorker.process()
    clock.freezeAt(now.plus(Duration.ofMinutes(1)))
    caseRefreshWorker.process()

    val completionEvents = testTelemetryService.events.filter { it.name == "CaseRefreshCompleted" }
    val terminalFailureEvent = completionEvents.last()
    assertThat(terminalFailureEvent.properties).containsAllEntriesOf(
      mapOf(
        "outcome" to "FAILED",
        "failureCategory" to CaseRefreshFailureCategory.UPSTREAM_SERVER_ERROR.name,
        "failedUpstreamCalls" to "getTierV3ByCrn",
        "willRetry" to "false",
      ),
    )
    assertThat(terminalFailureEvent.measurements["attemptNumber"]).isEqualTo(2.0)
    assertThat(terminalFailureEvent.measurements["endToEndSeconds"]).isNull()
  }
}
