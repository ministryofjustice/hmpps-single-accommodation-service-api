package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.RoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.SexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasCurrentAccommodation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasDob
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasNextAccommodation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasSexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasTierScore
import java.time.LocalDate

data class Cas2EligibilityInput(
  override val dob: LocalDate?,
  override val tierScore: String?,
  override val sexualOffenceRegistrations: SexualOffenceRegistrations?,
  override val roshLevel: RoshLevel?,
  override val currentAccommodationTypeEntity: AccommodationTypeEntity?,
  override val currentAccommodation: AccommodationSummaryDto?,
  override val nextAccommodations: List<AccommodationSummaryDto>,
) : HasCurrentAccommodation,
  HasDob,
  HasNextAccommodation,
  HasTierScore,
  HasRoshLevel,
  HasSexualOffenceRegistrations

fun DomainData.toCas2EligibilityInput() = Cas2EligibilityInput(
  dob = dob,
  tierScore = tierScore,
  sexualOffenceRegistrations = sexualOffenceRegistrations,
  roshLevel = roshLevel,
  currentAccommodationTypeEntity = currentAccommodationTypeEntity,
  currentAccommodation = currentAccommodation,
  nextAccommodations = nextAccommodations,
)
