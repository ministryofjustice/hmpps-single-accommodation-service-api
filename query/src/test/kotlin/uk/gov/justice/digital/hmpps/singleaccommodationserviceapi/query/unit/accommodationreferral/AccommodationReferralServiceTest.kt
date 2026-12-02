package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.accommodationreferral

import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildExternalReferralDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildExternalReferralSubmissionDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.OrchestrationResultDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ReferralHistory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ReferralHistory.ApprovedPremisesApplicationStatus.PLACEMENT_ALLOCATED
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ReferralHistory.ApprovedPremisesApplicationStatus.REJECTED
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ReferralHistory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildDeliusUserDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildReferralHistory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodationreferral.AccommodationReferralOrchestrationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodationreferral.AccommodationReferralService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodationreferral.AccommodationReferralTransformer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.dutytorefer.DutyToReferQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.externalreferral.ExternalReferralQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildAccommodationReferralOrchestrationDto
import java.time.LocalDate

@ExtendWith(MockKExtension::class)
class AccommodationReferralServiceTest {

  @MockK
  lateinit var orchestrationService: AccommodationReferralOrchestrationService

  @MockK
  lateinit var dutyToReferQueryService: DutyToReferQueryService

  @MockK
  lateinit var externalReferralQueryService: ExternalReferralQueryService

  @MockK
  lateinit var caseRepository: CaseRepository

  @InjectMockKs
  lateinit var service: AccommodationReferralService

  private val crn = "X12345"
  private val caseEntity = buildCaseEntity()

  @BeforeEach
  fun setup() {
    every { caseRepository.findByCrn(crn) } returns caseEntity
  }

