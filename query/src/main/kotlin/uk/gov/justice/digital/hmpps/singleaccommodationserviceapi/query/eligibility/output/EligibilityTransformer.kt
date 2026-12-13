package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output

import org.slf4j.LoggerFactory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AssessmentDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ApplicationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1AssessmentSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PlacementPairDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PlacementSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1RequestForPlacementSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2AssessmentStatusDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2CohortDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2MarkedAsArrivedDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2ServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2SubmittedApplicationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ExternalPreviousBookingCancellationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ExternalPreviousBookingDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CommissionedRehabilitativeServicesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CrsServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CrsStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PaServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PlacementApplicationDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PpcServiceResultWrapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.WithdrawPlacementRequestReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1AssessmentSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ExternalRequestForPlacementOutcome
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1Staff
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2MarkedAsArrived
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2Staff
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingPremises
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ExternalPreviousBookingCancellation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3PreviousBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Staff
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.commissionedrehabilitativeservices.CommissionedRehabilitativeServices
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.commissionedrehabilitativeservices.CrsReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus as Cas1ApplicationStatusInfra
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus as Cas1PlacementStatusInfra
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus as Cas1RequestForPlacementStatusInfra
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus as Cas3ApplicationStatusInfra
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3AssessmentStatus as Cas3AssessmentStatusInfra
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus as Cas3BookingStatusInfra

@Suppress("TooManyFunctions")
object EligibilityTransformer {

  private val log = LoggerFactory.getLogger(javaClass)

  fun getServiceResultActionOrder(
    cas1: EligibilityTreeResult<EligibilityTreeResultStatus>,
    cas2: EligibilityTreeResult<EligibilityTreeResultStatus>,
    cas3: EligibilityTreeResult<EligibilityTreeResultStatus>,
    dtr: EligibilityTreeResult<EligibilityTreeResultStatus>,
    crs: EligibilityTreeResult<EligibilityTreeResultStatus>,
    pa: EligibilityTreeResult<EligibilityTreeResultStatus>,
    ppc: EligibilityTreeResult<EligibilityTreeResultStatus> =
      EligibilityTreeResult(serviceStatus = PpcEligibilityTreeStatus.NOT_REQUIRED),
  ) = listOf(dtr, crs, ppc, cas1, cas2, cas3, pa)
    .filter { it.serviceStatus.proposedAction != null }
    .sortedWith(compareBy(nullsLast()) { it.actionStartDate })

  fun toServiceResultV2(result: EligibilityTreeResult<EligibilityTreeResultStatus>) = ServiceResultV2(
    serviceStatus = requireNotNull(result.serviceStatus.apiStatus) {
      "${result.serviceStatus.name} is an internal tree status and has no API status"
    },
    actionStartDate = result.actionStartDate,
    url = result.url,
    failureReasons = result.failureReasons,
  )

