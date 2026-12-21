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
) : EligibilityTreeResultStatus {
  OFFER_DECLINED_OR_WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_OFFER_DECLINED_OR_WITHDRAWN,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
  ),
  SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_SUBMITTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  NOT_STARTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_STARTED,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
  ),
  NOT_SUBMITTED(
    apiStatus = ServiceStatusV2.CAS2_NOT_SUBMITTED,
    proposedAction = CaseActionType.CONTINUE_A_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  UPCOMING(
    apiStatus = ServiceStatusV2.CAS2_UPCOMING,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    isUpcoming = true,
  ),
  MORE_INFORMATION_NEEDED(
    apiStatus = ServiceStatusV2.CAS2_MORE_INFORMATION_NEEDED,
    proposedAction = CaseActionType.PROVIDE_MORE_INFORMATION_FOR_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  AWAITING_DECISION(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_DECISION,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  ON_WAITING_LIST(
    apiStatus = ServiceStatusV2.CAS2_ON_WAITING_LIST,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  PLACE_OFFERED(
    apiStatus = ServiceStatusV2.CAS2_PLACE_OFFERED,
    proposedAction = CaseActionType.REPLY_TO_CAS2_PLACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  OFFER_ACCEPTED(
    apiStatus = ServiceStatusV2.CAS2_OFFER_ACCEPTED,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  CANCELLED(
    apiStatus = ServiceStatusV2.CAS2_CANCELLED,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
  ),
  AWAITING_ARRIVAL(
    apiStatus = ServiceStatusV2.CAS2_AWAITING_ARRIVAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
  ),
  WITHDRAWN(
    apiStatus = ServiceStatusV2.CAS2_WITHDRAWN,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
  ),
  NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.CAS2_NOT_ELIGIBLE,
    hasFailureReasons = true,
  ),
  HIDE(
    apiStatus = ServiceStatusV2.CAS2_HIDE,
  ),
  ;

  override val service = ServiceType.CAS2
}
