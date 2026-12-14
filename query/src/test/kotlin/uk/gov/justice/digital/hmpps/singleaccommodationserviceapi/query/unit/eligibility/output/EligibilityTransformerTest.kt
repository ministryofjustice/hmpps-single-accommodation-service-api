package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.output

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AssessmentDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas1StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2AssessmentStatusDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2CohortDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PlacementApplicationDecision
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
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
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas2MarkedAsArrivedDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas2StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas2SubmittedApplicationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ApplicationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ExternalPreviousBookingCancellationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3ExternalPreviousBookingDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3PremisesSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCas3StaffDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildCommissionedRehabilitativeServicesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementWithdrawal
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1Staff
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1AssessmentSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalPremisesV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2MarkedAsArrived
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2SubmittedApplicationSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3ExternalPreviousBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3ExternalPreviousBookingCancellation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3LatestBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3PremisesSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Staff
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCommissionedRehabilitativeServices
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PaEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.getServiceResultActionOrder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.toEligibilityDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.toFailedEligibilityDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.toServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas3ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCrsServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDtrServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildPaServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildPpcServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildServiceResultV2
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus as InfraCas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus as InfraCas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus as InfraCas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus as InfraCas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3AssessmentStatus as InfraCas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus as InfraCas3BookingStatus

@Suppress("LargeClass")
class EligibilityTransformerTest {

  @Nested
  inner class GetServiceResultActionOrder {
    @Test
    fun `should place in standard (DTR, CRS, PPC, CAS1, CAS2, CAS3, PA) order when status is not upcoming`() {
      val dtr = buildEligibilityTreeResult(
        serviceStatus = DtrEligibilityTreeStatus.NOT_STARTED,
      )
      val crs = buildEligibilityTreeResult(
        serviceStatus = CrsEligibilityTreeStatus.NOT_STARTED_REFERRAL,
      )
      val cas1 = buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED,
      )
      val cas2 = buildEligibilityTreeResult(
        serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED,
      )
      val cas3 = buildEligibilityTreeResult(
        serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED,
      )
      val pa = buildEligibilityTreeResult(
        serviceStatus = PaEligibilityTreeStatus.NOT_STARTED,
      )
      val ppc = buildEligibilityTreeResult(
        serviceStatus = PpcEligibilityTreeStatus.NOT_STARTED,
      )

      val expectedServiceResultOrder = listOf(
        dtr,
        crs,
        ppc,
        cas1,
        cas2,
        cas3,
        pa,
      )

      val result = getServiceResultActionOrder(
        cas1 = cas1,
        cas2 = cas2,
        cas3 = cas3,
        dtr = dtr,
        crs = crs,
        pa = pa,
        ppc = ppc,
      )

      assertThat(result).isEqualTo(expectedServiceResultOrder)
    }

    @ParameterizedTest
    @EnumSource(
      value = PpcEligibilityTreeStatus::class,
      names = [
        "COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES",
        "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
      ],
    )
    fun `should miss out services with no action required`(ppcStatus: PpcEligibilityTreeStatus) {
      val dtr = buildEligibilityTreeResult(
        serviceStatus = DtrEligibilityTreeStatus.ACCEPTED,
      )
      val crs = buildEligibilityTreeResult(
        serviceStatus = CrsEligibilityTreeStatus.SUBMITTED,
      )
      val cas1 = buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.SUBMITTED,
      )
      val cas2 = buildEligibilityTreeResult(
        serviceStatus = Cas2EligibilityTreeStatus.SUBMITTED,
      )
      val cas3 = buildEligibilityTreeResult(
        serviceStatus = Cas3EligibilityTreeStatus.SUBMITTED,
      )
      val pa = buildEligibilityTreeResult(
        serviceStatus = PaEligibilityTreeStatus.COMPLETED,
      )
      val ppc = buildEligibilityTreeResult(
        serviceStatus = ppcStatus,
      )

      val expectedServiceResultOrder = emptyList<EligibilityTreeResult<EligibilityTreeResultStatus>>()

      val result = getServiceResultActionOrder(
        cas1 = cas1,
        cas2 = cas2,
        cas3 = cas3,
        dtr = dtr,
        crs = crs,
        pa = pa,
        ppc = ppc,
      )

