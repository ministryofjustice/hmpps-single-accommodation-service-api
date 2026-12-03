package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.input

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainDataFactory
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class Cas1ApplicationDomainDataFactoryTest {
  private val today = LocalDate.of(2026, 1, 10)
  private val now = LocalDateTime.of(2026, 1, 10, 12, 0)
  private val clock = Clock.fixed(Instant.parse("2026-01-10T12:00:00Z"), ZoneOffset.UTC)
  private val factory = Cas1ApplicationDomainDataFactory(clock)

  private fun outcome(
    applicationId: UUID,
    updated: LocalDateTime = now,
    requestStatus: Cas1RequestForPlacementStatus = Cas1RequestForPlacementStatus.PLACEMENT_BOOKED,
    arrival: LocalDate = today.plusDays(1),
    placementStatus: Cas1PlacementStatus? = null,
  ) = buildCas1ExternalRequestForPlacementOutcomeDto(
    requestForPlacement = buildCas1RequestForPlacementSummaryV2(
      status = requestStatus,
      expectedArrivalDate = arrival,
      statusLastUpdated = updated,
    ),
    placement = placementStatus?.let {
      buildCas1PlacementV2(status = it, expectedArrivalDate = arrival, statusLastUpdated = updated)
    },
    applicationId = applicationId,
    statusLastUpdated = updated,
  )

  @Nested
  inner class BuildCas1ApplicationDomainData {
    @Test
    fun `has no active application or current outcome when all applications are expired`() {
      val expired = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED)
      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(
          applications = listOf(expired),
          requestForPlacements = listOf(outcome(expired.id)),
        ),
      )

      assertThat(result.activeApplication).isNull()
      assertThat(result.currentOutcomeApplication).isNull()
      assertThat(result.currentOutcome).isNull()
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @Test
    fun `keeps an older application historic outcome in history rather than making it current`() {
      val older = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"))
      val newer = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"))
      val historic = outcome(older.id, placementStatus = Cas1PlacementStatus.DEPARTED)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(
          applications = listOf(older, newer),
          requestForPlacements = listOf(historic),
        ),
      )

      assertThat(result.activeApplication).isEqualTo(newer)
      assertThat(result.currentOutcomeApplication).isNull()
      assertThat(result.currentOutcome).isNull()
      assertThat(result.historyExcludingCurrentOutcome).containsExactly(historic)
    }

    @Test
    fun `keeps an arrived placement on an older non expired application as current`() {
      val older = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"))
      val newer = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"))
      val arrived = outcome(older.id, placementStatus = Cas1PlacementStatus.ARRIVED)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(
          applications = listOf(older, newer),
          requestForPlacements = listOf(arrived),
        ),
      )

      assertThat(result.activeApplication).isEqualTo(newer)
      assertThat(result.currentOutcomeApplication).isEqualTo(older)
      assertThat(result.currentOutcome).isEqualTo(arrived)
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @Test
    fun `uses the most recently created non expired application when there are no outcomes`() {
      val older = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"))
      val newer = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"))
      val expired = buildCas1ApplicationV2(
        status = Cas1ApplicationStatus.EXPIRED,
        createdAt = OffsetDateTime.parse("2026-01-09T00:00:00Z"),
      )

      val summary = buildCas1CaseSummary(applications = listOf(older, expired, newer))

      val result = factory.buildCas1ApplicationDomainData(summary)

      assertThat(result.activeApplication).isEqualTo(newer)
      assertThat(result.currentOutcomeApplication).isNull()
      assertThat(result.currentOutcome).isNull()
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @Test
    fun `uses the application of an upcoming outcome even if a newer application exists`() {
      val outcomeApplication = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"))
      val newerApplication = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"))
      val upcoming = outcome(outcomeApplication.id, requestStatus = Cas1RequestForPlacementStatus.AWAITING_MATCH)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(
          applications = listOf(outcomeApplication, newerApplication),
          requestForPlacements = listOf(upcoming),
        ),
      )

      assertThat(result.currentOutcomeApplication).isEqualTo(outcomeApplication)
      assertThat(result.activeApplication).isEqualTo(newerApplication)
      assertThat(result.currentOutcome).isEqualTo(upcoming)
    }

    @Test
    fun `the upcoming outcome is the pending arrival with the earliest arrival date`() {
      val application = buildCas1ApplicationV2()
      val later = outcome(
        application.id,
        requestStatus = Cas1RequestForPlacementStatus.AWAITING_MATCH,
        arrival = today.plusDays(20),
      )
      val earliest = outcome(
        application.id,
        requestStatus = Cas1RequestForPlacementStatus.REQUEST_SUBMITTED,
        arrival = today.plusDays(2),
      )

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(application), requestForPlacements = listOf(later, earliest)),
      )

      assertThat(result.currentOutcome).isEqualTo(earliest)
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @Test
    fun `falls back to the most recently updated historic outcome when nothing is pending`() {
      val application = buildCas1ApplicationV2()
      val oldest = outcome(application.id, updated = now.minusDays(3))
      val latest = outcome(application.id, updated = now)
      val middle = outcome(application.id, updated = now.minusDays(1))

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(application), requestForPlacements = listOf(oldest, latest, middle)),
      )

      assertThat(result.currentOutcome).isEqualTo(latest)
      assertThat(result.historyExcludingCurrentOutcome).containsExactly(middle, oldest)
    }

    @Test
    fun `history includes outcomes from other applications when there is an upcoming outcome`() {
      val application = buildCas1ApplicationV2()
      val otherApplication = buildCas1ApplicationV2()
      val upcoming = outcome(application.id, requestStatus = Cas1RequestForPlacementStatus.AWAITING_MATCH)
      val older = outcome(otherApplication.id, updated = now.minusDays(2))
      val newer = outcome(otherApplication.id, updated = now.minusDays(1))

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(
          applications = listOf(application, otherApplication),
          requestForPlacements = listOf(older, upcoming, newer),
        ),
      )

      assertThat(result.currentOutcome).isEqualTo(upcoming)
      assertThat(result.historyExcludingCurrentOutcome).containsExactly(newer, older)
    }

    @Test
    fun `an outcome with a pending arrival in the past is treated as history`() {
      val application = buildCas1ApplicationV2()
      val stale = outcome(
        application.id,
        requestStatus = Cas1RequestForPlacementStatus.AWAITING_MATCH,
        arrival = today.minusDays(1),
      )

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(application), requestForPlacements = listOf(stale)),
      )

      assertThat(result.currentOutcome).isEqualTo(stale)
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @ParameterizedTest
    @EnumSource(Cas1PlacementStatus::class, names = ["UPCOMING", "ARRIVED"], mode = EnumSource.Mode.EXCLUDE)
    fun `drops an expired application outcome unless placement is upcoming or arrived`(status: Cas1PlacementStatus) {
      val expired = buildCas1ApplicationV2(
        status = Cas1ApplicationStatus.EXPIRED,
        createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
      )
      val active = buildCas1ApplicationV2(createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"))
      val expiredOutcome = outcome(expired.id, placementStatus = status, updated = now)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(expired, active), requestForPlacements = listOf(expiredOutcome)),
      )

      assertThat(result.currentOutcome).isNull()
      assertThat(result.currentOutcomeApplication).isNull()
      assertThat(result.historyExcludingCurrentOutcome).isEmpty()
    }

    @Test
    fun `discards a current outcome whose application has expired when it has no placement`() {
      val expired = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED)
      val active = buildCas1ApplicationV2()
      val expiredOutcome = outcome(expired.id, placementStatus = null)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(expired, active), requestForPlacements = listOf(expiredOutcome)),
      )

      assertThat(result.currentOutcome).isNull()
      assertThat(result.activeApplication).isEqualTo(active)
    }

    @Test
    fun `keeps a current outcome whose application has expired when the placement has arrived`() {
      val expired = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED)
      val active = buildCas1ApplicationV2()
      val arrivedOutcome = outcome(expired.id, placementStatus = Cas1PlacementStatus.ARRIVED)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(expired, active), requestForPlacements = listOf(arrivedOutcome)),
      )

      assertThat(result.currentOutcome).isEqualTo(arrivedOutcome)
      assertThat(result.currentOutcomeApplication).isEqualTo(expired)
      assertThat(result.activeApplication).isEqualTo(active)
    }

    @Test
    fun `keeps an upcoming outcome whose application has expired`() {
      val expired = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED)
      val upcoming = outcome(expired.id, placementStatus = Cas1PlacementStatus.UPCOMING)

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(expired), requestForPlacements = listOf(upcoming)),
      )

      assertThat(result.currentOutcome).isEqualTo(upcoming)
      assertThat(result.currentOutcomeApplication).isEqualTo(expired)
      assertThat(result.activeApplication).isNull()
    }

    @Test
    fun `an expired application outcome without an upcoming or arrived placement is not in the history`() {
      val expired = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED)
      val active = buildCas1ApplicationV2()
      val discarded = outcome(expired.id, updated = now)
      val older = outcome(active.id, updated = now.minusDays(1))

      val result = factory.buildCas1ApplicationDomainData(
        buildCas1CaseSummary(applications = listOf(expired, active), requestForPlacements = listOf(discarded, older)),
      )

      assertThat(result.currentOutcome).isEqualTo(older)
      assertThat(result.historyExcludingCurrentOutcome).doesNotContain(discarded)
    }
  }
}
