package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto

fun buildPublicProtectionCheckerAnswersDto(
  supervisionRequired: Boolean = false,
  controlMeasuresSuitable: Boolean = false,
  practicalSupportSufficient: Boolean = false,
) = PublicProtectionCheckerAnswersDto(
  supervisionRequired = supervisionRequired,
  controlMeasuresSuitable = controlMeasuresSuitable,
  practicalSupportSufficient = practicalSupportSufficient,
)
