package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus

@Component
class PpcStatusNotStartedRule(
  ppcTree: PpcEligibilityTreeProvider,
) : PpcStatusRule(ppcTree, PpcEligibilityTreeStatus.NOT_STARTED) {
  override val description = "FAIL if the public protection checker needs to be completed"
  override val failureReason = FailureReason.NO_PPC_ANSWERS
}
