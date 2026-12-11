package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus

class Cas2EligibilityTreeStatusTest {

  @ParameterizedTest
  @EnumSource(Cas2EligibilityTreeStatus::class)
  fun `maps to the CAS2 API status with the same name`(status: Cas2EligibilityTreeStatus) {
    assertThat(status.apiStatus.name).isEqualTo("CAS2_${status.name}")
    assertThat(status.service).isEqualTo(ServiceType.CAS2)
  }
}
