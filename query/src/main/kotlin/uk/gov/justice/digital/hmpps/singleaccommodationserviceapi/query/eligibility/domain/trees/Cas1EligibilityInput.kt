package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.RoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasCurrentAccommodation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasSex
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasTierScore

data class Cas1EligibilityInput(
  override val sex: SexCode?,
  override val tierScore: String?,
  override val currentAccommodationTypeEntity: AccommodationTypeEntity?,
  override val currentAccommodation: AccommodationSummaryDto?,
  override val roshLevel: RoshLevel?,
) : HasCurrentAccommodation,
  HasRoshLevel,
  HasSex,
  HasTierScore

fun DomainData.toCas1EligibilityInput() = Cas1EligibilityInput(
  sex = sex,
  tierScore = tierScore,
  currentAccommodationTypeEntity = currentAccommodationTypeEntity,
  currentAccommodation = currentAccommodation,
  roshLevel = roshLevel,
)
