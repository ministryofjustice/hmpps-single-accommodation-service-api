package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos

import com.fasterxml.jackson.annotation.JsonValue
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.util.requireXor
import java.time.LocalDate
import java.util.UUID

data class EligibilityV2Dto(
  val crn: String,
  val cas1: Cas1ServiceResultWrapper,
  val cas2: Cas2ServiceResultWrapper,
  val cas3: Cas3ServiceResultWrapper,
  val dtr: DtrServiceResultWrapper,
  val crs: CrsServiceResultWrapper,
  val pa: PaServiceResultWrapper,
  val ppc: PpcServiceResultWrapper,
)

data class ServiceResultV2(
  val serviceStatus: ServiceStatusV2,
  val actionStartDate: LocalDate? = null,
  val url: String? = null,
  val failureReasons: List<FailureReason> = emptyList(),
) {
  init {
    requireXor(
      serviceStatus.isUpcoming,
      actionStartDate == null,
    ) {
      "Action start date is required for upcoming statuses and forbidden otherwise"
    }
  }
}

data class ServiceResultSpec(
  val serviceStatus: ServiceStatusV2,
  val url: String? = null,
  val failureReasons: List<FailureReason> = emptyList(),
) {
  fun toResult(actionStartDate: LocalDate? = null) = ServiceResultV2(
    serviceStatus = serviceStatus,
    actionStartDate = actionStartDate,
    url = url,
    failureReasons = failureReasons,
  )
}

interface ServiceResultWrapper {
  val serviceResult: ServiceResultV2
  val actionPosition: Int
}

data class PaServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
) : ServiceResultWrapper

data class PpcServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
) : ServiceResultWrapper

data class DtrServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
  val caseId: UUID?,
  val submission: DtrSubmissionDto?,
) : ServiceResultWrapper

data class Cas1ServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
  val cas1Application: Cas1ApplicationDto?,
) : ServiceResultWrapper

data class Cas2ServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
  val cas2Application: Cas2ApplicationDto?,
) : ServiceResultWrapper

data class Cas3ServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
  val cas3Application: Cas3ApplicationDto?,
) : ServiceResultWrapper

data class CrsServiceResultWrapper(
  override val serviceResult: ServiceResultV2,
  override val actionPosition: Int,
  val commissionedRehabilitativeServices: CommissionedRehabilitativeServicesDto?,
) : ServiceResultWrapper

data class Link(
  val text: String,
  val type: LinkType? = null,
)

object EligibilityKeys {
  const val START_PUBLIC_PROTECTION_CHECKER = "Start public protection checker"

  // CAS1/CAS2
  const val CREATE_NEW_PLACEMENT_REQUEST = "Create new placement request" // LINK TEXT
  const val CREATE_PLACEMENT_REQUEST = "Create placement request" // LINK TEXT
  const val START_NEW_APPLICATION = "Start new application" // LINK TEXT
  const val START_APPLICATION = "Start application" // LINK TEXT
  const val CONTINUE_APPLICATION = "Continue application" // LINK TEXT
  const val VIEW_APPLICATION = "View application" // LINK TEXT

  // CAS3
  const val START_REFERRAL = "Start referral" // LINK TEXT
  const val START_NEW_REFERRAL = "Start new referral" // LINK TEXT
  const val VIEW_REFERRAL = "View referral" // LINK TEXT
  const val CONTINUE_REFERRAL = "Continue referral" // LINK TEXT

  // DTR
  const val ADD_REFERRAL_DETAILS = "Add referral details" // LINK TEXT
  const val ADD_OUTCOME = "Add outcome" // LINK TEXT

  // CRS
  const val VIEW_REFER_AND_MONITOR = "View refer and monitor" // LINK TEXT
}

