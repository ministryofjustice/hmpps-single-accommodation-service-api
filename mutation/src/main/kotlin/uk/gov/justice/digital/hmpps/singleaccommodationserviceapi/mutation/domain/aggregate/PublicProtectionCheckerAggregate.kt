package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate

import java.util.UUID

class PublicProtectionCheckerAggregate private constructor(
  private val id: UUID,
  private val caseId: UUID,
  private val isImminentRisk: Boolean,
  private val otherMeasuresReduceRisk: Boolean?,
  private val enhancedSupervisionNeeded: Boolean?,
) {
  companion object {
    fun create(
      caseId: UUID,
      isImminentRisk: Boolean,
      otherMeasuresReduceRisk: Boolean?,
      enhancedSupervisionNeeded: Boolean?,
    ) = PublicProtectionCheckerAggregate(
      id = UUID.randomUUID(),
      caseId = caseId,
      isImminentRisk = isImminentRisk,
      otherMeasuresReduceRisk = otherMeasuresReduceRisk,
      enhancedSupervisionNeeded = enhancedSupervisionNeeded,
    )
  }

  fun snapshot() = PublicProtectionCheckerSnapshot(
    id = id,
    caseId = caseId,
    isImminentRisk = isImminentRisk,
    otherMeasuresReduceRisk = otherMeasuresReduceRisk,
    enhancedSupervisionNeeded = enhancedSupervisionNeeded,
  )

  data class PublicProtectionCheckerSnapshot(
    val id: UUID,
    val caseId: UUID,
    val isImminentRisk: Boolean,
    val otherMeasuresReduceRisk: Boolean?,
    val enhancedSupervisionNeeded: Boolean?,
  )
}
