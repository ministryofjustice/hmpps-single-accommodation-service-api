package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class LegacyEligibilityTreeResultStatus(
  override val apiStatus: ServiceStatusV2,
  override val service: ServiceType,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {

  // PPC Service Statuses
  PPC_NOT_STARTED(
    apiStatus = ServiceStatusV2.PPC_NOT_STARTED,
    service = ServiceType.PPC,
    proposedAction = CaseActionType.START_PPC,
    link = Link(text = EligibilityKeys.START_PUBLIC_PROTECTION_CHECKER, type = LinkType.PPC_START_CHECKER),
    uiStatusName = "Not Started",
  ),
  PPC_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_NOT_REQUIRED,
    service = ServiceType.PPC,
    hasFailureReasons = true,
    uiStatusName = "Not Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED,
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Not Required",
  ),
  PPC_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.PPC_UPSTREAM_ERROR,
    service = ServiceType.PPC,
    uiStatusName = "Upstream Error",
  ),

  // CAS1 Service Statuses
  CAS1_PLACEMENT_BOOKED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_BOOKED,
    service = ServiceType.CAS1,
    link = Link(
      text = EligibilityKeys.VIEW_APPLICATION,
      type = LinkType.CAS1_VIEW_APPLICATION,
    ),
    uiStatusName = "Placement booked",
  ),
  CAS1_UPCOMING(
    apiStatus = ServiceStatusV2.CAS1_UPCOMING,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS1_NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS1_NOT_STARTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  CAS1_NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_NOT_SUBMITTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CONTINUE_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  CAS1_INFO_REQUESTED(
    apiStatus = ServiceStatusV2.CAS1_INFO_REQUESTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.PROVIDE_INFORMATION,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Information requested",
  ),
  CAS1_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_SUBMITTED,
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  CAS1_NOT_ARRIVED(
    apiStatus = ServiceStatusV2.CAS1_NOT_ARRIVED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not arrived",
  ),
  CAS1_PLACEMENT_CANCELLED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_CANCELLED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement cancelled",
  ),
  CAS1_PLACEMENT_REQUEST_NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_NOT_STARTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  CAS1_PLACEMENT_REQUEST_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_WITHDRAWN,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request withdrawn",
  ),
  CAS1_PLACEMENT_REQUEST_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_SUBMITTED,
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request submitted",
  ),
  CAS1_PLACEMENT_REQUEST_REJECTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_REJECTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request rejected",
  ),
  CAS1_APPLICATION_REJECTED(
    apiStatus = ServiceStatusV2.CAS1_APPLICATION_REJECTED,
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Application rejected",
  ),
  CAS1_ARRIVED(
    apiStatus = ServiceStatusV2.CAS1_ARRIVED,
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  CAS1_NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS1_NOT_ELIGIBLE,
    service = ServiceType.CAS1,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS1_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.CAS1_UPSTREAM_ERROR,
    service = ServiceType.CAS1,
    uiStatusName = "Upstream Error",
  ),

  // CAS2 Service Statuses
  CAS2_OFFER_DECLINED_OR_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_OFFER_DECLINED_OR_WITHDRAWN,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Offer declined or withdrawn",
  ),
  CAS2_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_SUBMITTED,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  CAS2_NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_STARTED,
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  CAS2_NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_SUBMITTED,
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.CONTINUE_A_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  CAS2_UPCOMING(
    apiStatus = ServiceStatusV2.CAS2_UPCOMING,
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS2_MORE_INFORMATION_NEEDED(
    apiStatus = ServiceStatusV2.CAS2_MORE_INFORMATION_NEEDED,
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.PROVIDE_MORE_INFORMATION_FOR_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "More information needed",
  ),
  CAS2_AWAITING_DECISION(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_DECISION,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting decision",
  ),
  CAS2_ON_WAITING_LIST(
    apiStatus = ServiceStatusV2.CAS2_ON_WAITING_LIST,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "On waiting list",
  ),
  CAS2_PLACE_OFFERED(
    apiStatus = ServiceStatusV2.CAS2_PLACE_OFFERED,
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.REPLY_TO_CAS2_PLACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Place offered",
  ),
  CAS2_OFFER_ACCEPTED(
    apiStatus = ServiceStatusV2.CAS2_OFFER_ACCEPTED,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Offer accepted",
  ),
  CAS2_CANCELLED(
    apiStatus = ServiceStatusV2.CAS2_CANCELLED,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Cancelled",
  ),
  CAS2_AWAITING_ARRIVAL(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_ARRIVAL,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting arrival",
  ),
  CAS2_ARRIVED(
    apiStatus = ServiceStatusV2.CAS2_ARRIVED,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  CAS2_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_WITHDRAWN,
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Withdrawn",
  ),
  CAS2_NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS2_NOT_ELIGIBLE,
    service = ServiceType.CAS2,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS2_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.CAS2_UPSTREAM_ERROR,
    service = ServiceType.CAS2,
    uiStatusName = "Upstream Error",
  ),

  // CAS3 Service Statuses
  CAS3_NOT_ARRIVED(
    apiStatus = ServiceStatusV2.CAS3_NOT_ARRIVED,
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not arrived",
  ),
  CAS3_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS3_SUBMITTED,
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Submitted",
  ),
  CAS3_UPCOMING(
    apiStatus = ServiceStatusV2.CAS3_UPCOMING,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS3_NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS3_NOT_STARTED,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  CAS3_NOT_STARTED_NEW(
    apiStatus = ServiceStatusV2.CAS3_NOT_STARTED_NEW,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  CAS3_NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS3_NOT_SUBMITTED,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.CONTINUE_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not submitted",
  ),
  CAS3_REJECTED(
    apiStatus = ServiceStatusV2.CAS3_REJECTED,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Rejected",
  ),
  CAS3_BEDSPACE_OFFERED(
    apiStatus = ServiceStatusV2.CAS3_BEDSPACE_OFFERED,
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.REPLY_TO_CAS3_BEDSPACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Bedspace offered",
  ),
  CAS3_BOOKING_CONFIRMED(
    apiStatus = ServiceStatusV2.CAS3_BOOKING_CONFIRMED,
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking confirmed",
  ),
  CAS3_ARRIVED(
    apiStatus = ServiceStatusV2.CAS3_ARRIVED,
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Arrived",
  ),
  CAS3_BOOKING_CANCELLED(
    apiStatus = ServiceStatusV2.CAS3_BOOKING_CANCELLED,
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking cancelled",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION,
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_ACCOMMODATION_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS,
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION,
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_ACCOMMODATION_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_CRS(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS,
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR(
    apiStatus = ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR,
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_BEFORE_CAS3,
    hasFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS3_NOT_ELIGIBLE,
    service = ServiceType.CAS3,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS3_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.CAS3_UPSTREAM_ERROR,
    service = ServiceType.CAS3,
    uiStatusName = "Upstream Error",
  ),

  // CRS Service Statuses
  CRS_NOT_STARTED_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_NOT_STARTED_REFERRAL,
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  CRS_NOT_STARTED_ACCOMMODATION_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_NOT_STARTED_ACCOMMODATION_REFERRAL,
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  CRS_UPCOMING_ACCOMMODATION_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_UPCOMING_ACCOMMODATION_REFERRAL,
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CRS_UPCOMING_REFERRAL(
    apiStatus = ServiceStatusV2.CRS_UPCOMING_REFERRAL,
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CRS_SUBMITTED(
    apiStatus = ServiceStatusV2.CRS_SUBMITTED,
    service = ServiceType.CRS,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Submitted",
  ),
  CRS_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.CRS_NOT_REQUIRED,
    service = ServiceType.CRS,
    hasFailureReasons = true,
    uiStatusName = "Not required",
  ),
  CRS_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.CRS_UPSTREAM_ERROR,
    service = ServiceType.CRS,
    uiStatusName = "Upstream Error",
  ),

  // DTR Service Statuses
  DTR_SUBMITTED(
    apiStatus = ServiceStatusV2.DTR_SUBMITTED,
    service = ServiceType.DTR,
    proposedAction = CaseActionType.ADD_DTR_OUTCOME,
    link = Link(text = EligibilityKeys.ADD_OUTCOME),
    uiStatusName = "Submitted",
  ),
  DTR_UPCOMING(
    apiStatus = ServiceStatusV2.DTR_UPCOMING,
    service = ServiceType.DTR,
    proposedAction = CaseActionType.SUBMIT_DTR_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  DTR_NOT_STARTED(
    apiStatus = ServiceStatusV2.DTR_NOT_STARTED,
    service = ServiceType.DTR,
    proposedAction = CaseActionType.ADD_DTR_REFERRAL_DETAILS,
    link = Link(text = EligibilityKeys.ADD_REFERRAL_DETAILS),
    uiStatusName = "Not started",
  ),
  DTR_ACCEPTED(
    apiStatus = ServiceStatusV2.DTR_ACCEPTED,
    service = ServiceType.DTR,
    uiStatusName = "Accepted",
  ),
  DTR_NOT_ACCEPTED(
    apiStatus = ServiceStatusV2.DTR_NOT_ACCEPTED,
    service = ServiceType.DTR,
    uiStatusName = "Not accepted",
  ),
  DTR_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.DTR_NOT_REQUIRED,
    service = ServiceType.DTR,
    hasFailureReasons = true,
    uiStatusName = "Not required",
  ),
  DTR_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.DTR_UPSTREAM_ERROR,
    service = ServiceType.DTR,
    uiStatusName = "Upstream Error",
  ),

  // PA Service Statuses
  PA_NOT_STARTED(
    apiStatus = ServiceStatusV2.PA_NOT_STARTED,
    service = ServiceType.PA,
    proposedAction = CaseActionType.ADD_AND_CONFIRM_PROPOSED_ADDRESS,
    uiStatusName = "Not Started",
  ),
  PA_NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.PA_NOT_ELIGIBLE,
    service = ServiceType.PA,
    hasFailureReasons = true,
    uiStatusName = "Not Eligible",
  ),
  PA_COMPLETED(
    apiStatus = ServiceStatusV2.PA_COMPLETED,
    service = ServiceType.PA,
    uiStatusName = "Completed",
  ),
  PA_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.PA_UPSTREAM_ERROR,
    service = ServiceType.PA,
    uiStatusName = "Upstream Error",
  ),
}
