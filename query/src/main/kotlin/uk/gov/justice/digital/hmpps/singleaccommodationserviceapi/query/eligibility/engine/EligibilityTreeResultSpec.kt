package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import java.time.LocalDate

/**
 * A template for an [EligibilityTreeResult] declared by a [ContextUpdater].
 *
 * Omits the action start date, which can only be calculated at evaluation time.
 * Shared by evaluation and rules graph generation so the documented outcomes match runtime behaviour.
 */
data class EligibilityTreeResultSpec(
  val serviceStatus: ServiceStatusV2,
  val url: String? = null,
  val failureReasons: List<FailureReason> = emptyList(),
) {
  fun toResult(actionStartDate: LocalDate? = null) = EligibilityTreeResult(
    serviceStatus = serviceStatus,
    actionStartDate = actionStartDate,
    url = url,
    failureReasons = failureReasons,
  )
}
