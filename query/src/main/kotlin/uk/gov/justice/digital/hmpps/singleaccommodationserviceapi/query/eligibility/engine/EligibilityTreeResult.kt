package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.util.requireXor
import java.time.LocalDate

/**
 * The result of evaluating an eligibility tree.
 *
 * Internal to the rules engine; mapped to the API type [uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResultV2]
 * by [uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer]
 */
data class EligibilityTreeResult<out S : EligibilityTreeResultStatus>(
  val serviceStatus: S,
  val actionStartDate: LocalDate? = null,
  val url: String? = null,
  val failureReasons: List<FailureReason> = emptyList(),
) {
  init {
    requireXor(
      serviceStatus.isUpcoming,
      actionStartDate == null,
    ) {
      "Action start date is required for upcoming statuses and forbidden otherwise"
    }
  }
}
