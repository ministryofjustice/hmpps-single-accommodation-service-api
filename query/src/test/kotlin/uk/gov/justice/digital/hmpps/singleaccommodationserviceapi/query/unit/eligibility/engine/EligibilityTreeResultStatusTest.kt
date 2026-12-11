package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

class EligibilityTreeResultStatusTest {

  @ParameterizedTest
  @EnumSource(EligibilityTreeResultStatus::class)
  fun `maps to the API status with the same name`(status: EligibilityTreeResultStatus) {
    assertThat(status.apiStatus.name).isEqualTo(status.name)
  }

  @Test
  fun `every API status is mapped from exactly one status`() {
    assertThat(EligibilityTreeResultStatus.entries.map { it.apiStatus })
      .containsExactlyInAnyOrderElementsOf(ServiceStatusV2.entries)
  }
}
