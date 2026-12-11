package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowable
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.allEligibilityTreeStatuses
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult
import java.time.LocalDate

class EligibilityTreeResultTest {

  @ParameterizedTest
  @MethodSource("upcomingStatuses")
  fun `Upcoming service status should always have an action start date - valid`(
    serviceStatus: EligibilityTreeResultStatus,
  ) {
    val thrown = catchThrowable {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
        actionStartDate = LocalDate.now(),
      )
    }
    assertThat(thrown).isNull()
  }

  @ParameterizedTest
  @MethodSource("upcomingStatuses")
  fun `Upcoming service status should always have an action start date - invalid`(
    serviceStatus: EligibilityTreeResultStatus,
  ) {
    val thrown = catchThrowable {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
        actionStartDate = null,
      )
    }
    assertThat(thrown).hasMessage("Action start date is required for upcoming statuses and forbidden otherwise")
  }

  @ParameterizedTest
  @MethodSource("nonUpcomingStatuses")
  fun `Non-Upcoming service status should never have an action start date - valid`(
    serviceStatus: EligibilityTreeResultStatus,
  ) {
    val thrown = catchThrowable {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
        actionStartDate = null,
      )
    }
    assertThat(thrown).isNull()
  }

  @ParameterizedTest
  @MethodSource("nonUpcomingStatuses")
  fun `Non-Upcoming service status should never have an action start date - invalid`(
    serviceStatus: EligibilityTreeResultStatus,
  ) {
    val thrown = catchThrowable {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
        actionStartDate = LocalDate.now(),
      )
    }
    assertThat(thrown).hasMessage("Action start date is required for upcoming statuses and forbidden otherwise")
  }

  companion object {
    private val upcomingApiStatusNames = setOf(
      "CAS1_UPCOMING",
      "CAS2_UPCOMING",
      "CAS3_UPCOMING",
      "DTR_UPCOMING",
      "CRS_UPCOMING_REFERRAL",
      "CRS_UPCOMING_ACCOMMODATION_REFERRAL",
    )

    @JvmStatic
    fun upcomingStatuses() = allEligibilityTreeStatuses.filter { it.apiStatus.name in upcomingApiStatusNames }

    @JvmStatic
    fun nonUpcomingStatuses() = allEligibilityTreeStatuses.filterNot { it.apiStatus.name in upcomingApiStatusNames }
  }
}
