package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus

@Component
class PpcStatusOtherMeasuresRequiredRule(
  ppcTree: PpcEligibilityTreeProvider,
) : PpcStatusRule(ppcTree, PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES) {
  override val description = "FAIL if the public protection checker outcome is that risk can be managed with other measures"
  override val failureReason = FailureReason.RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES
}
