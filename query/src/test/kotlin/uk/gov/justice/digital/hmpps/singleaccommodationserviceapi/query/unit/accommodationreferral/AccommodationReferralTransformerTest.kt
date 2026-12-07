package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.accommodationreferral

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralWithdrawalReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDtrSubmission
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildExternalReferralDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildExternalReferralSubmissionDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildStaffDetailDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ReferralHistory.ApprovedPremisesApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildDeliusUserDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildReferralHistory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodationreferral.AccommodationReferralTransformer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildAccommodationReferralOrchestrationDto
import java.time.LocalDate

class AccommodationReferralTransformerTest {
  @Test
  @Suppress("LongMethod")
  fun `should transform orchestration dto to list of accommodation referral dtos`() {
    val orchestrationDto = buildAccommodationReferralOrchestrationDto()

    val result = AccommodationReferralTransformer.transformReferrals(
      orchestrationDto,
      listOf(buildDutyToReferDto(submission = buildDtrSubmission(createdByUsername = "TEST_USER"))),
      emptyList(),
    )

    assertThat(result).hasSize(4)
    assertThat(result.map { it.type }).containsExactlyInAnyOrder(
      AccommodationService.CAS1,
      AccommodationService.CAS2,
      AccommodationService.CAS3,
      AccommodationService.DTR,
    )

    result.forEach {
      when (it.type) {
        AccommodationService.DTR -> {
          assertThat(it.referralRejectionReason).isEqualTo("NOT_ELIGIBLE")
          assertThat(it.withdrawalReason).isEqualTo("NOT_ELIGIBLE")
          assertThat(it.localAuthorityArea).isEqualTo("localAuthorityAreaName")
          assertThat(it.pdu).isEqualTo("localAuthorityAreaName")
          assertThat(it.referredBy).isEqualTo(buildStaffDetailDto("Someone", "TEST_USER"))
          assertThat(it.placementAddress).isNull()
          assertThat(it.placementStatus).isEqualTo("NO_LOCAL_CONNECTION")
          assertThat(it.uiUrl).isNull()
        }

        AccommodationService.CAS1 -> {
          assertThat(it.referralRejectionReason).isEqualTo("Some reason")
          assertThat(it.withdrawalReason).isNull()
          assertThat(it.localAuthorityArea).isEqualTo("Some area")
          assertThat(it.pdu).isEqualTo("Some pdu")
          assertThat(it.referredBy).isEqualTo(buildStaffDetailDto(name = "Joe Bloggs"))
          assertThat(it.placementAddress).isEqualTo("Some address")
          assertThat(it.placementStatus).isEqualTo("notArrived")
        }

        AccommodationService.CAS3 -> {
          assertThat(it.referralRejectionReason).isEqualTo("Some reason")
          assertThat(it.withdrawalReason).isNull()
          assertThat(it.localAuthorityArea).isEqualTo("Some area")
          assertThat(it.pdu).isEqualTo("Some pdu")
          assertThat(it.referredBy).isEqualTo(buildStaffDetailDto(name = "Joe Bloggs"))
          assertThat(it.placementAddress).isEqualTo("Some address")
          assertThat(it.placementStatus).isEqualTo("departed")
          assertThat(it.uiUrl).isEqualTo("https://example.com/referral")
        }

        AccommodationService.CAS2 -> {
          assertThat(it.status).isEqualTo(AccommodationReferralStatus.CANCELLED)
          assertThat(it.referralRejectionReason).isEqualTo("Some reason")
          assertThat(it.referralRejectionReasonDetail).isNull()
          assertThat(it.withdrawalReason).isNull()
          assertThat(it.localAuthorityArea).isEqualTo("Some area")
          assertThat(it.pdu).isEqualTo("Some pdu")
          assertThat(it.referredBy).isEqualTo(buildStaffDetailDto(name = "Joe Bloggs", username = null))
          assertThat(it.placementAddress).isEqualTo("Some address")
          assertThat(it.placementStatus).isNull()
          assertThat(it.uiUrl).isEqualTo("https://example.com/referral")
          assertThat(it.applicationLastUpdatedDate).isEqualTo(LocalDate.now())
          assertThat(it.date).isEqualTo(LocalDate.now())
        }

        else -> {}
      }
    }
  }

