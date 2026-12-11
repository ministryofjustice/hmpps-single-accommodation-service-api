package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.allEligibilityTreeStatuses

class EligibilityTreeStatusesTest {

  @Test
  fun `every API status except upstream errors is mapped from exactly one status`() {
    assertThat(allEligibilityTreeStatuses.map { it.apiStatus })
      .containsExactlyInAnyOrderElementsOf(
        ServiceStatusV2.entries - setOf(
          ServiceStatusV2.CAS1_UPSTREAM_ERROR,
          ServiceStatusV2.CAS2_UPSTREAM_ERROR,
          ServiceStatusV2.CAS3_UPSTREAM_ERROR,
          ServiceStatusV2.CRS_UPSTREAM_ERROR,
          ServiceStatusV2.DTR_UPSTREAM_ERROR,
          ServiceStatusV2.PA_UPSTREAM_ERROR,
          ServiceStatusV2.PPC_UPSTREAM_ERROR,
        ),
      )
  }
}
