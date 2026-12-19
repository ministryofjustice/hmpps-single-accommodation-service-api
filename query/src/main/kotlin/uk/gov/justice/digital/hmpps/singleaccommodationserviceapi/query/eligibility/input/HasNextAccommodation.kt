package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto

interface HasNextAccommodation {
  val nextAccommodations: List<AccommodationSummaryDto>
}
