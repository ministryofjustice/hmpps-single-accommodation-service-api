package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus

class LegacyEligibilityTreeResultStatusTest {

  @ParameterizedTest
  @EnumSource(LegacyEligibilityTreeResultStatus::class)
  fun `maps to the API status with the same name`(status: LegacyEligibilityTreeResultStatus) {
    assertThat(status.apiStatus.name).isEqualTo(status.name)
  }

  @Test
  fun `every API status is mapped from exactly one status`() {
    assertThat(LegacyEligibilityTreeResultStatus.entries.map { it.apiStatus })
      .containsExactlyInAnyOrderElementsOf(ServiceStatusV2.entries)
  }
}
