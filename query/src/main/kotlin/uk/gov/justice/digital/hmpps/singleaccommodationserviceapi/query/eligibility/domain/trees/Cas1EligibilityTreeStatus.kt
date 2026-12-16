package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class Cas1EligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  PLACEMENT_BOOKED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_BOOKED,
    link = Link(
      text = EligibilityKeys.VIEW_APPLICATION,
      type = LinkType.CAS1_VIEW_APPLICATION,
    ),
    uiStatusName = "Placement booked",
  ),
  UPCOMING(
    apiStatus = ServiceStatusV2.CAS1_UPCOMING,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS1_NOT_STARTED,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_NOT_SUBMITTED,
    proposedAction = CaseActionType.CONTINUE_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  INFO_REQUESTED(
    apiStatus = ServiceStatusV2.CAS1_INFO_REQUESTED,
    proposedAction = CaseActionType.PROVIDE_INFORMATION,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Information requested",
  ),
  SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  NOT_ARRIVED(
    apiStatus = ServiceStatusV2.CAS1_NOT_ARRIVED,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not arrived",
  ),
  PLACEMENT_CANCELLED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_CANCELLED,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement cancelled",
  ),
  PLACEMENT_REQUEST_NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_NOT_STARTED,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  PLACEMENT_REQUEST_NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  PLACEMENT_REQUEST_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_WITHDRAWN,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request withdrawn",
  ),
  PLACEMENT_REQUEST_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request submitted",
  ),
  PLACEMENT_REQUEST_REJECTED(
    apiStatus = ServiceStatusV2.CAS1_PLACEMENT_REQUEST_REJECTED,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request rejected",
  ),
  APPLICATION_REJECTED(
    apiStatus = ServiceStatusV2.CAS1_APPLICATION_REJECTED,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Application rejected",
  ),
  ARRIVED(
    apiStatus = ServiceStatusV2.CAS1_ARRIVED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS1_NOT_ELIGIBLE,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  HIDE(
    apiStatus = ServiceStatusV2.CAS1_HIDE,
    uiStatusName = "Hidden",
  ),
  ;

  override val service = ServiceType.CAS1
}
