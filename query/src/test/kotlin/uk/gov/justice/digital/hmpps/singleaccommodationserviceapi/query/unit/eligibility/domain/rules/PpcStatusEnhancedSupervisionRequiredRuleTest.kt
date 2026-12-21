package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusEnhancedSupervisionRequiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcStatusEnhancedSupervisionRequiredRuleTest {
  @Test
  fun `rule fails when the PPC outcome requires enhanced supervision`() {
    assertStatus(
      PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION,
      RuleStatus.FAIL,
      FailureReason.PPC_ENHANCED_SUPERVISION_REQUIRED,
    )
  }

  @ParameterizedTest
  @EnumSource(
    value = PpcEligibilityTreeStatus::class,
    names = ["COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION"],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `rule passes for all other PPC outcomes`(status: PpcEligibilityTreeStatus) {
    assertStatus(status, RuleStatus.PASS)
  }

  private fun assertStatus(
    status: PpcEligibilityTreeStatus,
    expected: RuleStatus,
    expectedFailureReason: FailureReason? = null,
  ) {
    val data = buildDomainData()
    val context = EvaluationContext<DomainData, PpcEligibilityTreeStatus>(data = data, currentResult = null)
    val node = mockk<DecisionNode<DomainData, PpcEligibilityTreeStatus>>()
    every { node.eval(any()) } answers {
      assertThat(firstArg<EvaluationContext<DomainData, PpcEligibilityTreeStatus>>()).isSameAs(context)
      EligibilityTreeResult(serviceStatus = status)
    }
    val tree = mockk<PpcEligibilityTreeProvider> {
      every { initialContext(data) } returns context
      every { tree() } returns node
    }

    assertThat(PpcStatusEnhancedSupervisionRequiredRule(tree).evaluate(data))
      .isEqualTo(
        RuleResult(
          "FAIL if the public protection checker outcome requires enhanced supervision",
          expected,
          expectedFailureReason,
        ),
      )
  }
}
