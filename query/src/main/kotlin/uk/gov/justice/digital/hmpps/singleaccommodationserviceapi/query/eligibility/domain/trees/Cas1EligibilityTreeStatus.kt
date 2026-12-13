package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class Cas1EligibilityTreeStatus(
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  ELIGIBLE(uiStatusName = "Eligible"),
  NOT_ELIGIBLE(hasFailureReasons = true, uiStatusName = "Not eligible"),
  ;

  override val apiStatus: ServiceStatusV2? = null
  override val service = ServiceType.CAS1
  override val proposedAction: CaseActionType? = null
  override val link: Link? = null
  override val isUpcoming = false
  override val blockingStatusReason: BlockingReason? = null
}