  fun toEligibilityDto(
    crn: String,
    cas1: EligibilityTreeResult<EligibilityTreeResultStatus>,
    cas2: EligibilityTreeResult<EligibilityTreeResultStatus>,
    cas3: EligibilityTreeResult<EligibilityTreeResultStatus>,
    dtr: EligibilityTreeResult<EligibilityTreeResultStatus>,
    crs: EligibilityTreeResult<EligibilityTreeResultStatus>,
    pa: EligibilityTreeResult<EligibilityTreeResultStatus>,
    data: DomainData,
    ppc: EligibilityTreeResult<EligibilityTreeResultStatus> =
      EligibilityTreeResult(serviceStatus = PpcEligibilityTreeStatus.NOT_REQUIRED),
  ): EligibilityV2Dto {
    val serviceResultActionOrder = getServiceResultActionOrder(cas1, cas2, cas3, dtr, crs, pa, ppc)

    return EligibilityV2Dto(
      crn = crn,
      cas1 = Cas1ServiceResultWrapper(
        serviceResult = toServiceResultV2(cas1),
        cas1Application = toCas1ApplicationDto(cas1.serviceStatus, data.cas1Application),
        actionPosition = serviceResultActionOrder.indexOf(cas1),
      ),
      cas2 = Cas2ServiceResultWrapper(
        serviceResult = toServiceResultV2(cas2),
        cas2Application = toCas2ApplicationDto(data.cas2Application),
        actionPosition = serviceResultActionOrder.indexOf(cas2),
      ),
      cas3 = Cas3ServiceResultWrapper(
        serviceResult = toServiceResultV2(cas3),
        cas3Application = toCas3ApplicationDto(data.cas3Application),
        actionPosition = serviceResultActionOrder.indexOf(cas3),
      ),
      dtr = DtrServiceResultWrapper(
        serviceResult = toServiceResultV2(dtr),
        caseId = data.dutyToRefer?.caseId,
        submission = data.dutyToRefer?.submission?.takeIf { surfacesReferralData(dtr) },
        actionPosition = serviceResultActionOrder.indexOf(dtr),
      ),
      crs = CrsServiceResultWrapper(
        serviceResult = toServiceResultV2(crs),
        commissionedRehabilitativeServices = toCommissionedRehabilitativeServicesDto(
          data.commissionedRehabilitativeServices,
        )
          ?.takeIf { crs.serviceStatus == CrsEligibilityTreeStatus.SUBMITTED },
        actionPosition = serviceResultActionOrder.indexOf(crs),
      ),
      pa = PaServiceResultWrapper(
        serviceResult = toServiceResultV2(pa),
        actionPosition = serviceResultActionOrder.indexOf(pa),
      ),
      ppc = PpcServiceResultWrapper(
        serviceResult = toServiceResultV2(ppc),
        actionPosition = serviceResultActionOrder.indexOf(ppc),
      ),
    )
  }

