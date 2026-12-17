package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class Cas3EligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  NOT_ARRIVED(
    apiStatus = ServiceStatusV2.CAS3_NOT_ARRIVED,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not arrived",
  ),
  SUBMITTED(
    apiStatus = ServiceStatusV2.CAS3_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Submitted",
  ),
  UPCOMING(
    apiStatus = ServiceStatusV2.CAS3_UPCOMING,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS3_NOT_STARTED,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  NOT_STARTED_NEW(
    apiStatus = ServiceStatusV2.CAS3_NOT_STARTED_NEW,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS3_NOT_SUBMITTED,
    proposedAction = CaseActionType.CONTINUE_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not submitted",
  ),
  REJECTED(
    apiStatus = ServiceStatusV2.CAS3_REJECTED,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Rejected",
  ),
  BEDSPACE_OFFERED(
    apiStatus = ServiceStatusV2.CAS3_BEDSPACE_OFFERED,
    proposedAction = CaseActionType.REPLY_TO_CAS3_BEDSPACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Bedspace offered",
  ),
  BOOKING_CONFIRMED(
    apiStatus = ServiceStatusV2.CAS3_BOOKING_CONFIRMED,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking confirmed",
  ),
  ARRIVED(
    apiStatus = ServiceStatusV2.CAS3_ARRIVED,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Arrived",
  ),
  BOOKING_CANCELLED(
    apiStatus = ServiceStatusV2.CAS3_BOOKING_CANCELLED,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking cancelled",
  ),
  CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_ACCOMMODATION_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CANNOT_START_YET_SUBMIT_DTR_CRS(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_ACCOMMODATION_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CANNOT_START_YET_SUBMIT_CRS(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CANNOT_START_YET_SUBMIT_DTR(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS3_NOT_ELIGIBLE,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  HIDE(
    apiStatus = ServiceStatusV2.CAS3_HIDE,
    uiStatusName = "Hidden",
  ),
  ;

  override val service = ServiceType.CAS3
}
