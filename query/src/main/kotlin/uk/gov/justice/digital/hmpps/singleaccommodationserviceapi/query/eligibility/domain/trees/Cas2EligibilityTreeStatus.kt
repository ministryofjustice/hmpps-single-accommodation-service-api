package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class Cas2EligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  OFFER_DECLINED_OR_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_OFFER_DECLINED_OR_WITHDRAWN,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Offer declined or withdrawn",
  ),
  SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_STARTED,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_SUBMITTED,
    proposedAction = CaseActionType.CONTINUE_A_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  UPCOMING(
    apiStatus = ServiceStatusV2.CAS2_UPCOMING,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  MORE_INFORMATION_NEEDED(
    apiStatus = ServiceStatusV2.CAS2_MORE_INFORMATION_NEEDED,
    proposedAction = CaseActionType.PROVIDE_MORE_INFORMATION_FOR_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "More information needed",
  ),
  AWAITING_DECISION(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_DECISION,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting decision",
  ),
  ON_WAITING_LIST(
    apiStatus = ServiceStatusV2.CAS2_ON_WAITING_LIST,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "On waiting list",
  ),
  PLACE_OFFERED(
    apiStatus = ServiceStatusV2.CAS2_PLACE_OFFERED,
    proposedAction = CaseActionType.REPLY_TO_CAS2_PLACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Place offered",
  ),
  OFFER_ACCEPTED(
    apiStatus = ServiceStatusV2.CAS2_OFFER_ACCEPTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Offer accepted",
  ),
  CANCELLED(
    apiStatus = ServiceStatusV2.CAS2_CANCELLED,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Cancelled",
  ),
  AWAITING_ARRIVAL(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_ARRIVAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting arrival",
  ),
  ARRIVED(
    apiStatus = ServiceStatusV2.CAS2_ARRIVED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_WITHDRAWN,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Withdrawn",
  ),
  NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS2_NOT_ELIGIBLE,
    hasFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  HIDE(
    apiStatus = ServiceStatusV2.CAS2_HIDE,
    uiStatusName = "Hidden",
  ),
  ;

  override val service = ServiceType.CAS2
}
