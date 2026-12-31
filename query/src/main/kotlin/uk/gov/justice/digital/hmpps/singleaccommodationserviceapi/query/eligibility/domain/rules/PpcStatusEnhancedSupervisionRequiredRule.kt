package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus

@Component
class PpcStatusEnhancedSupervisionRequiredRule(
  ppcTree: PpcEligibilityTreeProvider,
) : PpcStatusRule(ppcTree, PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION) {
  override val description = "FAIL if the public protection checker outcome requires enhanced supervision"
  override val failureReason = FailureReason.PPC_ENHANCED_SUPERVISION_REQUIRED
}
