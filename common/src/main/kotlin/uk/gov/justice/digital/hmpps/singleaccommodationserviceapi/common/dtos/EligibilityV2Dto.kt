package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos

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
)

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

enum class ServiceStatusV2 {
  // PPC Service Statuses
  PPC_NOT_STARTED,
  PPC_NOT_ELIGIBLE,
  PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES,
  PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION,
  PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
  PPC_UPSTREAM_ERROR,

  // CAS1 Service Statuses
  CAS1_PLACEMENT_BOOKED,
  CAS1_UPCOMING,
  CAS1_NOT_STARTED,
  CAS1_NOT_SUBMITTED,
  CAS1_INFO_REQUESTED,
  CAS1_SUBMITTED,
  CAS1_NOT_ARRIVED,
  CAS1_PLACEMENT_CANCELLED,
  CAS1_PLACEMENT_REQUEST_NOT_STARTED,
  CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED,
  CAS1_PLACEMENT_REQUEST_WITHDRAWN,
  CAS1_PLACEMENT_REQUEST_SUBMITTED,
  CAS1_PLACEMENT_REQUEST_REJECTED,
  CAS1_APPLICATION_REJECTED,
  CAS1_ARRIVED,
  CAS1_NOT_ELIGIBLE,
  CAS1_UPSTREAM_ERROR,

  // CAS2 Service Statuses
  CAS2_OFFER_DECLINED_OR_WITHDRAWN,
  CAS2_SUBMITTED,
  CAS2_NOT_STARTED,
  CAS2_NOT_SUBMITTED,
  CAS2_UPCOMING,
  CAS2_MORE_INFORMATION_NEEDED,
  CAS2_AWAITING_DECISION,
  CAS2_ON_WAITING_LIST,
  CAS2_PLACE_OFFERED,
  CAS2_OFFER_ACCEPTED,
  CAS2_CANCELLED,
  CAS2_AWAITING_ARRIVAL,
  CAS2_ARRIVED,
  CAS2_WITHDRAWN,
  CAS2_NOT_ELIGIBLE,
  CAS2_UPSTREAM_ERROR,

  // CAS3 Service Statuses
  CAS3_NOT_ARRIVED,
  CAS3_SUBMITTED,
  CAS3_UPCOMING,
  CAS3_NOT_STARTED,
  CAS3_NOT_STARTED_NEW,
  CAS3_NOT_SUBMITTED,
  CAS3_REJECTED,
  CAS3_BEDSPACE_OFFERED,
  CAS3_BOOKING_CONFIRMED,
  CAS3_ARRIVED,
  CAS3_BOOKING_CANCELLED,
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION,
  CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS,
  CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION,
  CAS3_CANNOT_START_YET_SUBMIT_CRS,
  CAS3_CANNOT_START_YET_SUBMIT_DTR,
  CAS3_NOT_ELIGIBLE,
  CAS3_UPSTREAM_ERROR,

  // CRS Service Statuses
  CRS_NOT_STARTED_REFERRAL,
  CRS_NOT_STARTED_ACCOMMODATION_REFERRAL,
  CRS_UPCOMING_ACCOMMODATION_REFERRAL,
  CRS_UPCOMING_REFERRAL,
  CRS_SUBMITTED,
  CRS_NOT_REQUIRED,
  CRS_UPSTREAM_ERROR,

  // DTR Service Statuses
  DTR_SUBMITTED,
  DTR_UPCOMING,
  DTR_NOT_STARTED,
  DTR_ACCEPTED,
  DTR_NOT_ACCEPTED,
  DTR_NOT_REQUIRED,
  DTR_UPSTREAM_ERROR,

  // PA Service Statuses
  PA_NOT_STARTED,
  PA_NOT_ELIGIBLE,
  PA_COMPLETED,
  PA_UPSTREAM_ERROR,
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
  NO_IMMINENT_RISK,
  RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES,
  PPC_ENHANCED_SUPERVISION_REQUIRED,
  CAS1_NOT_STARTABLE,
  NO_PPC_ANSWERS,
  CAS1_STARTABLE,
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
