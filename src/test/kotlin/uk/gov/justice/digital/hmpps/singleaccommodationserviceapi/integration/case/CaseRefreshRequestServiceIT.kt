package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.IntegrationTestBase

class CaseRefreshRequestServiceIT : IntegrationTestBase() {

  @Test
  fun `sends a requests received event for each live refresh request`() {
    val case = caseRepository.save(buildCaseEntity { withCrn("CRN1") })

    caseRefreshRequestService.requestLiveRefresh(case.id)
    caseRefreshRequestService.requestLiveRefresh(case.id)

    val events = testTelemetryService.events
    assertThat(events).hasSize(2)
    events.forEach { event ->
      assertThat(event.name).isEqualTo("CaseRefreshRequestsReceived")
      assertThat(event.properties).isEqualTo(mapOf("priority" to "LIVE"))
      assertThat(event.measurements).isEqualTo(mapOf("caseIds" to 1.0))
    }
  }

  @Test
  fun `sends a requests received event with the distinct case id count for each bulk refresh request`() {
    val case1 = caseRepository.save(buildCaseEntity { withCrn("CRN1") })
    val case2 = caseRepository.save(buildCaseEntity { withCrn("CRN2") })

    caseRefreshRequestService.requestBulkRefresh(listOf(case1.id, case2.id, case2.id))
    caseRefreshRequestService.requestBulkRefresh(listOf(case1.id), resetExistingAttempts = true)

    val events = testTelemetryService.events
    assertThat(events.map { it.name }).containsOnly("CaseRefreshRequestsReceived")
    assertThat(events.map { it.properties["priority"] }).containsOnly("BULK")
    assertThat(events.map { it.measurements["caseIds"] }).containsExactly(2.0, 1.0)
  }

  @Test
  fun `does not send a requests received event for a bulk refresh request with no case ids`() {
    caseRefreshRequestService.requestBulkRefresh(emptyList())
    assertThat(testTelemetryService.events).isEmpty()
  }
}