  @Nested
  inner class GetReferralHistory {

    @Test
    fun `should get referral history sorted by date descending`() {
      val dtrSubmissionDate = LocalDate.of(2025, 5, 1)
      val cas1Date = LocalDate.parse("2024-06-01")
      val cas2Date = LocalDate.parse("2024-03-01")
      val cas3Date = LocalDate.parse("2024-01-01")

      val orchestrationDto = buildAccommodationReferralOrchestrationDto(
        cas1Referrals = listOf(
          buildReferralHistory(REJECTED, date = cas1Date, referredBy = buildDeliusUserDto()),
        ),
        cas2Referrals = listOf(
          buildReferralHistory(
            Cas2AssessmentStatus.CANCELLED,
            applicationSubmittedDate = cas2Date,
            referredBy = buildDeliusUserDto(),
          ),
        ),
        cas3Referrals = listOf(
          buildReferralHistory(
            Cas3ReferralHistory.ApplicationStatus.REJECTED,
            Cas3ReferralHistory.AssessmentStatus.REJECTED,
            date = cas3Date,
            referralRejectionReason = "reason",
          ),
        ),
      )
      val dutyToReferDto = buildDutyToReferDto(crn = crn, submissionDate = dtrSubmissionDate)

      every {
        orchestrationService.fetchAllReferralsAggregated(
          crn,
        )
      } returns OrchestrationResultDto(data = orchestrationDto)
      every { dutyToReferQueryService.getDutyToReferHistory(caseEntity, crn) } returns listOf(dutyToReferDto)
      every { externalReferralQueryService.getExternalReferralHistory(caseEntity, crn) } returns emptyList()

      val result = service.getReferralHistory(crn)

      assertThat(result.data).hasSize(4)
      assertThat(result.data[0].date).isEqualTo(dtrSubmissionDate)
      assertThat(result.data[1].date).isEqualTo(cas1Date)
      assertThat(result.data[2].date).isEqualTo(cas2Date)
      assertThat(result.data[3].date).isEqualTo(cas3Date)
    }

    @Test
    fun `should return empty list when no referrals exist`() {
      val orchestrationDto = buildAccommodationReferralOrchestrationDto(
        cas1Referrals = emptyList(),
        cas2Referrals = emptyList(),
        cas3Referrals = emptyList(),
      )

      every {
        orchestrationService.fetchAllReferralsAggregated(
          crn,
        )
      } returns OrchestrationResultDto(data = orchestrationDto)
      every { dutyToReferQueryService.getDutyToReferHistory(caseEntity, crn) } returns emptyList()
      every { externalReferralQueryService.getExternalReferralHistory(caseEntity, crn) } returns emptyList()

      val result = service.getReferralHistory(crn)

      assertThat(result.data).isEmpty()
    }

    @Test
    fun `should return only DTR when no referrals exist`() {
      val orchestrationDto = buildAccommodationReferralOrchestrationDto(
        cas1Referrals = emptyList(),
        cas2Referrals = emptyList(),
        cas3Referrals = emptyList(),
      )

      val dutyToReferDto = buildDutyToReferDto(crn = crn)

      every {
        orchestrationService.fetchAllReferralsAggregated(
          crn,
        )
      } returns OrchestrationResultDto(data = orchestrationDto)
      every { dutyToReferQueryService.getDutyToReferHistory(caseEntity, crn) } returns listOf(dutyToReferDto)
      every { externalReferralQueryService.getExternalReferralHistory(caseEntity, crn) } returns emptyList()

      val result = service.getReferralHistory(crn)

      assertThat(result.data).containsExactlyInAnyOrderElementsOf(
        AccommodationReferralTransformer.transformReferrals(
          orchestrationDto,
          listOf(dutyToReferDto),
          emptyList(),
        ),
      )
    }

    @Test
    fun `should transform all referral types correctly`() {
      val orchestrationDto = buildAccommodationReferralOrchestrationDto()
      val dutyToReferDto = buildDutyToReferDto(crn = crn)

      every {
        orchestrationService.fetchAllReferralsAggregated(
          crn,
        )
      } returns OrchestrationResultDto(data = orchestrationDto)
      every { dutyToReferQueryService.getDutyToReferHistory(caseEntity, crn) } returns listOf(dutyToReferDto)
      every { externalReferralQueryService.getExternalReferralHistory(caseEntity, crn) } returns emptyList()

      val result = service.getReferralHistory(crn)

      assertThat(result.data).hasSize(4)
      assertThat(result.data).containsExactlyInAnyOrderElementsOf(
        AccommodationReferralTransformer.transformReferrals(
          orchestrationDto,
          listOf(dutyToReferDto),
          emptyList(),
        ),
      )
    }

    @Test
    @Suppress("LongMethod")
    fun `should filter out PENDING and ACCEPTED referrals correctly`() {
      // For CAS1, CAS2 and CAS3: Filter PENDING and ACCEPTED. Keep others (e.g. REJECTED, WITHDRAWN, etc.)
      // For DTR: Filter PENDING only. Keep others (including ACCEPTED).

      val cas1Rejected = buildReferralHistory(
        applicationStatus = REJECTED,
        referredBy = buildDeliusUserDto(),
      )
      val cas1Pending = buildReferralHistory(
        applicationStatus = Cas1ReferralHistory.ApprovedPremisesApplicationStatus.STARTED,
        referredBy = buildDeliusUserDto(),
      )
      val cas1Accepted = buildReferralHistory(
        applicationStatus = PLACEMENT_ALLOCATED,
        referredBy = buildDeliusUserDto(),
      )

      val cas2Cancelled = buildReferralHistory(
        applicationStatus = Cas2AssessmentStatus.CANCELLED,
        referredBy = buildDeliusUserDto(),
      )
      val cas2Accepted = buildReferralHistory(
        applicationStatus = Cas2AssessmentStatus.OFFER_ACCEPTED,
        referredBy = buildDeliusUserDto(),
      )

      val cas3Rejected = buildReferralHistory(
        applicationStatus = Cas3ReferralHistory.ApplicationStatus.REJECTED,
        assessmentStatus = Cas3ReferralHistory.AssessmentStatus.REJECTED,
        referralRejectionReason = "reason",
      )
      val cas3Pending = buildReferralHistory(
        applicationStatus = Cas3ReferralHistory.ApplicationStatus.SUBMITTED,
        assessmentStatus = Cas3ReferralHistory.AssessmentStatus.READY_TO_PLACE,
      )
      val cas3Accepted = buildReferralHistory(
        applicationStatus = Cas3ReferralHistory.ApplicationStatus.SUBMITTED,
        assessmentStatus = Cas3ReferralHistory.AssessmentStatus.READY_TO_PLACE,
        bookingStatus = Cas3ReferralHistory.Cas3BookingStatus.ARRIVED,
      )

      val dtrPending = buildDutyToReferDto(status = DtrStatus.SUBMITTED)
      val dtrAccepted = buildDutyToReferDto(status = DtrStatus.ACCEPTED)
      val dtrRejected = buildDutyToReferDto(status = DtrStatus.NOT_ACCEPTED)

      val orchestrationDto = buildAccommodationReferralOrchestrationDto(
        cas1Referrals = listOf(cas1Rejected, cas1Pending, cas1Accepted),
        cas2Referrals = listOf(cas2Cancelled, cas2Accepted),
        cas3Referrals = listOf(cas3Rejected, cas3Pending, cas3Accepted),
      )

      val externalReferralAccepted = buildExternalReferralDto(
        crn = crn,
        status = ExternalReferralStatus.ACCEPTED,
        submission = buildExternalReferralSubmissionDto(submissionDate = LocalDate.of(2025, 7, 3)),
      )

      every {
        orchestrationService.fetchAllReferralsAggregated(
          crn,
        )
      } returns OrchestrationResultDto(data = orchestrationDto)
      every {
        dutyToReferQueryService.getDutyToReferHistory(
          caseEntity,
          crn,
        )
      } returns listOf(dtrPending, dtrAccepted, dtrRejected)
      every {
        externalReferralQueryService.getExternalReferralHistory(
          caseEntity,
          crn,
        )
      } returns listOf(externalReferralAccepted)

      val result = service.getReferralHistory(crn)

      // Expected to keep: cas1Rejected, cas2Cancelled, cas3Rejected, dtrAccepted, dtrRejected
      // Expected to filter: cas1Pending, cas1Accepted, cas2Accepted, cas3Pending, cas3Accepted, dtrPending
      assertThat(result.data).hasSize(5)
      assertThat(result.data.map { it.id }).containsExactlyInAnyOrder(
        cas1Rejected.id,
        cas2Cancelled.id,
        cas3Rejected.id,
        dtrAccepted.submission!!.id,
        dtrRejected.submission!!.id,
      )
    }
  }
}
