package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity

interface HasCurrentAccommodation {
  val currentAccommodation: AccommodationSummaryDto?

  /** The resolved type, which may be absent even when current accommodation is known. */
  val currentAccommodationTypeEntity: AccommodationTypeEntity?
}
