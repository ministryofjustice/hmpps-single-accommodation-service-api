package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus

class DtrEligibilityTreeStatusTest {

  @ParameterizedTest
  @EnumSource(DtrEligibilityTreeStatus::class)
  fun `maps to the DTR API status with the same name`(status: DtrEligibilityTreeStatus) {
    assertThat(status.apiStatus.name).isEqualTo("DTR_${status.name}")
    assertThat(status.service).isEqualTo(ServiceType.DTR)
  }
}
