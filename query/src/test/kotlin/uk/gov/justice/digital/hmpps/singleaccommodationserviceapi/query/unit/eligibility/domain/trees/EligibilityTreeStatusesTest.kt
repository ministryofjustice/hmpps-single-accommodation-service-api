package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.allEligibilityTreeStatuses

class EligibilityTreeStatusesTest {

  @Test
  fun `every API status except CAS1 upstream error is mapped from exactly one status`() {
    assertThat(allEligibilityTreeStatuses.map { it.apiStatus })
      .containsExactlyInAnyOrderElementsOf(ServiceStatusV2.entries - ServiceStatusV2.CAS1_UPSTREAM_ERROR)
  }
}