      assertThat(result).isEqualTo(expectedServiceResultOrder)
    }

    @Test
    fun `should place upcoming statuses in ascending order by start date then continue standard order`() {
      val dtr = buildEligibilityTreeResult(
        serviceStatus = DtrEligibilityTreeStatus.UPCOMING,
        actionStartDate = LocalDate.of(2023, 1, 4),
      )
      val crs = buildEligibilityTreeResult(
        serviceStatus = CrsEligibilityTreeStatus.UPCOMING_REFERRAL,
        actionStartDate = LocalDate.of(2023, 1, 3),
      )
      val cas1 = buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.UPCOMING,
        actionStartDate = LocalDate.of(2023, 1, 2),
      )
      val cas2 = buildEligibilityTreeResult(
        serviceStatus = Cas2EligibilityTreeStatus.UPCOMING,
        actionStartDate = LocalDate.of(2023, 1, 1),
      )
      val cas3 = buildEligibilityTreeResult(
        serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED,
      )
      val pa = buildEligibilityTreeResult(
        serviceStatus = PaEligibilityTreeStatus.NOT_STARTED,
      )
      val ppc = buildEligibilityTreeResult(
        serviceStatus = PpcEligibilityTreeStatus.NOT_STARTED,
      )

      val expectedServiceResultOrder = listOf(
        cas2,
        cas1,
        crs,
        dtr,
        ppc,
        cas3,
        pa,
      )

      val result = getServiceResultActionOrder(
        cas1 = cas1,
        cas2 = cas2,
        cas3 = cas3,
        dtr = dtr,
        crs = crs,
        pa = pa,
        ppc = ppc,
      )

      assertThat(result).isEqualTo(expectedServiceResultOrder)
    }
  }

  @Test
  fun `transforms CAS2 arrival details including the resolved staff name`() {
    val dateTime = Instant.parse("2026-11-10T12:00:00Z")
    val arrivedByUsername = "ARRIVED_BY"
    val arrivedByName = "Arrived By"
    val cas2Application = buildCas2Application(
      submittedApplication = buildCas2SubmittedApplicationSummary(
        latestAssessmentStatus = Cas2AssessmentStatus.AWAITING_ARRIVAL,
        markedArrived = buildCas2MarkedAsArrived(
          dateTime = dateTime,
          arrivedByUsername = arrivedByUsername,
        ),
      ),
    )
    val data = buildDomainData(
      cas2Application = buildCas2ApplicationDomainData(cas2Application, staffNameMarkedAsArrived = arrivedByName),
    )

    val result = toEligibilityDto(
      crn = "CRN123",
      cas1 = buildEligibilityTreeResult(),
      cas2 = buildEligibilityTreeResult(),
      cas3 = buildEligibilityTreeResult(),
      dtr = buildEligibilityTreeResult(),
      crs = buildEligibilityTreeResult(),
      pa = buildEligibilityTreeResult(),
      ppc = buildEligibilityTreeResult(PpcEligibilityTreeStatus.NOT_REQUIRED),
      data = data,
    )

    assertThat(result.cas2.cas2Application?.submittedApplication?.markedAsArrived)
      .isEqualTo(
        buildCas2MarkedAsArrivedDto(
          dateTime = dateTime,
          arrivedByUsername = arrivedByUsername,
          arrivedByName = arrivedByName,
        ),
      )
  }

  @Test
  @Suppress("LongMethod")
  fun `should transform to eligibility`() {
    val today = LocalDate.now()
    val now = OffsetDateTime.now()
    val id = UUID.randomUUID()
    val cas2Application = buildCas2Application(
      submittedApplication = buildCas2SubmittedApplicationSummary(
        latestAssessmentStatus = Cas2AssessmentStatus.CANCELLED,
        cancelledReason = "cancelled reason",
      ),
      cohort = "hcrd",
    )
    val cas1Application = buildCas1ApplicationV2(
      status = InfraCas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION,
      id = id,
      createdAt = now.plusDays(1),
      createdBy = Cas1Staff(
        name = "Bob",
        username = "bob1234",
        staffCode = "1234",
      ),
      expiresAt = today.plusDays(3),
      uiUrl = "https://cas1.example.com/applications/1234",
      submittedApplication = buildCas1SubmittedApplication(
        submittedAt = now.plusDays(2),
        assessment = buildCas1AssessmentSummary(
          decision = "accepted",
          rejectionRationale = "rejection rationale",
        ),
      ),
    )

    val upcoming = buildCas1ExternalRequestForPlacementOutcomeDto(
      requestForPlacement = buildCas1RequestForPlacementSummaryV2(
        status = InfraCas1RequestForPlacementStatus.PLACEMENT_BOOKED,
        statusLastUpdated = today.plusDays(18).atStartOfDay(),
        decision = "accepted",
        rejectionReason = "rejection reason",
        submittedBy = Cas1Staff(
          name = "Anne",
          username = "anne5678",
          staffCode = "5678",
        ),
        submittedAt = today.plusDays(4),
        withdrawal = Cas1RequestForPlacementWithdrawal(
          withdrawalReason = "RelatedApplicationWithdrawn",
          withdrawalDate = today.plusDays(5),
        ),
        expectedArrivalDate = today.plusDays(6),
        durationDays = 12,
      ),
      placement = buildCas1PlacementV2(
        status = InfraCas1PlacementStatus.DEPARTED,
        statusLastUpdated = today.plusDays(19).atStartOfDay(),
        canonicalArrivalDate = today.plusDays(9),
        canonicalDepartureDate = today.plusDays(10),
        actualArrivalDate = today.plusDays(7),
        actualDepartureDate = today.plusDays(8),
        expectedDepartureDate = today.plusDays(9),
        cancellationReason = "cancellation reason",
        premises = buildCas1ExternalPremisesV2Dto(
          addressLine1 = "123 Main St",
          addressLine2 = "Apt 1",
          town = "London",
          postcode = "SW1A 1AA",
        ),
      ),
    )
    val requestForPlacementHistory = listOf(
      buildCas1ExternalRequestForPlacementOutcomeDto(
        requestForPlacement = buildCas1RequestForPlacementSummaryV2(
          status = InfraCas1RequestForPlacementStatus.REQUEST_REJECTED,
          statusLastUpdated = today.plusDays(18).atStartOfDay(),
          decision = "rejected",
          rejectionReason = "rejection reason 2",
          submittedBy = Cas1Staff(
            name = "Carl",
            username = "carl9999",
            staffCode = "9999",
          ),
          submittedAt = today.plusDays(11),
          withdrawal = Cas1RequestForPlacementWithdrawal(
            withdrawalReason = "WithdrawnByPP",
            withdrawalDate = today.plusDays(12),
          ),
          expectedArrivalDate = today.plusDays(13),
          durationDays = 14,
        ),
        statusLastUpdated = today.plusDays(18).atStartOfDay(),
        placement = buildCas1PlacementV2(
          status = InfraCas1PlacementStatus.UPCOMING,
          statusLastUpdated = today.plusDays(17).atStartOfDay(),
          canonicalArrivalDate = today.plusDays(16),
          canonicalDepartureDate = today.plusDays(17),
          actualArrivalDate = today.plusDays(14),
          actualDepartureDate = today.plusDays(15),
          cancellationReason = "cancellation reason 2",
          expectedDepartureDate = today.plusDays(17),
          premises = buildCas1ExternalPremisesV2Dto(
            addressLine1 = "123 Main St 2",
            addressLine2 = "Apt 2",
            town = "London 2",
            postcode = "SW1A 1AB",
          ),
        ),
      ),
    )

    val cas3Application = buildCas3Application(
      applicationStatus = InfraCas3ApplicationStatus.SUBMITTED,
      id = UUID.randomUUID(),
      createdBy = buildCas3Staff(name = "Application Creator"),
      submittedApplication = buildCas3SubmittedApplication(
        submittedDate = LocalDate.parse("2023-01-01"),
        submittedBy = buildCas3Staff(name = "Submitted By"),
        assessmentStatus = InfraCas3AssessmentStatus.REJECTED,
        assessmentRejectionReason = "Problem with application",
        latestBooking = buildCas3LatestBooking(
          status = InfraCas3BookingStatus.CANCELLED,
          provisionalOfferSentDate = LocalDate.parse("2023-01-02"),
          premises = buildCas3PremisesSummary(
            name = "123 Main St",
            startDate = LocalDate.parse("2023-01-04"),
            endDate = LocalDate.parse("2023-01-05"),
            addressLine1 = "124 Main St",
            addressLine2 = "Apt 1",
            town = "Lincoln",
            postcode = "SW1A 1AX",
          ),
          cancellation = buildCas3ExternalPreviousBookingCancellation(
            cancellationDate = LocalDate.parse("2023-01-04"),
            cancellationReason = "Booking cancelled again",
          ),
        ),
        previousBookings = listOf(
          buildCas3ExternalPreviousBooking(
            bookingStatus = InfraCas3BookingStatus.DEPARTED,
            cancellation = buildCas3ExternalPreviousBookingCancellation(
              cancellationDate = LocalDate.parse("2023-01-03"),
              cancellationReason = "Booking cancelled",
            ),
          ),
        ),
      ),
      uiUrl = "aUrl",
    )
    val cas2ApplicationDto = buildCas2ApplicationDto(
      id = cas2Application.id,
      uiUrl = cas2Application.uiUrl,
      createdAt = cas2Application.createdAt,
      createdBy = buildCas2StaffDto(),
      submittedApplication = buildCas2SubmittedApplicationSummaryDto(
        latestAssessmentStatus = Cas2AssessmentStatusDto.CANCELLED,
        cancelledReason = "cancelled reason",
        submittedAt = cas2Application.submittedApplication!!.submittedAt,
      ),
      cohort = Cas2CohortDto.HOMELESS_AT_CONDITIONAL_RELEASE_DATE,
    )
    val cas1ApplicationDto = buildCas1ApplicationDto(
      application = buildCas1ApplicationSummaryDto(
        status = Cas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION,
        id = id,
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
        expectedDepartureDate = today.plusDays(9),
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
            expectedDepartureDate = today.plusDays(17),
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
      applicationStatus = Cas3ApplicationStatus.SUBMITTED,
      id = cas3Application.id,
      createdAt = cas3Application.createdAt,
      applicationSubmittedDate = LocalDate.parse("2023-01-01"),
      createdBy = buildCas3StaffDto(name = "Application Creator"),
      applicationRejectedReason = "Problem with application",
      assessmentStatus = Cas3AssessmentStatus.REJECTED,
      bookingStatus = Cas3BookingStatus.CANCELLED,
      bookingProvisionalOfferSentDate = LocalDate.parse("2023-01-02"),
      cancellation = buildCas3ExternalPreviousBookingCancellationDto(
        cancellationDate = LocalDate.parse("2023-01-04"),
        cancellationReason = "Booking cancelled again",
      ),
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
    val commissionedRehabilitativeServices = buildCommissionedRehabilitativeServices()
    val commissionedRehabilitativeServicesDto = buildCommissionedRehabilitativeServicesDto()
    val dutyToReferDto = buildDutyToReferDto()
    val domainData = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        currentOutcomeApplication = cas1Application,
        currentOutcome = upcoming,
        historyExcludingCurrentOutcome = requestForPlacementHistory,
      ),
      cas2Application = buildCas2ApplicationDomainData(cas2Application),
      cas3Application = cas3Application,
      dutyToRefer = dutyToReferDto,
      commissionedRehabilitativeServices = commissionedRehabilitativeServices,
    )
    val crn = "FAKECRN1"
    val crs = buildEligibilityTreeResult(
      serviceStatus = CrsEligibilityTreeStatus.SUBMITTED,
    )
    val cas1 = buildEligibilityTreeResult(
      serviceStatus = Cas1EligibilityTreeStatus.INFO_REQUESTED,
    )
    val cas2 = buildEligibilityTreeResult(
      serviceStatus = Cas2EligibilityTreeStatus.MORE_INFORMATION_NEEDED,
    )
    val cas3 = buildEligibilityTreeResult(
      serviceStatus = Cas3EligibilityTreeStatus.NOT_SUBMITTED,
    )
    val dtr = buildEligibilityTreeResult(
      serviceStatus = DtrEligibilityTreeStatus.SUBMITTED,
    )
    val pa = buildEligibilityTreeResult(
      serviceStatus = PaEligibilityTreeStatus.COMPLETED,
    )
    val ppc = buildEligibilityTreeResult(
      serviceStatus = PpcEligibilityTreeStatus.NOT_STARTED,
    )

    val cas1ServiceResult = buildCas1ServiceResultV2(
      serviceResult = toServiceResultV2(cas1),
      cas1Application = cas1ApplicationDto,
      actionPosition = 2,
    )
    val cas2ServiceResult = buildCas2ServiceResultV2(
      serviceResult = toServiceResultV2(cas2),
      cas2Application = cas2ApplicationDto,
      actionPosition = 3,
    )
    val cas3ServiceResult = buildCas3ServiceResultV2(
      serviceResult = toServiceResultV2(cas3),
      cas3Application = cas3ApplicationDto,
      actionPosition = 4,
    )
    val dtrServiceResult = buildDtrServiceResultV2(
      serviceResult = toServiceResultV2(dtr),
      caseId = dutyToReferDto.caseId,
      submission = dutyToReferDto.submission,
      actionPosition = 0,
    )
    val crsServiceResult = buildCrsServiceResultV2(
      serviceResult = toServiceResultV2(crs),
      commissionedRehabilitativeServices = commissionedRehabilitativeServicesDto,
      actionPosition = -1,
    )
    val paServiceResult = buildPaServiceResultV2(
      serviceResult = toServiceResultV2(pa),
      actionPosition = -1,
    )
    val ppcServiceResult = buildPpcServiceResultV2(
      serviceResult = toServiceResultV2(ppc),
      actionPosition = 1,
    )

    val expectedEligibility = buildEligibilityV2Dto(
      crn = crn,
      cas1 = cas1ServiceResult,
      cas2 = cas2ServiceResult,
      cas3 = cas3ServiceResult,
      dtr = dtrServiceResult,
      crs = crsServiceResult,
      pa = paServiceResult,
      ppc = ppcServiceResult,
    )

    val actualEligibility = toEligibilityDto(
      crn = crn,
      cas1 = cas1,
      cas2 = cas2,
      cas3 = cas3,
      dtr = dtr,
      crs = crs,
      pa = pa,
      ppc = ppc,
      data = domainData,
    )

    assertThat(actualEligibility).isEqualTo(expectedEligibility)
  }

  @Test
  fun `cas3 draft application surfaces submitted by without submission details`() {
    val application = buildCas3Application(
      id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
      createdAt = OffsetDateTime.parse("2026-11-18T10:00:00Z"),
      applicationStatus = InfraCas3ApplicationStatus.IN_PROGRESS,
      createdBy = buildCas3Staff(
        name = "Draft Creator",
        username = "draft.creator",
        staffCode = "DRAFT01",
      ),
      submittedApplication = null,
    )

    val actual = toEligibilityDto(
      crn = "FAKECRN1",
      cas1 = buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED),
      cas2 = buildEligibilityTreeResult(serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED),
      cas3 = buildEligibilityTreeResult(serviceStatus = Cas3EligibilityTreeStatus.NOT_SUBMITTED),
      dtr = buildEligibilityTreeResult(serviceStatus = DtrEligibilityTreeStatus.NOT_STARTED),
      crs = buildEligibilityTreeResult(serviceStatus = CrsEligibilityTreeStatus.NOT_STARTED_REFERRAL),
      pa = buildEligibilityTreeResult(serviceStatus = PaEligibilityTreeStatus.NOT_STARTED),
      data = buildDomainData(cas3Application = application),
    ).cas3.cas3Application

    assertThat(actual).isEqualTo(
      buildCas3ApplicationDto(
        id = application.id,
        createdAt = application.createdAt,
        applicationStatus = Cas3ApplicationStatus.IN_PROGRESS,
        createdBy = buildCas3StaffDto(
          name = "Draft Creator",
          username = "draft.creator",
          staffCode = "DRAFT01",
        ),
        uiUrl = application.uiUrl,
      ),
    )
  }

  private fun cas1ApplicationFor(
    data: DomainData,
    serviceStatus: EligibilityTreeResultStatus = Cas1EligibilityTreeStatus.INFO_REQUESTED,
  ) = toEligibilityDto(
    crn = "FAKECRN1",
    cas1 = buildEligibilityTreeResult(
      serviceStatus = serviceStatus,
      actionStartDate = LocalDate.now().takeIf { serviceStatus.isUpcoming },
    ),
    cas2 = buildEligibilityTreeResult(serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED),
    cas3 = buildEligibilityTreeResult(serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED),
    dtr = buildEligibilityTreeResult(serviceStatus = DtrEligibilityTreeStatus.NOT_STARTED),
    crs = buildEligibilityTreeResult(serviceStatus = CrsEligibilityTreeStatus.NOT_STARTED_REFERRAL),
    pa = buildEligibilityTreeResult(serviceStatus = PaEligibilityTreeStatus.NOT_STARTED),
    ppc = buildEligibilityTreeResult(serviceStatus = PpcEligibilityTreeStatus.NOT_REQUIRED),
    data = data,
  ).cas1.cas1Application

  @Test
  fun `cas1 application comes from the current outcome application when there is one`() {
    val currentOutcomeApplication = buildCas1ApplicationV2()
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = buildCas1ApplicationV2(),
        currentOutcomeApplication = currentOutcomeApplication,
        currentOutcome = null,
      ),
    )

    assertThat(cas1ApplicationFor(data)!!.id).isEqualTo(currentOutcomeApplication.id)
  }

  @Test
  fun `cas1 application falls back to the active application when there is no current outcome application`() {
    val activeApplication = buildCas1ApplicationV2()
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = activeApplication,
        currentOutcomeApplication = null,
        currentOutcome = null,
      ),
    )

    assertThat(cas1ApplicationFor(data)!!.id).isEqualTo(activeApplication.id)
  }

  @Test
  fun `cas1 application is null when there is no active or current outcome application`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = null,
        currentOutcomeApplication = null,
        currentOutcome = null,
      ),
    )

    assertThat(cas1ApplicationFor(data)).isNull()
  }

  @ParameterizedTest
  @EnumSource(
    value = Cas1EligibilityTreeStatus::class,
    names = ["ARRIVED", "PLACEMENT_REQUEST_SUBMITTED", "PLACEMENT_BOOKED"],
  )
  fun `cas1 application comes from an expired current outcome for allowed service statuses`(
    serviceStatus: Cas1EligibilityTreeStatus,
  ) {
    val currentOutcomeApplication = buildCas1ApplicationV2(status = InfraCas1ApplicationStatus.EXPIRED)
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = buildCas1ApplicationV2(),
        currentOutcomeApplication = currentOutcomeApplication,
        currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(applicationId = currentOutcomeApplication.id),
      ),
    )

    assertThat(cas1ApplicationFor(data, serviceStatus)!!.id).isEqualTo(currentOutcomeApplication.id)
  }

  @ParameterizedTest
  @EnumSource(
    value = Cas1EligibilityTreeStatus::class,
    names = ["ARRIVED", "PLACEMENT_REQUEST_SUBMITTED", "PLACEMENT_BOOKED"],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `cas1 application falls back to the active application for other service statuses`(
    serviceStatus: Cas1EligibilityTreeStatus,
  ) {
    val activeApplication = buildCas1ApplicationV2()
    val currentOutcomeApplication = buildCas1ApplicationV2(status = InfraCas1ApplicationStatus.EXPIRED)
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = activeApplication,
        currentOutcomeApplication = currentOutcomeApplication,
        currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(applicationId = currentOutcomeApplication.id),
      ),
    )

    assertThat(cas1ApplicationFor(data, serviceStatus)!!.id).isEqualTo(activeApplication.id)
  }

  @Test
  fun `cas1 application is null when the current outcome is expired and there is no active application`() {
    val currentOutcomeApplication = buildCas1ApplicationV2(status = InfraCas1ApplicationStatus.EXPIRED)
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = null,
        currentOutcomeApplication = currentOutcomeApplication,
        currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(applicationId = currentOutcomeApplication.id),
      ),
    )

    assertThat(cas1ApplicationFor(data, Cas1EligibilityTreeStatus.NOT_STARTED)).isNull()
    assertThat(cas1ApplicationFor(data, Cas1EligibilityTreeStatus.ARRIVED)!!.id)
      .isEqualTo(currentOutcomeApplication.id)
  }

  @Test
  fun `cas1 request for placement and placement come from the current outcome`() {
    val placementStatuses =
      listOf<Cas1PlacementStatus?>(null, Cas1PlacementStatus.ARRIVED, Cas1PlacementStatus.CANCELLED)
    placementStatuses.forEach { placementStatus ->
      val data = buildDomainData(
        cas1Application = buildCas1ApplicationDomainData(
          currentOutcomeApplication = buildCas1ApplicationV2(),
          currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(
            requestForPlacement = buildCas1RequestForPlacementSummaryV2(
              status = InfraCas1RequestForPlacementStatus.REQUEST_WITHDRAWN,
            ),
            placement =
            placementStatus?.let { buildCas1PlacementV2(status = InfraCas1PlacementStatus.valueOf(it.name)) },
          ),
        ),
      )

      val cas1Application = toEligibilityDto(
        crn = "FAKECRN1",
        cas1 = buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.INFO_REQUESTED),
        cas2 = buildEligibilityTreeResult(serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED),
        cas3 = buildEligibilityTreeResult(serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED),
        dtr = buildEligibilityTreeResult(serviceStatus = DtrEligibilityTreeStatus.NOT_STARTED),
        crs = buildEligibilityTreeResult(serviceStatus = CrsEligibilityTreeStatus.NOT_STARTED_REFERRAL),
        pa = buildEligibilityTreeResult(serviceStatus = PaEligibilityTreeStatus.NOT_STARTED),
        ppc = buildEligibilityTreeResult(serviceStatus = PpcEligibilityTreeStatus.NOT_REQUIRED),
        data = data,
      ).cas1.cas1Application!!

      assertThat(cas1Application.requestForPlacementStatus).isEqualTo(Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN)
      assertThat(cas1Application.requestForPlacement!!.status).isEqualTo(
        Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN,
      )
      assertThat(cas1Application.placementStatus).isEqualTo(placementStatus)
      assertThat(cas1Application.placement?.status).isEqualTo(placementStatus)
    }
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = DtrEligibilityTreeStatus::class,
    names = ["SUBMITTED", "ACCEPTED", "NOT_ACCEPTED"],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `does not surface DTR submission unless SUBMITTED, ACCEPTED or NOT ACCEPTED`(
    serviceStatus: DtrEligibilityTreeStatus,
  ) {
    val dutyToReferDto = buildDutyToReferDto(status = DtrStatus.WITHDRAWN)
    val data = buildDomainData(dutyToRefer = dutyToReferDto)

    val dtr = if (serviceStatus.isUpcoming) {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
        actionStartDate = LocalDate.parse("2023-01-01"),
      )
    } else {
      buildEligibilityTreeResult(
        serviceStatus = serviceStatus,
      )
    }

    val actualEligibility = toEligibilityDto(
      crn = "FAKECRN1",
      cas1 = buildEligibilityTreeResult(),
      cas2 = buildEligibilityTreeResult(),
      cas3 = buildEligibilityTreeResult(),
      dtr = dtr,
      crs = buildEligibilityTreeResult(),
      pa = buildEligibilityTreeResult(),
      ppc = buildEligibilityTreeResult(PpcEligibilityTreeStatus.NOT_REQUIRED),
      data = data,
    )

    assertThat(actualEligibility.dtr.submission).isNull()
    assertThat(actualEligibility.dtr.caseId).isEqualTo(dutyToReferDto.caseId)
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = DtrEligibilityTreeStatus::class,
    names = ["SUBMITTED", "ACCEPTED", "NOT_ACCEPTED"],
  )
  fun `surfaces the DTR submission when result is SUBMITTED, ACCEPTED or NOT ACCEPTED`(
    serviceStatus: DtrEligibilityTreeStatus,
  ) {
    val dutyToReferDto = buildDutyToReferDto()
    val data = buildDomainData(dutyToRefer = dutyToReferDto)
    val dtr = buildEligibilityTreeResult(serviceStatus = serviceStatus)

    val actualEligibility = toEligibilityDto(
      crn = "FAKECRN1",
      cas1 = buildEligibilityTreeResult(),
      cas2 = buildEligibilityTreeResult(),
      cas3 = buildEligibilityTreeResult(),
      dtr = dtr,
      crs = buildEligibilityTreeResult(),
      pa = buildEligibilityTreeResult(),
      ppc = buildEligibilityTreeResult(PpcEligibilityTreeStatus.NOT_REQUIRED),
      data = data,
    )

    assertThat(actualEligibility.dtr.submission).isEqualTo(dutyToReferDto.submission)
    assertThat(actualEligibility.dtr.caseId).isEqualTo(dutyToReferDto.caseId)
  }

  @Test
  fun `does not surface the CRS referral data unless the CRS result is SUBMITTED`() {
    val commissionedRehabilitativeServices = buildCommissionedRehabilitativeServices()
    val data = buildDomainData(commissionedRehabilitativeServices = commissionedRehabilitativeServices)
    val crs = buildEligibilityTreeResult(
      serviceStatus = CrsEligibilityTreeStatus.UPCOMING_ACCOMMODATION_REFERRAL,
      actionStartDate = LocalDate.parse("2023-01-01"),
    )

    val actualEligibility = toEligibilityDto(
      crn = "FAKECRN1",
      cas1 = buildEligibilityTreeResult(),
      cas2 = buildEligibilityTreeResult(),
      cas3 = buildEligibilityTreeResult(),
      dtr = buildEligibilityTreeResult(),
      crs = crs,
      pa = buildEligibilityTreeResult(),
      ppc = buildEligibilityTreeResult(PpcEligibilityTreeStatus.NOT_REQUIRED),
      data = data,
    )

    assertThat(actualEligibility.crs.commissionedRehabilitativeServices).isNull()
  }

  @Test
  fun `surfaces the CRS referral data when the CRS result is SUBMITTED`() {
    val commissionedRehabilitativeServices = buildCommissionedRehabilitativeServices()
    val commissionedRehabilitativeServicesDto = buildCommissionedRehabilitativeServicesDto()
    val data = buildDomainData(commissionedRehabilitativeServices = commissionedRehabilitativeServices)
    val crs = buildEligibilityTreeResult(serviceStatus = CrsEligibilityTreeStatus.SUBMITTED)

    val actualEligibility = toEligibilityDto(
      crn = "FAKECRN1",
      cas1 = buildEligibilityTreeResult(),
      cas2 = buildEligibilityTreeResult(),
      cas3 = buildEligibilityTreeResult(),
      dtr = buildEligibilityTreeResult(),
      crs = crs,
      pa = buildEligibilityTreeResult(),
      ppc = buildEligibilityTreeResult(PpcEligibilityTreeStatus.NOT_REQUIRED),
      data = data,
    )

    assertThat(actualEligibility.crs.commissionedRehabilitativeServices).isEqualTo(
      commissionedRehabilitativeServicesDto,
    )
  }

  @Test
  fun `toServiceResultV2 maps every field of the eligibility tree result`() {
    val result = buildEligibilityTreeResult(
      serviceStatus = CrsEligibilityTreeStatus.UPCOMING_ACCOMMODATION_REFERRAL,
      actionStartDate = LocalDate.parse("2023-01-01"),
      url = "http://example.com",
      failureReasons = listOf(FailureReason.DTR_REFERRAL_EXPIRED),
    )

    assertThat(toServiceResultV2(result)).isEqualTo(
      buildServiceResultV2(
        serviceStatus = ServiceStatusV2.CRS_UPCOMING_ACCOMMODATION_REFERRAL,
        actionStartDate = LocalDate.parse("2023-01-01"),
        url = "http://example.com",
        failureReasons = listOf(FailureReason.DTR_REFERRAL_EXPIRED),
      ),
    )
  }

  @Test
  fun `should transform to failed eligibility`() {
    val crn = "FAKECRN1"
    val expectedEligibility = buildEligibilityV2Dto(
      crn = crn,
      cas1 = buildCas1ServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.CAS1_UPSTREAM_ERROR),
        actionPosition = -1,
      ),
      cas2 = buildCas2ServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.CAS2_UPSTREAM_ERROR),
        actionPosition = -1,
      ),
      cas3 = buildCas3ServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.CAS3_UPSTREAM_ERROR),
        actionPosition = -1,
      ),
      dtr = buildDtrServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.DTR_UPSTREAM_ERROR),
        actionPosition = -1,
      ),
      crs = buildCrsServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.CRS_UPSTREAM_ERROR),
        actionPosition = -1,
      ),
      pa = buildPaServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.PA_UPSTREAM_ERROR),
      ),
      ppc = buildPpcServiceResultV2(
        serviceResult = buildServiceResultV2(ServiceStatusV2.PPC_UPSTREAM_ERROR),
      ),
    )

    val actualEligibility = toFailedEligibilityDto(crn)

    assertThat(actualEligibility).isEqualTo(expectedEligibility)
  }
}
