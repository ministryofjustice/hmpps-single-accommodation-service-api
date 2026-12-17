package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ConfirmedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.FixedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNodeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeInfo

class DecisionTreeBuilderTest {
  private val engine: RulesEngine = mockk()
  private val builder = DecisionTreeBuilder<DomainData, EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo(id = "CRS"))

  @Test
  fun `ruleSet creates and returns RuleSetNodeBuilder`() {
    val ruleSet: RuleSet<DomainData> = mockk()
    every { ruleSet.name } returns "TestRuleSet"

    val result = builder.ruleSet(ruleSet)

    assertThat(result).isInstanceOf(RuleSetNodeBuilder::class.java)
  }

  @Test
  fun `inline ruleSet preserves its name and ordered rules`() {
    val firstRule: Rule<DomainData> = mockk()
    val secondRule: Rule<DomainData> = mockk()
    val outcome = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val node = builder.ruleSet("PASS if both rules pass", firstRule, secondRule)
      .onPass(outcome)
      .onFail(outcome)
      .build()

    assertThat(node.ruleSetName).isEqualTo("PASS if both rules pass")
    assertThat(node.ruleSet.name).isEqualTo(node.ruleSetName)
    assertThat(node.ruleSet.getRules()).containsExactly(firstRule, secondRule)
    assertThat(node.ruleSet.rulesAreMutuallyExclusive).isFalse()
  }

  @Test
  fun `inline ruleSet supports mutually exclusive rules`() {
    val firstRule: Rule<DomainData> = mockk()
    val secondRule: Rule<DomainData> = mockk()
    val outcome = builder.confirmed()

    val node = builder.ruleSet("Check accommodation", firstRule, secondRule, rulesAreMutuallyExclusive = true)
      .onPass(outcome)
      .onFail(outcome)
      .build()

    assertThat(node.ruleSet.getRules()).containsExactly(firstRule, secondRule)
    assertThat(node.ruleSet.rulesAreMutuallyExclusive).isTrue()
  }

  @Test
  fun `named outcomes expose graph labels`() {
    assertThat(builder.confirmed().name).isEqualTo("Current status")
    assertThat(builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE).name)
      .isEqualTo("Not eligible")
    assertThat(builder.outcome(DtrEligibilityTreeStatus.NOT_REQUIRED).name)
      .isEqualTo("Not required")
    assertThat(builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED).name)
      .isEqualTo("Placement booked")
  }

  @Test
  fun `outcome creates FixedOutcomeNode with the given status, a tree-scoped key and the given url`() {
    val result = builder.outcome(CrsEligibilityTreeStatus.SUBMITTED, "https://example.com/crs")

    assertThat(result).isInstanceOf(FixedOutcomeNode::class.java)
    assertThat(result.status).isEqualTo(CrsEligibilityTreeStatus.SUBMITTED)
    assertThat(result.key).isEqualTo("CRS_SUBMITTED")
    val context = EvaluationContext<DomainData, EligibilityTreeResultStatus>(data = buildDomainData(), currentResult = null)
    assertThat(result.eval(context).url).isEqualTo("https://example.com/crs")
  }

  @Test
  fun `confirmed creates ConfirmedOutcomeNode`() {
    assertThat(builder.confirmed()).isInstanceOf(ConfirmedOutcomeNode::class.java)
  }
}