  fun toFailedEligibilityDto(
    crn: String,
  ) = EligibilityV2Dto(
    crn = crn,
    cas1 = Cas1ServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.CAS1),
      cas1Application = null,
      actionPosition = -1,
    ),
    cas2 = Cas2ServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.CAS2),
      cas2Application = null,
      actionPosition = -1,
    ),
    cas3 = Cas3ServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.CAS3),
      cas3Application = null,
      actionPosition = -1,
    ),
    dtr = DtrServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.DTR),
      caseId = null,
      submission = null,
      actionPosition = -1,
    ),
    crs = CrsServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.CRS),
      commissionedRehabilitativeServices = null,
      actionPosition = -1,
    ),
    pa = PaServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.PA),
      actionPosition = -1,
    ),
    ppc = PpcServiceResultWrapper(
      serviceResult = toUpstreamErrorServiceResult(ServiceType.PPC),
      actionPosition = -1,
    ),
  )

  fun toUpstreamErrorServiceResult(service: ServiceType) = ServiceResultV2(
    serviceStatus = toUpstreamErrorServiceStatus(service),
  )

  fun toUpstreamErrorServiceStatus(service: ServiceType) = when (service) {
    ServiceType.CAS2 -> ServiceStatusV2.CAS2_UPSTREAM_ERROR
    ServiceType.CAS3 -> ServiceStatusV2.CAS3_UPSTREAM_ERROR
    ServiceType.CAS1 -> ServiceStatusV2.CAS1_UPSTREAM_ERROR
    ServiceType.PA -> ServiceStatusV2.PA_UPSTREAM_ERROR
    ServiceType.DTR -> ServiceStatusV2.DTR_UPSTREAM_ERROR
    ServiceType.CRS -> ServiceStatusV2.CRS_UPSTREAM_ERROR
    ServiceType.PPC ->
      ServiceStatusV2.PPC_UPSTREAM_ERROR
  }

  // DTR referral data should only be surfaced when a referral exists and has relevant service status to show the data
  private val surfacingStatuses = setOf(
    DtrEligibilityTreeStatus.SUBMITTED,
    DtrEligibilityTreeStatus.ACCEPTED,
    DtrEligibilityTreeStatus.NOT_ACCEPTED,
  )

  private fun surfacesReferralData(
    result: EligibilityTreeResult<EligibilityTreeResultStatus>,
  ) = result.serviceStatus in surfacingStatuses

  private fun toCas3ApplicationDto(
    cas3Application: Cas3Application?,
  ) = cas3Application?.let { application ->

    val submittedApplication = application.submittedApplication
    val latestBooking = submittedApplication?.latestBooking

    Cas3ApplicationDto(
      id = application.id,
      createdAt = application.createdAt,
      applicationStatus = toCas3ApplicationStatus(application.applicationStatus),
      assessmentStatus = toCas3AssessmentStatus(submittedApplication?.assessmentStatus),
      bookingStatus = toCas3BookingStatus(latestBooking?.status),
      applicationSubmittedDate = submittedApplication?.submittedDate,
      createdBy = toCas3StaffDto(application.createdBy),
      applicationRejectedReason = submittedApplication?.assessmentRejectionReason,
      bookingProvisionalOfferSentDate = latestBooking?.provisionalOfferSentDate,
      previousBookings = toPreviousBookings(submittedApplication?.previousBookings),
      premises = latestBooking?.let { toCas3PremisesSummaryDto(it.premises) },
      uiUrl = application.uiUrl,
      cancellation = toCancellation(latestBooking?.cancellation),
    )
  }

  private fun toCas1PremisesSummaryDto(
    placement: Cas1PlacementV2,
  ) = Cas1PremisesSummaryDto(
    startDate = placement.canonicalArrivalDate,
    endDate = placement.canonicalDepartureDate,
    addressLine1 = placement.premises.addressLine1,
    addressLine2 = placement.premises.addressLine2,
    town = placement.premises.town,
    postcode = placement.premises.postcode,
  )

  private fun toCas3PremisesSummaryDto(
    premises: Cas3BookingPremises?,
  ) = premises?.let { premises ->
    Cas3PremisesSummaryDto(
      startDate = premises.startDate,
      endDate = premises.endDate,
      addressLine1 = premises.addressLine1,
      addressLine2 = premises.addressLine2,
      town = premises.town,
      postcode = premises.postcode,
      name = premises.name,
    )
  }

  private fun toCas2ApplicationDto(
    cas2Application: Cas2ApplicationDomainData?,
  ) = cas2Application?.let { application ->
    Cas2ApplicationDto(
      uiUrl = application.application.uiUrl,
      id = application.application.id,
      submittedApplication = toCas2SubmittedApplicationSummaryDto(application),
      createdAt = application.application.createdAt,
      createdBy = toCas2StaffDto(application.application.createdBy),
      cohort = toCas2CohortDto(application.application.cohort),
    )
  }

  private fun toCas1StaffDto(
    staff: Cas1Staff,
  ) = Cas1StaffDto(
    name = staff.name,
    username = staff.username,
    staffCode = staff.staffCode,
  )

  private fun toCas2StaffDto(
    staff: Cas2Staff,
  ) = Cas2StaffDto(
    name = staff.name,
    username = staff.username,
    deliusStaffCode = staff.deliusStaffCode,
    nomisStaffId = staff.nomisStaffId,
    userType = staff.userType,
  )

  private fun toCas2CohortDto(
    cohort: String?,
  ) = when (cohort) {
    null -> null
    "atcr" -> Cas2CohortDto.ALTERNATIVE_TO_CUSTODIAL_RECALL
    "hcrd" -> Cas2CohortDto.HOMELESS_AT_CONDITIONAL_RELEASE_DATE
    "hefr" -> Cas2CohortDto.HOMELESS_AT_END_OF_FIXED_TERM_RECALL
    "isc" -> Cas2CohortDto.INTENSIVE_SUPERVISION_COURTS
    "rarr" -> Cas2CohortDto.RISK_ASSESSED_RECALL_REVIEW
    "from_ap" -> Cas2CohortDto.REFERRAL_FROM_APPROVED_PREMISES
    else -> {
      log.error("Unexpected cohort value: $cohort")
      Cas2CohortDto.UNKNOWN
    }
  }

  private fun toCas2AssessmentStatusDto(
    assessmentStatus: Cas2AssessmentStatus?,
  ) = when (assessmentStatus) {
    Cas2AssessmentStatus.MORE_INFO_REQUESTED -> Cas2AssessmentStatusDto.MORE_INFO_REQUESTED
    Cas2AssessmentStatus.AWAITING_DECISION -> Cas2AssessmentStatusDto.AWAITING_DECISION
    Cas2AssessmentStatus.ON_WAITING_LIST -> Cas2AssessmentStatusDto.ON_WAITING_LIST
    Cas2AssessmentStatus.PLACE_OFFERED -> Cas2AssessmentStatusDto.PLACE_OFFERED
    Cas2AssessmentStatus.OFFER_ACCEPTED -> Cas2AssessmentStatusDto.OFFER_ACCEPTED
    Cas2AssessmentStatus.OFFER_DECLINED -> Cas2AssessmentStatusDto.OFFER_DECLINED
    Cas2AssessmentStatus.WITHDRAWN -> Cas2AssessmentStatusDto.WITHDRAWN
    Cas2AssessmentStatus.CANCELLED -> Cas2AssessmentStatusDto.CANCELLED
    Cas2AssessmentStatus.AWAITING_ARRIVAL -> Cas2AssessmentStatusDto.AWAITING_ARRIVAL
    null -> null
  }

  private fun toCas1ApplicationDto(
    serviceStatus: EligibilityTreeResultStatus,
    cas1ApplicationDomainData: Cas1ApplicationDomainData,
  ): Cas1ApplicationDto? {
    val application = cas1ApplicationDomainData.applicationFor(serviceStatus)
      ?: return null

    return Cas1ApplicationDto(
      id = application.id,
      applicationStatus = toCas1ApplicationStatus(application.status),
      requestForPlacementStatus = toCas1RequestForPlacementStatus(
        cas1ApplicationDomainData.currentOutcome?.requestForPlacement?.status,
      ),
      placementStatus = toCas1PlacementStatus(cas1ApplicationDomainData.currentOutcome?.placement?.status),
      uiUrl = application.uiUrl,
      application = toCas1ApplicationSummaryDto(application),
      assessment = toCas1AssessmentSummaryDto(application.submittedApplication?.assessment),
      requestForPlacement = toRequestForPlacementDto(cas1ApplicationDomainData.currentOutcome?.requestForPlacement),
      placement = toPlacementDto(cas1ApplicationDomainData.currentOutcome?.placement),
      placementHistory = toPlacementHistory(cas1ApplicationDomainData.historyExcludingCurrentOutcome),
    )
  }

  private fun toPlacementHistory(
    placementHistory: List<Cas1ExternalRequestForPlacementOutcome>,
  ) = placementHistory.map { outcome ->
    Cas1PlacementPairDto(
      requestForPlacement = toRequestForPlacementDto(outcome.requestForPlacement),
      placement = toPlacementDto(outcome.placement),
      dateApplied = outcome.statusLastUpdated.toLocalDate(),
    )
  }

  private fun toPreviousBookings(
    previousBookings: List<Cas3PreviousBooking>?,
  ) = previousBookings?.map { booking ->
    Cas3ExternalPreviousBookingDto(
      bookingStatus = toCas3BookingStatus(booking.bookingStatus),
      cancellation = toCancellation(booking.cancellation),
    )
  }

  private fun toCancellation(
    cancellation: Cas3ExternalPreviousBookingCancellation?,
  ) = cancellation?.let {
    Cas3ExternalPreviousBookingCancellationDto(
      cancellationDate = it.cancellationDate,
      cancellationReason = it.cancellationReason,
    )
  }

  private fun toCas1ApplicationSummaryDto(
    application: Cas1ApplicationV2,
  ) = Cas1ApplicationSummaryDto(
    id = application.id,
    status = toCas1ApplicationStatus(application.status),
    createdAt = application.createdAt,
    createdBy = toCas1StaffDto(application.createdBy),
    submittedAt = application.submittedApplication?.submittedAt,
    expiresAt = application.expiresAt,
  )

  private fun toCas2SubmittedApplicationSummaryDto(
    cas2Application: Cas2ApplicationDomainData?,
  ) = cas2Application?.application?.submittedApplication?.let {
    Cas2SubmittedApplicationSummaryDto(
      submittedAt = it.submittedAt,
      latestAssessmentStatus = toCas2AssessmentStatusDto(it.latestAssessmentStatus),
      offerDeclinedReason = it.offerDeclinedReason,
      cancelledReason = it.cancelledReason,
      markedAsArrived = toCas2MarkedAsArrivedDto(it.markedAsArrived, cas2Application.staffNameMarkedAsArrived),
    )
  }

  private fun toCas2MarkedAsArrivedDto(
    markedAsArrived: Cas2MarkedAsArrived?,
    staffNameMarkedAsArrived: String?,
  ) = markedAsArrived?.let {
    Cas2MarkedAsArrivedDto(
      dateTime = it.dateTime,
      arrivedByUsername = it.arrivedByUsername,
      arrivedByName = staffNameMarkedAsArrived,
    )
  }

  private fun toRequestForPlacementDto(
    requestForPlacement: Cas1RequestForPlacementSummaryV2?,
  ) = requestForPlacement?.let {
    Cas1RequestForPlacementSummaryDto(
      status = toCas1RequestForPlacementStatus(it.status),
      decision = toRequestForPlacementDecision(it.decision),
      rejectionReason = it.rejectionReason,
      submittedBy = toCas1StaffDto(it.submittedBy),
      submittedAt = it.submittedAt,
      withdrawalReason = toWithdrawalReason(it.withdrawal?.withdrawalReason),
      withdrawalDate = it.withdrawal?.withdrawalDate,
      expectedArrivalDate = it.expectedArrivalDate,
      durationDays = it.durationDays,
    )
  }

  private fun toPlacementDto(
    placement: Cas1PlacementV2?,
  ) = placement?.let {
    Cas1PlacementSummaryDto(
      status = toCas1PlacementStatus(it.status),
      actualArrivalDate = it.actualArrivalDate,
      actualDepartureDate = it.actualDepartureDate,
      cancellationReason = it.cancellationReason,
      premises = toCas1PremisesSummaryDto(it),
      expectedDepartureDate = it.expectedDepartureDate,
    )
  }

  private fun toCas1AssessmentSummaryDto(
    assessment: Cas1AssessmentSummary?,
  ) = assessment?.let {
    Cas1AssessmentSummaryDto(
      decision = toAssessmentDecision(assessment.decision),
      rejectionRationale = assessment.rejectionRationale,
    )
  }

  private fun toCas3StaffDto(
    staff: Cas3Staff,
  ) = Cas3StaffDto(
    name = staff.name,
    username = staff.username,
    staffCode = staff.staffCode,
  )

  private fun toCommissionedRehabilitativeServicesDto(
    commissionedRehabilitativeServices: CommissionedRehabilitativeServices?,
  ) = commissionedRehabilitativeServices?.let {
    CommissionedRehabilitativeServicesDto(
      status = toCrsStatus(it.status),
      submissionDate = it.sentAt?.toLocalDate(),
    )
  }

  private fun toCrsStatus(
    crsStatus: CrsReferralStatus,
  ) = when (crsStatus) {
    CrsReferralStatus.LIVE -> CrsStatus.LIVE
    CrsReferralStatus.COMPLETED -> CrsStatus.COMPLETED
    CrsReferralStatus.WITHDRAWN -> CrsStatus.WITHDRAWN
  }

  @Suppress("CyclomaticComplexMethod")
  private fun toWithdrawalReason(
    withdrawalReason: String?,
  ) = when (withdrawalReason) {
    "DuplicatePlacementRequest" -> WithdrawPlacementRequestReason.DUPLICATE_PLACEMENT_REQUEST
    "AlternativeProvisionIdentified" -> WithdrawPlacementRequestReason.ALTERNATIVE_PROVISION_IDENTIFIED
    "ChangeInCircumstances" -> WithdrawPlacementRequestReason.CHANGE_IN_CIRCUMSTANCES
    "ChangeInReleaseDecision" -> WithdrawPlacementRequestReason.CHANGE_IN_RELEASE_DECISION
    "NoCapacityDueToLostBed" -> WithdrawPlacementRequestReason.NO_CAPACITY_DUE_TO_LOST_BED
    "NoCapacityDueToPlacementPrioritisation" ->
      WithdrawPlacementRequestReason.NO_CAPACITY_DUE_TO_PLACEMENT_PRIORITISATION

    "NoCapacity" -> WithdrawPlacementRequestReason.NO_CAPACITY
    "ErrorInPlacementRequest" -> WithdrawPlacementRequestReason.ERROR_IN_PLACEMENT_REQUEST
    "WithdrawnByPP" -> WithdrawPlacementRequestReason.WITHDRAWN_BY_PP
    "RelatedApplicationWithdrawn" -> WithdrawPlacementRequestReason.RELATED_APPLICATION_WITHDRAWN
    "RelatedPlacementRequestWithdrawn" -> WithdrawPlacementRequestReason.RELATED_PLACEMENT_REQUEST_WITHDRAWN
    "RelatedPlacementApplicationWithdrawn" -> WithdrawPlacementRequestReason.RELATED_PLACEMENT_APPLICATION_WITHDRAWN
    null -> null
    else -> {
      log.error("Unexpected withdrawal reason: $withdrawalReason")
      null
    }
  }

  private fun toRequestForPlacementDecision(
    decision: String?,
  ) = when (decision) {
    "accepted" -> PlacementApplicationDecision.ACCEPTED
    "rejected" -> PlacementApplicationDecision.REJECTED
    "withdraw" -> PlacementApplicationDecision.WITHDRAW
    "withdrawnByPp" -> PlacementApplicationDecision.WITHDRAWN_BY_PP
    null -> null
    else -> {
      log.error("Unexpected placement application decision: $decision")
      null
    }
  }

  private fun toAssessmentDecision(
    decision: String?,
  ) = when (decision) {
    null -> null

    "accepted" -> AssessmentDecision.ACCEPTED

    "rejected" -> AssessmentDecision.REJECTED

    else -> {
      log.error("Unexpected assessment decision: $decision")
      null
    }
  }

  private fun toCas1ApplicationStatus(
    cas1ApplicationStatus: Cas1ApplicationStatusInfra,
  ) = when (cas1ApplicationStatus) {
    Cas1ApplicationStatusInfra.AWAITING_ASSESSMENT -> Cas1ApplicationStatus.AWAITING_ASSESSMENT
    Cas1ApplicationStatusInfra.UNALLOCATED_ASSESSMENT -> Cas1ApplicationStatus.UNALLOCATED_ASSESSMENT
    Cas1ApplicationStatusInfra.ASSESSMENT_IN_PROGRESS -> Cas1ApplicationStatus.ASSESSMENT_IN_PROGRESS
    Cas1ApplicationStatusInfra.AWAITING_PLACEMENT -> Cas1ApplicationStatus.AWAITING_PLACEMENT
    Cas1ApplicationStatusInfra.PLACEMENT_ALLOCATED -> Cas1ApplicationStatus.PLACEMENT_ALLOCATED
    Cas1ApplicationStatusInfra.REQUESTED_FURTHER_INFORMATION -> Cas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION
    Cas1ApplicationStatusInfra.PENDING_PLACEMENT_REQUEST -> Cas1ApplicationStatus.PENDING_PLACEMENT_REQUEST
    Cas1ApplicationStatusInfra.STARTED -> Cas1ApplicationStatus.STARTED
    Cas1ApplicationStatusInfra.REJECTED -> Cas1ApplicationStatus.REJECTED
    Cas1ApplicationStatusInfra.INAPPLICABLE -> Cas1ApplicationStatus.INAPPLICABLE
    Cas1ApplicationStatusInfra.WITHDRAWN -> Cas1ApplicationStatus.WITHDRAWN
    Cas1ApplicationStatusInfra.EXPIRED -> Cas1ApplicationStatus.EXPIRED
  }

  private fun toCas1RequestForPlacementStatus(
    cas1RequestForPlacementStatus: Cas1RequestForPlacementStatusInfra?,
  ) = when (cas1RequestForPlacementStatus) {
    Cas1RequestForPlacementStatusInfra.REQUEST_UNSUBMITTED -> Cas1RequestForPlacementStatus.REQUEST_UNSUBMITTED
    Cas1RequestForPlacementStatusInfra.REQUEST_REJECTED -> Cas1RequestForPlacementStatus.REQUEST_REJECTED
    Cas1RequestForPlacementStatusInfra.REQUEST_SUBMITTED -> Cas1RequestForPlacementStatus.REQUEST_SUBMITTED
    Cas1RequestForPlacementStatusInfra.AWAITING_MATCH -> Cas1RequestForPlacementStatus.AWAITING_MATCH
    Cas1RequestForPlacementStatusInfra.REQUEST_WITHDRAWN -> Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN
    Cas1RequestForPlacementStatusInfra.PLACEMENT_BOOKED -> Cas1RequestForPlacementStatus.PLACEMENT_BOOKED
    null -> null
  }

  private fun toCas1PlacementStatus(
    cas1PlacementStatus: Cas1PlacementStatusInfra?,
  ) = when (cas1PlacementStatus) {
    Cas1PlacementStatusInfra.ARRIVED -> Cas1PlacementStatus.ARRIVED
    Cas1PlacementStatusInfra.UPCOMING -> Cas1PlacementStatus.UPCOMING
    Cas1PlacementStatusInfra.DEPARTED -> Cas1PlacementStatus.DEPARTED
    Cas1PlacementStatusInfra.NOT_ARRIVED -> Cas1PlacementStatus.NOT_ARRIVED
    Cas1PlacementStatusInfra.CANCELLED -> Cas1PlacementStatus.CANCELLED
    null -> null
  }

  private fun toCas3BookingStatus(
    cas3BookingStatus: Cas3BookingStatusInfra?,
  ) = when (cas3BookingStatus) {
    Cas3BookingStatusInfra.PROVISIONAL -> Cas3BookingStatus.PROVISIONAL
    Cas3BookingStatusInfra.CONFIRMED -> Cas3BookingStatus.CONFIRMED
    Cas3BookingStatusInfra.ARRIVED -> Cas3BookingStatus.ARRIVED
    Cas3BookingStatusInfra.NOT_MINUS_ARRIVED -> Cas3BookingStatus.NOT_MINUS_ARRIVED
    Cas3BookingStatusInfra.DEPARTED -> Cas3BookingStatus.DEPARTED
    Cas3BookingStatusInfra.CANCELLED -> Cas3BookingStatus.CANCELLED
    Cas3BookingStatusInfra.CLOSED -> Cas3BookingStatus.CLOSED
    null -> null
  }

  private fun toCas3ApplicationStatus(
    cas3ApplicationStatus: Cas3ApplicationStatusInfra,
  ) = when (cas3ApplicationStatus) {
    Cas3ApplicationStatusInfra.IN_PROGRESS -> Cas3ApplicationStatus.IN_PROGRESS
    Cas3ApplicationStatusInfra.SUBMITTED -> Cas3ApplicationStatus.SUBMITTED
    Cas3ApplicationStatusInfra.REQUESTED_FURTHER_INFORMATION -> Cas3ApplicationStatus.REQUESTED_FURTHER_INFORMATION
    Cas3ApplicationStatusInfra.REJECTED -> Cas3ApplicationStatus.REJECTED
  }

  private fun toCas3AssessmentStatus(
    cas3AssessmentStatus: Cas3AssessmentStatusInfra?,
  ) = when (cas3AssessmentStatus) {
    Cas3AssessmentStatusInfra.UNALLOCATED -> Cas3AssessmentStatus.UNALLOCATED
    Cas3AssessmentStatusInfra.IN_REVIEW -> Cas3AssessmentStatus.IN_REVIEW
    Cas3AssessmentStatusInfra.READY_TO_PLACE -> Cas3AssessmentStatus.READY_TO_PLACE
    Cas3AssessmentStatusInfra.CLOSED -> Cas3AssessmentStatus.CLOSED
    Cas3AssessmentStatusInfra.REJECTED -> Cas3AssessmentStatus.REJECTED
    null -> null
  }
}
