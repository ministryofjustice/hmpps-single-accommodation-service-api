package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.PublicProtectionCheckerEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.utils.TestData
import java.util.UUID

@TestData
fun buildPublicProtectionCheckerEntity(
  id: UUID = UUID.randomUUID(),
  sasCaseId: UUID = UUID.randomUUID(),
  isImminentRisk: Boolean = false,
  otherMeasuresReduceRisk: Boolean? = null,
  enhancedSupervisionNeeded: Boolean? = null,
) = PublicProtectionCheckerEntity(
  id = id,
  sasCaseId = sasCaseId,
  isImminentRisk = isImminentRisk,
  otherMeasuresReduceRisk = otherMeasuresReduceRisk,
  enhancedSupervisionNeeded = enhancedSupervisionNeeded,
)
