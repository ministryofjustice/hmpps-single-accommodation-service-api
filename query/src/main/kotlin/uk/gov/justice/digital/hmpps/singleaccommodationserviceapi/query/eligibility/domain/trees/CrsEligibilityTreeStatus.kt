package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class CrsEligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  NOT_STARTED_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_NOT_STARTED_REFERRAL,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  NOT_STARTED_ACCOMMODATION_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_NOT_STARTED_ACCOMMODATION_REFERRAL,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  UPCOMING_ACCOMMODATION_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_UPCOMING_ACCOMMODATION_REFERRAL,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  UPCOMING_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_UPCOMING_REFERRAL,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  SUBMITTED(
    apiStatus = ServiceStatusV2.CRS_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Submitted",
  ),
  NOT_REQUIRED(
    apiStatus = ServiceStatusV2.CRS_NOT_REQUIRED,
    hasFailureReasons = true,
    uiStatusName = "Not required",
  ),
  ;

  override val service = ServiceType.CRS
}
