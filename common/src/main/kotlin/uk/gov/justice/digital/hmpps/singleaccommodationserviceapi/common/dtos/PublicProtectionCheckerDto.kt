package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos

data class PpcCommand(
  val risk: Boolean,
  val otherMeasures: Boolean?,
  val enhancedSupervision: Boolean?,
)

data class PpcCommandResponse(
  val publicProtectionRequired: Boolean,
)

data class PublicProtectionCheckerAnswersDto(
  val risk: Boolean?,
  val otherMeasures: Boolean?,
  val enhancedSupervision: Boolean?,
)
