package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class DtrEligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  SUBMITTED(
    apiStatus = ServiceStatusV2.DTR_SUBMITTED,
    proposedAction = CaseActionType.ADD_DTR_OUTCOME,
    link = Link(text = EligibilityKeys.ADD_OUTCOME),
    uiStatusName = "Submitted",
  ),
  UPCOMING(
    apiStatus = ServiceStatusV2.DTR_UPCOMING,
    proposedAction = CaseActionType.SUBMIT_DTR_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  NOT_STARTED(
    apiStatus = ServiceStatusV2.DTR_NOT_STARTED,
    proposedAction = CaseActionType.ADD_DTR_REFERRAL_DETAILS,
    link = Link(text = EligibilityKeys.ADD_REFERRAL_DETAILS),
    uiStatusName = "Not started",
  ),
  ACCEPTED(
    apiStatus = ServiceStatusV2.DTR_ACCEPTED,
    uiStatusName = "Accepted",
  ),
  NOT_ACCEPTED(
    apiStatus = ServiceStatusV2.DTR_NOT_ACCEPTED,
    uiStatusName = "Not accepted",
  ),
  NOT_REQUIRED(
    apiStatus = ServiceStatusV2.DTR_NOT_REQUIRED,
    hasFailureReasons = true,
    uiStatusName = "Not required",
  ),
  ;

  override val service = ServiceType.DTR
}
