package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos

data class PpcCommand(
  val isImminentRisk: Boolean,
  val otherMeasuresReduceRisk: Boolean?,
  val enhancedSupervisionNeeded: Boolean?,
)

data class PpcCommandResponse(
  val publicProtectionRequired: Boolean,
)

data class PublicProtectionCheckerAnswersDto(
  val isImminentRisk: Boolean,
  val otherMeasuresReduceRisk: Boolean?,
  val enhancedSupervisionNeeded: Boolean?,
)
