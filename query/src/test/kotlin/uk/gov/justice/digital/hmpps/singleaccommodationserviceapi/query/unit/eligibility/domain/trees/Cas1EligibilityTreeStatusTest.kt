package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus

class Cas1EligibilityTreeStatusTest {

  @ParameterizedTest
  @EnumSource(Cas1EligibilityTreeStatus::class)
  fun `maps to the CAS1 API status with the same name`(status: Cas1EligibilityTreeStatus) {
    assertThat(status.apiStatus.name).isEqualTo("CAS1_${status.name}")
    assertThat(status.service).isEqualTo(ServiceType.CAS1)
  }
}
