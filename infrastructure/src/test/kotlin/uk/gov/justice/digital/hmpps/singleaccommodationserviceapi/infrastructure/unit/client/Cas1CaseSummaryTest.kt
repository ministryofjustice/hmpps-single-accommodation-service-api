package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.unit.client

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ExternalRequestForPlacementOutcome
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import java.time.LocalDate

class Cas1CaseSummaryTest {
  private val today = LocalDate.of(2026, 1, 10)

  private fun summaryWithApplicationsFor(
    vararg outcomes: Cas1ExternalRequestForPlacementOutcome,
  ) = buildCas1CaseSummary(
    applications = outcomes.map { buildCas1ApplicationV2(id = it.applicationId) },
    requestForPlacements = outcomes.toList(),
  )

  private fun requestOutcome(
    status: Cas1RequestForPlacementStatus,
    arrival: LocalDate,
  ) = buildCas1ExternalRequestForPlacementOutcomeDto(
    requestForPlacement = buildCas1RequestForPlacementSummaryV2(status = status, expectedArrivalDate = arrival),
  )

  private fun placementOutcome(
    status: Cas1PlacementStatus,
    arrival: LocalDate,
  ) = buildCas1ExternalRequestForPlacementOutcomeDto(
    requestForPlacement = buildCas1RequestForPlacementSummaryV2(
      status = Cas1RequestForPlacementStatus.PLACEMENT_BOOKED,
      expectedArrivalDate = arrival,
    ),
    placement = buildCas1PlacementV2(status = status, expectedArrivalDate = arrival),
  )

  @Nested
  inner class PendingArrivalDate {
    @ParameterizedTest
    @EnumSource(Cas1RequestForPlacementStatus::class)
    fun `request for placement uses its expected arrival date regardless of status`(
      status: Cas1RequestForPlacementStatus,
    ) {
      assertThat(requestOutcome(status, today).pendingArrivalDate()).isEqualTo(today)
    }

    @Test
    fun `an upcoming placement has a pending arrival`() {
      assertThat(placementOutcome(Cas1PlacementStatus.UPCOMING, today).pendingArrivalDate()).isEqualTo(today)
    }

    @ParameterizedTest
    @EnumSource(Cas1PlacementStatus::class, names = ["UPCOMING"], mode = EnumSource.Mode.EXCLUDE)
    fun `a placement that is not upcoming falls back to the request arrival date`(status: Cas1PlacementStatus) {
      assertThat(placementOutcome(status, today).pendingArrivalDate()).isEqualTo(today)
    }

    @Test
    fun `the placement arrival date takes precedence over the request for placement date`() {
      val outcome = buildCas1ExternalRequestForPlacementOutcomeDto(
        requestForPlacement = buildCas1RequestForPlacementSummaryV2(
          status = Cas1RequestForPlacementStatus.AWAITING_MATCH,
          expectedArrivalDate = today.minusDays(5),
        ),
        placement = buildCas1PlacementV2(
          status = Cas1PlacementStatus.UPCOMING,
          expectedArrivalDate = today.plusDays(5),
        ),
      )

      assertThat(outcome.pendingArrivalDate()).isEqualTo(today.plusDays(5))
    }
  }

  @Nested
  inner class GetUpcomingPlacement {
    @Test
    fun `is the upcoming placement with the earliest expected arrival date`() {
      val later = placementOutcome(Cas1PlacementStatus.UPCOMING, today.plusDays(10))
      val earliest = placementOutcome(Cas1PlacementStatus.UPCOMING, today.plusDays(2))
      val arrived = placementOutcome(Cas1PlacementStatus.ARRIVED, today.minusDays(1))
      val request = requestOutcome(Cas1RequestForPlacementStatus.AWAITING_MATCH, today.plusDays(1))
      val summary = summaryWithApplicationsFor(later, arrived, earliest, request)

      assertThat(summary.getUpcomingPlacement()).isEqualTo(earliest.placement)
    }

    @Test
    fun `is null when there are no upcoming placements`() {
      val arrived = placementOutcome(Cas1PlacementStatus.ARRIVED, today.minusDays(1))
      val request = requestOutcome(Cas1RequestForPlacementStatus.AWAITING_MATCH, today.plusDays(1))
      val summary = summaryWithApplicationsFor(arrived, request)

      assertThat(summary.getUpcomingPlacement()).isNull()
    }

    @Test
    fun `is null when there are no requests for placement`() {
      assertThat(buildCas1CaseSummary().getUpcomingPlacement()).isNull()
    }
  }
}
