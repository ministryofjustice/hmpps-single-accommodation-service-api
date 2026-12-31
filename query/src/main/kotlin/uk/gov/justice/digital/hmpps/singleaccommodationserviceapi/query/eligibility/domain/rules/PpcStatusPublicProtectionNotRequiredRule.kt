package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus

@Component
class PpcStatusPublicProtectionNotRequiredRule(
  ppcTree: PpcEligibilityTreeProvider,
) : PpcStatusRule(ppcTree, PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED) {
  override val description = "FAIL if the public protection checker outcome is that public protection is not required"
  override val failureReason = FailureReason.NO_IMMINENT_RISK
}
