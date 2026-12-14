package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.externalTreeStatuses

class EligibilityTreeStatusesTest {

  @Test
  fun `every API status except upstream errors is mapped from exactly one status`() {
    assertThat(externalTreeStatuses.map { it.apiStatus })
      .containsExactlyInAnyOrderElementsOf(
        ServiceStatusV2.entries.filterNot { it.name.endsWith("_UPSTREAM_ERROR") },
      )
  }
}