enum class ServiceStatusV2(
  val service: ServiceType,
  val proposedAction: CaseActionType? = null,
  val link: Link? = null,
  val isUpcoming: Boolean = false,
  val blockingStatusReason: BlockingReason? = null,
  val retainsFailureReasons: Boolean = false,
  val uiStatusName: String,
) {

  // PPC Service Statuses
  PPC_NOT_STARTED(
    service = ServiceType.PPC,
    proposedAction = CaseActionType.START_PPC,
    link = Link(text = EligibilityKeys.START_PUBLIC_PROTECTION_CHECKER, type = LinkType.PPC_START_CHECKER),
    uiStatusName = "Not Started",
  ),
  PPC_NOT_REQUIRED(
    service = ServiceType.PPC,
    retainsFailureReasons = true,
    uiStatusName = "Not Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED(
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED(
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Not Required",
  ),
  PPC_UPSTREAM_ERROR(
    service = ServiceType.PPC,
    uiStatusName = "Upstream Error",
  ),

  // CAS1 Service Statuses
  CAS1_PLACEMENT_BOOKED(
    service = ServiceType.CAS1,
    link = Link(
      text = EligibilityKeys.VIEW_APPLICATION,
      type = LinkType.CAS1_VIEW_APPLICATION,
    ),
    uiStatusName = "Placement booked",
  ),
  CAS1_UPCOMING(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS1_NOT_STARTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  CAS1_NOT_SUBMITTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CONTINUE_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  CAS1_INFO_REQUESTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.PROVIDE_INFORMATION,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Information requested",
  ),
  CAS1_SUBMITTED(
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  CAS1_NOT_ARRIVED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Not arrived",
  ),
  CAS1_PLACEMENT_CANCELLED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement cancelled",
  ),
  CAS1_PLACEMENT_REQUEST_NOT_STARTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request not started",
  ),
  CAS1_PLACEMENT_REQUEST_WITHDRAWN(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request withdrawn",
  ),
  CAS1_PLACEMENT_REQUEST_SUBMITTED(
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request submitted",
  ),
  CAS1_PLACEMENT_REQUEST_REJECTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.CREATE_PLACEMENT,
    link = Link(text = EligibilityKeys.CREATE_NEW_PLACEMENT_REQUEST, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Placement request rejected",
  ),
  CAS1_APPLICATION_REJECTED(
    service = ServiceType.CAS1,
    proposedAction = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS1_START_APPLICATION),
    uiStatusName = "Application rejected",
  ),
  CAS1_ARRIVED(
    service = ServiceType.CAS1,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS1_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  CAS1_NOT_ELIGIBLE(
    service = ServiceType.CAS1,
    retainsFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS1_UPSTREAM_ERROR(
    service = ServiceType.CAS1,
    uiStatusName = "Upstream Error",
  ),

  // CAS2 Service Statuses
  CAS2_OFFER_DECLINED_OR_WITHDRAWN(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Offer declined or withdrawn",
  ),
  CAS2_SUBMITTED(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Submitted",
  ),
  CAS2_NOT_STARTED(
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.START_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Not started",
  ),
  CAS2_NOT_SUBMITTED(
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.CONTINUE_A_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Not submitted",
  ),
  CAS2_UPCOMING(
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.START_CAS2_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS2_MORE_INFORMATION_NEEDED(
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.PROVIDE_MORE_INFORMATION_FOR_CAS2_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "More information needed",
  ),
  CAS2_AWAITING_DECISION(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting decision",
  ),
  CAS2_ON_WAITING_LIST(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "On waiting list",
  ),
  CAS2_PLACE_OFFERED(
    service = ServiceType.CAS2,
    proposedAction = CaseActionType.REPLY_TO_CAS2_PLACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Place offered",
  ),
  CAS2_OFFER_ACCEPTED(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Offer accepted",
  ),
  CAS2_CANCELLED(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Cancelled",
  ),
  CAS2_AWAITING_ARRIVAL(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Awaiting arrival",
  ),
  CAS2_ARRIVED(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.VIEW_APPLICATION, type = LinkType.CAS2_VIEW_APPLICATION),
    uiStatusName = "Arrived",
  ),
  CAS2_WITHDRAWN(
    service = ServiceType.CAS2,
    link = Link(text = EligibilityKeys.START_NEW_APPLICATION, type = LinkType.CAS2_START_APPLICATION),
    uiStatusName = "Withdrawn",
  ),
  CAS2_NOT_ELIGIBLE(
    service = ServiceType.CAS2,
    retainsFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS2_UPSTREAM_ERROR(
    service = ServiceType.CAS2,
    uiStatusName = "Upstream Error",
  ),

  // CAS3 Service Statuses
  CAS3_NOT_ARRIVED(
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not arrived",
  ),
  CAS3_SUBMITTED(
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Submitted",
  ),
  CAS3_UPCOMING(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CAS3_NOT_STARTED(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  CAS3_NOT_STARTED_NEW(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Not started",
  ),
  CAS3_NOT_SUBMITTED(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.CONTINUE_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.CONTINUE_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Not submitted",
  ),
  CAS3_REJECTED(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.START_CAS3_REFERRAL,
    link = Link(text = EligibilityKeys.START_NEW_REFERRAL, type = LinkType.CAS3_START_REFERRAL),
    uiStatusName = "Rejected",
  ),
  CAS3_BEDSPACE_OFFERED(
    service = ServiceType.CAS3,
    proposedAction = CaseActionType.REPLY_TO_CAS3_BEDSPACE_OFFER,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Bedspace offered",
  ),
  CAS3_BOOKING_CONFIRMED(
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking confirmed",
  ),
  CAS3_ARRIVED(
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Arrived",
  ),
  CAS3_BOOKING_CANCELLED(
    service = ServiceType.CAS3,
    link = Link(text = EligibilityKeys.VIEW_REFERRAL, type = LinkType.CAS3_VIEW_REFERRAL),
    uiStatusName = "Booking cancelled",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION(
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_ACCOMMODATION_BEFORE_CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS(
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_AND_CRS_BEFORE_CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION(
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_ACCOMMODATION_BEFORE_CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_CRS(
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_CRS_BEFORE_CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_CANNOT_START_YET_SUBMIT_DTR(
    service = ServiceType.CAS3,
    blockingStatusReason = BlockingReason.SUBMIT_DTR_BEFORE_CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Cannot start yet",
  ),
  CAS3_NOT_ELIGIBLE(
    service = ServiceType.CAS3,
    retainsFailureReasons = true,
    uiStatusName = "Not eligible",
  ),
  CAS3_UPSTREAM_ERROR(
    service = ServiceType.CAS3,
    uiStatusName = "Upstream Error",
  ),

  // CRS Service Statuses
  CRS_NOT_STARTED_REFERRAL(
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  CRS_NOT_STARTED_ACCOMMODATION_REFERRAL(
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Not started",
  ),
  CRS_UPCOMING_ACCOMMODATION_REFERRAL(
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CRS_UPCOMING_REFERRAL(
    service = ServiceType.CRS,
    proposedAction = CaseActionType.SUBMIT_CRS_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  CRS_SUBMITTED(
    service = ServiceType.CRS,
    link = Link(text = EligibilityKeys.VIEW_REFER_AND_MONITOR),
    uiStatusName = "Submitted",
  ),
  CRS_NOT_REQUIRED(
    service = ServiceType.CRS,
    retainsFailureReasons = true,
    uiStatusName = "Not required",
  ),
  CRS_UPSTREAM_ERROR(
    service = ServiceType.CRS,
    uiStatusName = "Upstream Error",
  ),

  // DTR Service Statuses
  DTR_SUBMITTED(
    service = ServiceType.DTR,
    proposedAction = CaseActionType.ADD_DTR_OUTCOME,
    link = Link(text = EligibilityKeys.ADD_OUTCOME),
    uiStatusName = "Submitted",
  ),
  DTR_UPCOMING(
    service = ServiceType.DTR,
    proposedAction = CaseActionType.SUBMIT_DTR_REFERRAL,
    isUpcoming = true,
    uiStatusName = "Upcoming",
  ),
  DTR_NOT_STARTED(
    service = ServiceType.DTR,
    proposedAction = CaseActionType.ADD_DTR_REFERRAL_DETAILS,
    link = Link(text = EligibilityKeys.ADD_REFERRAL_DETAILS),
    uiStatusName = "Not started",
  ),
  DTR_ACCEPTED(
    service = ServiceType.DTR,
    uiStatusName = "Accepted",
  ),
  DTR_NOT_ACCEPTED(
    service = ServiceType.DTR,
    uiStatusName = "Not accepted",
  ),
  DTR_NOT_REQUIRED(
    service = ServiceType.DTR,
    retainsFailureReasons = true,
    uiStatusName = "Not required",
  ),
  DTR_UPSTREAM_ERROR(
    service = ServiceType.DTR,
    uiStatusName = "Upstream Error",
  ),

  // PA Service Statuses
  PA_NOT_STARTED(
    service = ServiceType.PA,
    proposedAction = CaseActionType.ADD_AND_CONFIRM_PROPOSED_ADDRESS,
    uiStatusName = "Not Started",
  ),
  PA_NOT_ELIGIBLE(
    service = ServiceType.PA,
    retainsFailureReasons = true,
    uiStatusName = "Not Eligible",
  ),
  PA_COMPLETED(
    service = ServiceType.PA,
    uiStatusName = "Completed",
  ),
  PA_UPSTREAM_ERROR(
    service = ServiceType.PA,
    uiStatusName = "Upstream Error",
  ),
  ;

  // Serialize the enum name in API responses instead of the diagnostic toString() value.
  @JsonValue
  fun apiValue(): String = name

  override fun toString(): String = "ServiceStatusV2(name=${this.name}, service=$service, " +
    "proposedAction=$proposedAction, link=$link, isUpcoming=$isUpcoming, " +
    "blockingStatusReason=$blockingStatusReason, retainsFailureReasons=$retainsFailureReasons, " +
    "uiStatusName='$uiStatusName')"
}

enum class LinkType {
  PPC_START_CHECKER,
  CAS1_START_APPLICATION,
  CAS1_VIEW_APPLICATION,
  CAS2_START_APPLICATION,
  CAS2_VIEW_APPLICATION,
  CAS3_START_REFERRAL,
  CAS3_VIEW_REFERRAL,
}

enum class FailureReason {
  MALE_NOT_HIGH_RISK_TIER,
  NON_MALE_NOT_HIGH_RISK_TIER,
  NOT_IN_PRISON_OR_CAS1_ACCOMMODATION,
  INVALID_CURRENT_ACCOMMODATION_TYPE,
  INVALID_TIER,
  CRS_NOT_LIVE,
  HAS_NEXT_ACCOMMODATION,
  DTR_REFERRAL_EXPIRED,
  SUITABLE_CAS1_APPLICATION,
  SUITABLE_CAS3_APPLICATION,
  IS_SETTLED,
  UNDER_18,
  IN_CAS2_ACCOMMODATION,
  IN_CAS3_ACCOMMODATION,
  IN_COMMUNITY,
  SEXUAL_OFFENCE_REGISTRATIONS_PRESENT,
  IN_PRISON_NO_RELEASE_DATE,
  HAS_NO_ROSH_LEVEL,
  HAS_NO_HIGH_ROSH_LEVEL,
}

enum class BlockingReason {
  // CAS3 PREREQUISITES
  SUBMIT_DTR_BEFORE_CAS3,
  SUBMIT_CRS_BEFORE_CAS3,
  SUBMIT_CRS_ACCOMMODATION_BEFORE_CAS3,
  SUBMIT_DTR_AND_CRS_BEFORE_CAS3,
  SUBMIT_DTR_AND_CRS_ACCOMMODATION_BEFORE_CAS3,
}

enum class ServiceType {
  PPC,
  CAS1,
  CAS2,
  CAS3,
  DTR,
  CRS,
  PA,
}
