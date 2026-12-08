package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.service

import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummariesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.accommodation.AccommodationSummaryCalculator
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPrisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildTier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseMutationOrchestrationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseSnapshotAssembler
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate
import java.time.LocalDate

@ExtendWith(MockKExtension::class)
class CaseSnapshotAssemblerTest {

  @MockK
  lateinit var accommodationSummaryCalculator: AccommodationSummaryCalculator

  @InjectMockKs
  lateinit var caseSnapshotAssembler: CaseSnapshotAssembler

  @Test
  @Suppress("LongMethod")
  fun `upsertCase() calculates accommodation summaries from the DTO and applies them onto the aggregate`() {
    val crn = "X12345"
    val cpr = buildCorePersonRecord()
    val prisoner = buildPrisoner()
    val tier = buildTier(tierScore = "A")
    val currentAccommodation = buildAccommodationSummaryDto(crn = crn)
    val nextAccommodation = buildAccommodationSummaryDto(crn = crn)
    val case = buildCase(crn = crn, roshLevel = buildRoshLevel(code = "RMRH"))

    val dto = CaseMutationOrchestrationDto(
      crn = crn,
      cpr = cpr,
      tier = tier,
      prisoner = prisoner,
      cas1CaseSummary = null,
      cas3CurrentPremises = null,
      cas3Application = null,
      case = case,
    )

    every {
      accommodationSummaryCalculator.calculateAccommodationSummaries(
        crn = crn,
        addresses = cpr.addresses,
        prisoner = prisoner,
        cas1Residence = null,
        cas3CurrentPremises = null,
        cas1UpcomingPlacement = null,
        cas3Application = null,
      )
    } returns AccommodationSummariesDto(
      currentAccommodation = currentAccommodation,
      nextAccommodation = nextAccommodation,
      caseAccommodationStatus = CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE,
      caseAccommodationStatusDate = LocalDate.now(),
    )

    val aggregate = CaseAggregate.hydrateNew()

    val result = caseSnapshotAssembler.upsertCase(aggregate, dto)

    verify(exactly = 1) {
      accommodationSummaryCalculator.calculateAccommodationSummaries(
        crn = crn,
        addresses = cpr.addresses,
        prisoner = prisoner,
        cas1Residence = null,
        cas3CurrentPremises = null,
        cas1UpcomingPlacement = null,
        cas3Application = null,
      )
    }

    val snapshot = result.snapshot()
    assertThat(snapshot.tierScore).isEqualTo(tier.tierScore)
    assertThat(snapshot.firstName).isEqualTo(cpr.firstName)
    assertThat(snapshot.lastName).isEqualTo(cpr.lastName)
    assertThat(snapshot.dateOfBirth).isEqualTo(cpr.dateOfBirth)
    assertThat(snapshot.currentAccommodation).isEqualTo(currentAccommodation)
    assertThat(snapshot.nextAccommodation).isEqualTo(nextAccommodation)
    assertThat(snapshot.accommodationStatus).isEqualTo(CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE)
    assertThat(snapshot.accommodationStatusDate).isEqualTo(LocalDate.now())
    assertThat(snapshot.roshLevelCode).isEqualTo("RMRH")
    assertThat(snapshot.assignedToForename).isEqualTo(case.staff.name.forename)
    assertThat(snapshot.assignedToSurname).isEqualTo(case.staff.name.surname)
    assertThat(snapshot.assignedToUsername).isEqualTo(case.staff.username)
  }

  @Test
  fun `upsertCase() passes the residence and upcoming placement from the cas1 case summary`() {
    val crn = "X12345"
    val today = LocalDate.of(2026, 1, 10)

    val application = buildCas1ApplicationV2(status = Cas1ApplicationStatus.AWAITING_PLACEMENT)
    val upcomingPlacement = buildCas1PlacementV2(
      status = Cas1PlacementStatus.UPCOMING,
      expectedArrivalDate = today.plusDays(3),
    )
    val upcoming = buildCas1ExternalRequestForPlacementOutcomeDto(
      applicationId = application.id,
      requestForPlacement = buildCas1RequestForPlacementSummaryV2(expectedArrivalDate = today.plusDays(3)),
      placement = upcomingPlacement,
    )
    val past = buildCas1ExternalRequestForPlacementOutcomeDto(
      applicationId = application.id,
      requestForPlacement = buildCas1RequestForPlacementSummaryV2(expectedArrivalDate = today.minusDays(3)),
      placement = buildCas1PlacementV2(status = Cas1PlacementStatus.DEPARTED, expectedArrivalDate = today.minusDays(3)),
    )
    val residence = buildCas1PlacementV2()
    val dto = CaseMutationOrchestrationDto(
      crn = crn,
      cpr = null,
      tier = null,
      prisoner = null,
      cas1CaseSummary = buildCas1CaseSummary(
        applications = listOf(application),
        requestForPlacements = listOf(past, upcoming),
        residence = residence,
      ),
      cas3CurrentPremises = null,
      cas3Application = null,
      case = null,
    )

    every {
      accommodationSummaryCalculator.calculateAccommodationSummaries(
        crn = crn,
        addresses = null,
        prisoner = null,
        cas1Residence = residence,
        cas3CurrentPremises = null,
        cas1UpcomingPlacement = upcomingPlacement,
        cas3Application = null,
      )
    } returns AccommodationSummariesDto()

    caseSnapshotAssembler.upsertCase(CaseAggregate.hydrateNew(), dto)

    verify(exactly = 1) {
      accommodationSummaryCalculator.calculateAccommodationSummaries(
        crn = crn,
        addresses = null,
        prisoner = null,
        cas1Residence = residence,
        cas3CurrentPremises = null,
        cas1UpcomingPlacement = upcomingPlacement,
        cas3Application = null,
      )
    }
  }

  @Test
  fun `upsertCase() sets null accommodation fields when nothing calculated`() {
    val crn = "X12345"
    val dto = CaseMutationOrchestrationDto(
      crn = crn,
      cpr = null,
      tier = null,
      prisoner = null,
      cas1CaseSummary = null,
      cas3CurrentPremises = null,
      cas3Application = null,
      case = null,
    )

    every {
      accommodationSummaryCalculator.calculateAccommodationSummaries(
        crn = crn,
        addresses = null,
        prisoner = null,
        cas1Residence = null,
        cas3CurrentPremises = null,
        cas1UpcomingPlacement = null,
        cas3Application = null,
      )
    } returns AccommodationSummariesDto()

    val aggregate = CaseAggregate.hydrateNew()

    val snapshot = caseSnapshotAssembler.upsertCase(aggregate, dto).snapshot()

    assertThat(snapshot.currentAccommodation).isNull()
    assertThat(snapshot.nextAccommodation).isNull()
    assertThat(snapshot.accommodationStatus).isNull()
    assertThat(snapshot.accommodationStatusDate).isNull()
    assertThat(snapshot.roshLevelCode).isNull()
    assertThat(snapshot.assignedToForename).isNull()
    assertThat(snapshot.assignedToSurname).isNull()
    assertThat(snapshot.assignedToUsername).isNull()
  }
}
