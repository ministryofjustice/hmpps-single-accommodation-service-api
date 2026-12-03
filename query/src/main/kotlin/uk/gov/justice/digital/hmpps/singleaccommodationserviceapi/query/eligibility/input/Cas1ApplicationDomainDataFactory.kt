package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import java.time.Clock
import java.time.LocalDate

@Service
class Cas1ApplicationDomainDataFactory(
  private val clock: Clock,
) {

  fun buildCas1ApplicationDomainData(
    cas1CaseSummary: Cas1CaseSummary,
  ): Cas1ApplicationDomainData {
    val activeApplication = cas1CaseSummary.applications
      .filterNot { it.status == Cas1ApplicationStatus.EXPIRED }
      .maxWithOrNull(compareBy { it.createdAt })

    val today = LocalDate.now(clock)

    val validRequestForPlacements = cas1CaseSummary.validRequestForPlacements

    val pendingArrivals = cas1CaseSummary.getPendingArrivals(today)

    val upcoming = cas1CaseSummary.getUpcomingRequestForPlacement(today)

    val history = (validRequestForPlacements - pendingArrivals.toSet())
      .sortedByDescending { it.statusLastUpdated }

    val currentOutcome = upcoming ?: history.firstOrNull().takeIf {
      it?.applicationId == activeApplication?.id || it?.placement?.status == Cas1PlacementStatus.ARRIVED
    }

    val currentOutcomeApplication = currentOutcome?.let { outcome ->
      cas1CaseSummary.applications.find { it.id == outcome.applicationId }
    }

    return Cas1ApplicationDomainData(
      activeApplication = activeApplication,
      currentOutcomeApplication = currentOutcomeApplication,
      currentOutcome = currentOutcome,
      historyExcludingCurrentOutcome = history.filter { outcome -> outcome != currentOutcome },
    )
  }
}
