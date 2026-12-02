package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.output

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AssessmentDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2ServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAction
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CrsServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PaServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PlacementApplicationDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PpcServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.WithdrawPlacementRequestReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1ApplicationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1AssessmentSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1PlacementPairDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1PlacementSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1RequestForPlacementSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas1StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas2ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ExternalPreviousBookingCancellationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ExternalPreviousBookingDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCommissionedRehabilitativeServicesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityV2ToOldTransformer.toEligibilityDtoOld
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityV2ToOldTransformer.toServiceStatusOld
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas3ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCrsServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDtrServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildPaServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildPpcServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildServiceResultV2
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.stream.Stream

class EligibilityV2ToOldTransformerTest {

  @ParameterizedTest
  @MethodSource("serviceStatuses")
  fun `should transform to old service status`(
    serviceStatus: ServiceStatusV2,
    serviceStatusOld: ServiceStatus,
  ) {
    val result = toServiceStatusOld(
      serviceStatus = serviceStatus,
    )

    assertThat(result).isEqualTo(serviceStatusOld)
  }

  private companion object {
    @JvmStatic
    @Suppress("LongMethod")
    fun serviceStatuses(): Stream<Arguments> = Stream.of(
      Arguments.of(ServiceStatusV2.CAS1_APPLICATION_REJECTED, ServiceStatus.APPLICATION_REJECTED),
      Arguments.of(ServiceStatusV2.CAS1_ARRIVED, ServiceStatus.ARRIVED),
      Arguments.of(ServiceStatusV2.CAS1_INFO_REQUESTED, ServiceStatus.INFO_REQUESTED),
      Arguments.of(ServiceStatusV2.CAS1_NOT_ARRIVED, ServiceStatus.NOT_ARRIVED),
      Arguments.of(ServiceStatusV2.CAS1_NOT_ELIGIBLE, ServiceStatus.NOT_ELIGIBLE),
      Arguments.of(ServiceStatusV2.CAS1_NOT_STARTED, ServiceStatus.NOT_STARTED),
      Arguments.of(ServiceStatusV2.CAS1_NOT_SUBMITTED, ServiceStatus.NOT_SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_BOOKED, ServiceStatus.PLACEMENT_BOOKED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_CANCELLED, ServiceStatus.PLACEMENT_CANCELLED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_REQUEST_NOT_STARTED, ServiceStatus.PLACEMENT_REQUEST_NOT_STARTED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_REQUEST_REJECTED, ServiceStatus.PLACEMENT_REQUEST_REJECTED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_REQUEST_SUBMITTED, ServiceStatus.PLACEMENT_REQUEST_SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS1_PLACEMENT_REQUEST_WITHDRAWN, ServiceStatus.PLACEMENT_REQUEST_WITHDRAWN),
      Arguments.of(ServiceStatusV2.CAS1_SUBMITTED, ServiceStatus.SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS1_UPCOMING, ServiceStatus.UPCOMING),

      Arguments.of(ServiceStatusV2.CAS2_AWAITING_ARRIVAL, ServiceStatus.AWAITING_ARRIVAL),
      Arguments.of(ServiceStatusV2.CAS2_AWAITING_DECISION, ServiceStatus.AWAITING_DECISION),
      Arguments.of(ServiceStatusV2.CAS2_CANCELLED, ServiceStatus.CANCELLED),
      Arguments.of(ServiceStatusV2.CAS2_MORE_INFORMATION_NEEDED, ServiceStatus.MORE_INFORMATION_NEEDED),
      Arguments.of(ServiceStatusV2.CAS2_NOT_ELIGIBLE, ServiceStatus.NOT_ELIGIBLE),
      Arguments.of(ServiceStatusV2.CAS2_NOT_STARTED, ServiceStatus.NOT_STARTED),
      Arguments.of(ServiceStatusV2.CAS2_NOT_SUBMITTED, ServiceStatus.NOT_SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS2_OFFER_ACCEPTED, ServiceStatus.OFFER_ACCEPTED),
      Arguments.of(ServiceStatusV2.CAS2_OFFER_DECLINED_OR_WITHDRAWN, ServiceStatus.OFFER_DECLINED_OR_WITHDRAWN),
      Arguments.of(ServiceStatusV2.CAS2_ON_WAITING_LIST, ServiceStatus.ON_WAITING_LIST),
      Arguments.of(ServiceStatusV2.CAS2_PLACE_OFFERED, ServiceStatus.PLACE_OFFERED),
      Arguments.of(ServiceStatusV2.CAS2_SUBMITTED, ServiceStatus.SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS2_UPCOMING, ServiceStatus.UPCOMING),
      Arguments.of(ServiceStatusV2.CAS2_WITHDRAWN, ServiceStatus.WITHDRAWN),

      Arguments.of(ServiceStatusV2.CAS3_BEDSPACE_OFFERED, ServiceStatus.BEDSPACE_OFFERED),
      Arguments.of(ServiceStatusV2.CAS3_BOOKING_CANCELLED, ServiceStatus.BOOKING_CANCELLED),
      Arguments.of(ServiceStatusV2.CAS3_BOOKING_CONFIRMED, ServiceStatus.BOOKING_CONFIRMED),
      Arguments.of(ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION, ServiceStatus.CANNOT_START_YET),
      Arguments.of(ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR, ServiceStatus.CANNOT_START_YET),
      Arguments.of(ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS, ServiceStatus.CANNOT_START_YET),
      Arguments.of(ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS, ServiceStatus.CANNOT_START_YET),
      Arguments.of(ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION, ServiceStatus.CANNOT_START_YET),

      Arguments.of(ServiceStatusV2.CAS3_NOT_ARRIVED, ServiceStatus.NOT_ARRIVED),
      Arguments.of(ServiceStatusV2.CAS3_NOT_ELIGIBLE, ServiceStatus.NOT_ELIGIBLE),
      Arguments.of(ServiceStatusV2.CAS3_NOT_STARTED, ServiceStatus.NOT_STARTED),
      Arguments.of(ServiceStatusV2.CAS3_NOT_SUBMITTED, ServiceStatus.NOT_SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS3_REJECTED, ServiceStatus.REJECTED),
      Arguments.of(ServiceStatusV2.CAS3_SUBMITTED, ServiceStatus.SUBMITTED),
      Arguments.of(ServiceStatusV2.CAS3_ARRIVED, ServiceStatus.ARRIVED),
      Arguments.of(ServiceStatusV2.CAS3_UPCOMING, ServiceStatus.UPCOMING),

      Arguments.of(ServiceStatusV2.CRS_NOT_REQUIRED, ServiceStatus.NOT_REQUIRED),
      Arguments.of(ServiceStatusV2.CRS_NOT_STARTED_REFERRAL, ServiceStatus.NOT_STARTED),
      Arguments.of(ServiceStatusV2.CRS_SUBMITTED, ServiceStatus.SUBMITTED),
      Arguments.of(ServiceStatusV2.CRS_UPCOMING_ACCOMMODATION_REFERRAL, ServiceStatus.UPCOMING),
      Arguments.of(ServiceStatusV2.CRS_UPCOMING_REFERRAL, ServiceStatus.UPCOMING),
      Arguments.of(ServiceStatusV2.CRS_NOT_STARTED_ACCOMMODATION_REFERRAL, ServiceStatus.NOT_STARTED),

      Arguments.of(ServiceStatusV2.DTR_ACCEPTED, ServiceStatus.ACCEPTED),
      Arguments.of(ServiceStatusV2.DTR_NOT_ACCEPTED, ServiceStatus.NOT_ACCEPTED),
      Arguments.of(ServiceStatusV2.DTR_NOT_REQUIRED, ServiceStatus.NOT_REQUIRED),
      Arguments.of(ServiceStatusV2.DTR_NOT_STARTED, ServiceStatus.NOT_STARTED),
      Arguments.of(ServiceStatusV2.DTR_SUBMITTED, ServiceStatus.SUBMITTED),
      Arguments.of(ServiceStatusV2.DTR_UPCOMING, ServiceStatus.UPCOMING),

      Arguments.of(ServiceStatusV2.PA_COMPLETED, ServiceStatus.COMPLETED),
      Arguments.of(ServiceStatusV2.PA_NOT_ELIGIBLE, ServiceStatus.NOT_ELIGIBLE),
      Arguments.of(ServiceStatusV2.PA_NOT_STARTED, ServiceStatus.NOT_STARTED),

      Arguments.of(ServiceStatusV2.PPC_NOT_STARTED, ServiceStatus.PPC_NOT_STARTED),
      Arguments.of(ServiceStatusV2.PPC_NOT_REQUIRED, ServiceStatus.NOT_REQUIRED),
      Arguments.of(
        ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED,
        ServiceStatus.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED,
      ),
      Arguments.of(
        ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
        ServiceStatus.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
      ),

      Arguments.of(ServiceStatusV2.CAS1_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.CAS2_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.CAS3_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.CRS_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.DTR_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.PA_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
      Arguments.of(ServiceStatusV2.PPC_UPSTREAM_ERROR, ServiceStatus.UPSTREAM_ERROR),
    )
  }

  @Test
  @Suppress("LongMethod")
  fun `should transform to old eligibility`() {
    val today = LocalDate.now()
    val now = OffsetDateTime.now()

    val cas2ApplicationDto = buildCas2ApplicationDto()
    val cas1ApplicationDto = buildCas1ApplicationDto(
      application = buildCas1ApplicationSummaryDto(
        status = Cas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION,
        createdAt = now.plusDays(1),
        createdBy = Cas1StaffDto(
          name = "Bob",
          username = "bob1234",
          staffCode = "1234",
        ),
        submittedAt = now.plusDays(2),
        expiresAt = today.plusDays(3),
      ),
      uiUrl = "https://cas1.example.com/applications/1234",
      assessment = buildCas1AssessmentSummaryDto(
        decision = AssessmentDecision.ACCEPTED,
        rejectionRationale = "rejection rationale",
      ),
      requestForPlacement = buildCas1RequestForPlacementSummaryDto(
        status = Cas1RequestForPlacementStatus.PLACEMENT_BOOKED,
        decision = PlacementApplicationDecision.ACCEPTED,
        rejectionReason = "rejection reason",
        submittedBy = buildCas1StaffDto(
          name = "Anne",
          username = "anne5678",
          staffCode = "5678",
        ),
        submittedAt = today.plusDays(4),
        withdrawalReason = WithdrawPlacementRequestReason.RELATED_APPLICATION_WITHDRAWN,
        withdrawalDate = today.plusDays(5),
        expectedArrivalDate = today.plusDays(6),
        durationDays = 12,
      ),
      placement = buildCas1PlacementSummaryDto(
        status = Cas1PlacementStatus.DEPARTED,
        actualArrivalDate = today.plusDays(7),
        actualDepartureDate = today.plusDays(8),
        cancellationReason = "cancellation reason",
        premises = Cas1PremisesSummaryDto(
          startDate = today.plusDays(9),
          endDate = today.plusDays(10),
          addressLine1 = "123 Main St",
          addressLine2 = "Apt 1",
          town = "London",
          postcode = "SW1A 1AA",
        ),
      ),
      placementHistory = listOf(
        buildCas1PlacementPairDto(
          requestForPlacement = buildCas1RequestForPlacementSummaryDto(
            status = Cas1RequestForPlacementStatus.REQUEST_REJECTED,
            decision = PlacementApplicationDecision.REJECTED,
            rejectionReason = "rejection reason 2",
            submittedBy = Cas1StaffDto(
              name = "Carl",
              username = "carl9999",
              staffCode = "9999",
            ),
            submittedAt = today.plusDays(11),
            withdrawalReason = WithdrawPlacementRequestReason.WITHDRAWN_BY_PP,
            withdrawalDate = today.plusDays(12),
            expectedArrivalDate = today.plusDays(13),
            durationDays = 14,
          ),
          placement = buildCas1PlacementSummaryDto(
            status = Cas1PlacementStatus.UPCOMING,
            actualArrivalDate = today.plusDays(14),
            actualDepartureDate = today.plusDays(15),
            cancellationReason = "cancellation reason 2",
            premises = buildCas1PremisesSummaryDto(
              startDate = today.plusDays(16),
              endDate = today.plusDays(17),
              addressLine1 = "123 Main St 2",
              addressLine2 = "Apt 2",
              town = "London 2",
              postcode = "SW1A 1AB",
            ),
          ),
          dateApplied = today.plusDays(18),
        ),
      ),
    )
    val cas3ApplicationDto = buildCas3ApplicationDto(
      applicationStatus = Cas3ApplicationStatus.IN_PROGRESS,
      applicationSubmittedDate = LocalDate.parse("2023-01-01"),
      createdBy = buildCas3StaffDto(),
      applicationRejectedReason = "Problem with application",
      assessmentStatus = Cas3AssessmentStatus.READY_TO_PLACE,
      bookingStatus = Cas3BookingStatus.NOT_MINUS_ARRIVED,
      bookingProvisionalOfferSentDate = LocalDate.parse("2023-01-02"),
      previousBookings = listOf(
        buildCas3ExternalPreviousBookingDto(
          bookingStatus = Cas3BookingStatus.DEPARTED,
          cancellation = buildCas3ExternalPreviousBookingCancellationDto(
            cancellationDate = LocalDate.parse("2023-01-03"),
            cancellationReason = "Booking cancelled",
          ),
        ),
      ),
      premises = buildCas3PremisesSummaryDto(
        name = "123 Main St",
        startDate = LocalDate.parse("2023-01-04"),
        endDate = LocalDate.parse("2023-01-05"),
        addressLine1 = "124 Main St",
        addressLine2 = "Apt 1",
        town = "Lincoln",
        postcode = "SW1A 1AX",
      ),
      uiUrl = "aUrl",
    )
    val commissionedRehabilitativeServicesDto = buildCommissionedRehabilitativeServicesDto()
    val dutyToReferDto = buildDutyToReferDto()

    val crn = "FAKECRN1"

    val crs = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.CRS_UPCOMING_ACCOMMODATION_REFERRAL,
      url = "crs/test",
      actionStartDate = LocalDate.parse("2023-01-04"),
    )
    val cas1 = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.CAS1_UPCOMING,
      url = "cas1/test",
      actionStartDate = LocalDate.parse("2023-01-03"),
    )
    val cas2 = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.CAS2_UPCOMING,
      url = "cas2/test",
      actionStartDate = LocalDate.parse("2023-01-02"),
    )
    val cas3 = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.CAS3_NOT_STARTED,
      url = "cas3/test",
    )
    val dtr = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.DTR_UPCOMING,
      url = "dtr/test",
      actionStartDate = LocalDate.parse("2023-01-01"),
    )
    val pa = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.PA_NOT_STARTED,
      url = "pa/test",
    )
    val ppc = buildServiceResultV2(
      serviceStatus = ServiceStatusV2.PPC_NOT_STARTED,
      url = "ppc/test",
    )

    val cas1ServiceResult = buildCas1ServiceResultV2(
      serviceResult = cas1,
      cas1Application = cas1ApplicationDto,
      actionPosition = 1,
    )
    val cas2ServiceResult = buildCas2ServiceResultV2(
      serviceResult = cas2,
      cas2Application = cas2ApplicationDto,
      actionPosition = 2,
    )
    val cas3ServiceResult = buildCas3ServiceResultV2(
      serviceResult = cas3,
      cas3Application = cas3ApplicationDto,
      actionPosition = 4,
    )
    val dtrServiceResult = buildDtrServiceResultV2(
      serviceResult = dtr,
      caseId = dutyToReferDto.caseId,
      submission = dutyToReferDto.submission,
      actionPosition = 0,
    )
    val crsServiceResult = buildCrsServiceResultV2(
      serviceResult = crs,
      commissionedRehabilitativeServices = commissionedRehabilitativeServicesDto,
      actionPosition = 3,
    )
    val paServiceResult = buildPaServiceResultV2(
      serviceResult = pa,
      actionPosition = 5,
    )
    val ppcServiceResult = buildPpcServiceResultV2(
      serviceResult = ppc,
      actionPosition = 6,
    )
    val caseActions = listOf(
      CaseAction(
        type = CaseActionType.SUBMIT_DTR_REFERRAL,
        startDate = LocalDate.parse("2023-01-01"),
        service = ServiceType.DTR,
      ),
      CaseAction(
        type = CaseActionType.START_APPROVED_PREMISE_APPLICATION,
        startDate = LocalDate.parse("2023-01-03"),
        service = ServiceType.CAS1,
      ),
      CaseAction(
        type = CaseActionType.START_CAS2_REFERRAL,
        startDate = LocalDate.parse("2023-01-02"),
        service = ServiceType.CAS2,
      ),
      CaseAction(
        type = CaseActionType.SUBMIT_CRS_ACCOMMODATION_REFERRAL,
        startDate = LocalDate.parse("2023-01-04"),
        service = ServiceType.CRS,
      ),
      CaseAction(type = CaseActionType.START_CAS3_REFERRAL, startDate = null, service = ServiceType.CAS3),
      CaseAction(type = CaseActionType.ADD_AND_CONFIRM_PROPOSED_ADDRESS, startDate = null, service = ServiceType.PA),
      CaseAction(type = CaseActionType.START_PPC, startDate = null, service = ServiceType.PPC),
    )
    val eligibilityDtoOld = EligibilityDto(
      crn = crn,
      cas1 = Cas1ServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.UPCOMING,
          action = CaseAction(
            type = cas1ServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = cas1ServiceResult.serviceResult.actionStartDate,
            service = cas1ServiceResult.serviceResult.serviceStatus.service,
          ),
          link = cas1.serviceStatus.link?.text,
          url = cas1.url,
          linkType = cas1.serviceStatus.link?.type,
          failureReasons = cas1.failureReasons,
          blockingStatusReason = cas1.serviceStatus.blockingStatusReason,
        ),
        cas1Application = cas1ApplicationDto,
      ),
      cas2 = Cas2ServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.UPCOMING,
          action = CaseAction(
            type = cas2ServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = cas2ServiceResult.serviceResult.actionStartDate,
            service = cas2ServiceResult.serviceResult.serviceStatus.service,
          ),
          link = cas2.serviceStatus.link?.text,
          url = cas2.url,
          linkType = cas2.serviceStatus.link?.type,
          failureReasons = cas2.failureReasons,
          blockingStatusReason = cas2.serviceStatus.blockingStatusReason,
        ),
        cas2Application = cas2ApplicationDto,
      ),
      cas3 = Cas3ServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.NOT_STARTED,
          action = CaseAction(
            type = cas3ServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = cas3ServiceResult.serviceResult.actionStartDate,
            service = cas3ServiceResult.serviceResult.serviceStatus.service,
          ),
          link = cas3.serviceStatus.link?.text,
          url = cas3.url,
          linkType = cas3.serviceStatus.link?.type,
          failureReasons = cas3.failureReasons,
          blockingStatusReason = cas3.serviceStatus.blockingStatusReason,
        ),
        cas3Application = cas3ApplicationDto,
      ),
      dtr = DtrServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.UPCOMING,
          action = CaseAction(
            type = dtrServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = dtrServiceResult.serviceResult.actionStartDate,
            service = dtrServiceResult.serviceResult.serviceStatus.service,
          ),
          link = dtr.serviceStatus.link?.text,
          url = dtr.url,
          linkType = dtr.serviceStatus.link?.type,
          failureReasons = dtr.failureReasons,
          blockingStatusReason = dtr.serviceStatus.blockingStatusReason,
        ),
        caseId = dutyToReferDto.caseId,
        submission = dutyToReferDto.submission,
      ),
      crs = CrsServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.UPCOMING,
          action = CaseAction(
            type = crsServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = crsServiceResult.serviceResult.actionStartDate,
            service = crsServiceResult.serviceResult.serviceStatus.service,
          ),
          link = crs.serviceStatus.link?.text,
          url = crs.url,
          linkType = crs.serviceStatus.link?.type,
          failureReasons = crs.failureReasons,
          blockingStatusReason = crs.serviceStatus.blockingStatusReason,
        ),
        commissionedRehabilitativeServices = commissionedRehabilitativeServicesDto,
      ),
      pa = PaServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.NOT_STARTED,
          action = CaseAction(
            type = paServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = paServiceResult.serviceResult.actionStartDate,
            service = paServiceResult.serviceResult.serviceStatus.service,
          ),
          link = pa.serviceStatus.link?.text,
          url = pa.url,
          linkType = pa.serviceStatus.link?.type,
          failureReasons = pa.failureReasons,
          blockingStatusReason = pa.serviceStatus.blockingStatusReason,
        ),
      ),
      caseActions = caseActions,
      ppc = PpcServiceResult(
        serviceResult = ServiceResult(
          serviceStatus = ServiceStatus.PPC_NOT_STARTED,
          action = CaseAction(
            type = ppcServiceResult.serviceResult.serviceStatus.proposedAction!!,
            startDate = ppcServiceResult.serviceResult.actionStartDate,
            service = ppcServiceResult.serviceResult.serviceStatus.service,
          ),
          link = ppc.serviceStatus.link?.text,
          url = ppc.url,
          linkType = ppc.serviceStatus.link?.type,
          failureReasons = ppc.failureReasons,
          blockingStatusReason = ppc.serviceStatus.blockingStatusReason,
        ),
      ),
    )

    val eligibilityDto = buildEligibilityV2Dto(
      crn = crn,
      cas1 = cas1ServiceResult,
      cas2 = cas2ServiceResult,
      cas3 = cas3ServiceResult,
      dtr = dtrServiceResult,
      crs = crsServiceResult,
      pa = paServiceResult,
      ppc = ppcServiceResult,
    )

    val result = toEligibilityDtoOld(
      eligibilityDto,
    )

    assertThat(result).isEqualTo(eligibilityDtoOld)
  }
}
