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