  @Test
  fun `should transform CAS2 application sub-status`() {
    val orchestrationDto = buildAccommodationReferralOrchestrationDto(
      cas1Referrals = emptyList(),
      cas2Referrals = listOf(
        buildReferralHistory(
          applicationStatus = Cas2AssessmentStatus.CANCELLED,
          applicationSubStatus = "some-sub-status",
        ),
      ),
      cas3Referrals = emptyList(),
    )

    val result = AccommodationReferralTransformer.transformReferrals(
      orchestrationDto,
      emptyList(),
      emptyList(),
    )

    assertThat(result).hasSize(1)
    assertThat(result.first().subStatus).isEqualTo("some-sub-status")
  }

  @Test
  fun `should transform CAS1 withdrawal reason`() {
    val referral = buildReferralHistory(
      applicationStatus = ApprovedPremisesApplicationStatus.WITHDRAWN,
      withdrawalReason = "DuplicatePlacementRequest",
      referredBy = buildDeliusUserDto(),
    )
    val orchestrationDto =
      buildAccommodationReferralOrchestrationDto(
        cas1Referrals = listOf(referral),
        cas2Referrals = emptyList(),
        cas3Referrals = emptyList(),
      )

    val result = AccommodationReferralTransformer.transformReferrals(
      orchestrationDto,
      emptyList(),
      emptyList(),
    )

    assertThat(result).hasSize(1)
    assertThat(result.first().withdrawalReason).isEqualTo("DuplicatePlacementRequest")
  }

  @Test
  fun `should transform external referral to accommodation referral dto`() {
    val orchestrationDto =
      buildAccommodationReferralOrchestrationDto(
        cas1Referrals = emptyList(),
        cas2Referrals = emptyList(),
        cas3Referrals = emptyList(),
      )
    val externalReferral = buildExternalReferralDto(
      status = ExternalReferralStatus.ARCHIVED,
      submission = buildExternalReferralSubmissionDto(
        createdBy = "Joe Bloggs",
        createdByUsername = "JBLOGGS",
        organisationName = "Some charity",
        outcomeNote = "Some reason for rejection",
      ),
      withdrawalReason = ExternalReferralWithdrawalReason.ANOTHER_REASON,
      otherReason = "Some other reason",
      withdrawalNote = "Some note",
    )

    val result = AccommodationReferralTransformer.transformReferrals(
      orchestrationDto,
      emptyList(),
      listOf(externalReferral),
    )

    assertThat(result).hasSize(1)
    val externalReferralResult = result.first()
    assertThat(externalReferralResult.id).isEqualTo(externalReferral.submission.id)
    assertThat(externalReferralResult.type).isEqualTo(AccommodationService.ER)
    assertThat(externalReferralResult.status).isEqualTo(AccommodationReferralStatus.ARCHIVED)
    assertThat(externalReferralResult.date).isEqualTo(externalReferral.submission.submissionDate)
    assertThat(externalReferralResult.referralRejectionReason).isNull()
    assertThat(externalReferralResult.referralRejectionReasonDetail).isNull()
    assertThat(externalReferralResult.localAuthorityArea).isNull()
    assertThat(externalReferralResult.pdu).isNull()
    assertThat(externalReferralResult.placementAddress).isNull()
    assertThat(externalReferralResult.placementStatus).isNull()
    assertThat(externalReferralResult.uiUrl).isNull()
    assertThat(externalReferralResult.referredBy)
      .isEqualTo(buildStaffDetailDto(name = "Joe Bloggs", username = "JBLOGGS"))
    assertThat(externalReferralResult.withdrawalReason).isEqualTo(ExternalReferralWithdrawalReason.ANOTHER_REASON.name)
    assertThat(externalReferralResult.otherReason).isEqualTo("Some other reason")
    assertThat(externalReferralResult.withdrawalNote).isEqualTo("Some note")
    assertThat(externalReferralResult.organisationName).isEqualTo("Some charity")
  }
}
