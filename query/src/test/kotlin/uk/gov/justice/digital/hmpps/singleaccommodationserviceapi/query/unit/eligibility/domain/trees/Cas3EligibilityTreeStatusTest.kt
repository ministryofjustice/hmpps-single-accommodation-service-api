package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus

class Cas3EligibilityTreeStatusTest {

  @ParameterizedTest
  @EnumSource(Cas3EligibilityTreeStatus::class)
  fun `maps to the CAS3 API status with the same name`(status: Cas3EligibilityTreeStatus) {
    assertThat(status.apiStatus.name).isEqualTo("CAS3_${status.name}")
    assertThat(status.service).isEqualTo(ServiceType.CAS3)
  }
}
