package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto

fun buildPublicProtectionCheckerAnswersDto(
  risk: Boolean? = null,
  otherMeasures: Boolean? = null,
  enhancedSupervision: Boolean? = null,
) = PublicProtectionCheckerAnswersDto(
  risk = risk,
  otherMeasures = otherMeasures,
  enhancedSupervision = enhancedSupervision,
)
