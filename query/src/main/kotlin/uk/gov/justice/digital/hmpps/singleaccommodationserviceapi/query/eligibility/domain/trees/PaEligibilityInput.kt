package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasNextAccommodation

data class PaEligibilityInput(
  override val nextAccommodations: List<AccommodationSummaryDto>,
  override val cas1Application: Cas1ApplicationDomainData,
  override val cas3Application: Cas3Application?,
) : HasNextAccommodation,
  HasCas1ApplicationDomainData,
  HasCas3Application

fun DomainData.toPaEligibilityInput() = PaEligibilityInput(
  nextAccommodations = nextAccommodations,
  cas1Application = cas1Application,
  cas3Application = cas3Application,
)
