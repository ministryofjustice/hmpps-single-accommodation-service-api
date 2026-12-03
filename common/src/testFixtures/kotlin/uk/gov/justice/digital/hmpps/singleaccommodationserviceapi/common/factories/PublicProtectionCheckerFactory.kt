package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto

fun buildPublicProtectionCheckerAnswersDto(
  isImminentRisk: Boolean = false,
  otherMeasuresReduceRisk: Boolean? = null,
  enhancedSupervisionNeeded: Boolean? = null,
) = PublicProtectionCheckerAnswersDto(
  isImminentRisk = isImminentRisk,
  otherMeasuresReduceRisk = otherMeasuresReduceRisk,
  enhancedSupervisionNeeded = enhancedSupervisionNeeded,
)
