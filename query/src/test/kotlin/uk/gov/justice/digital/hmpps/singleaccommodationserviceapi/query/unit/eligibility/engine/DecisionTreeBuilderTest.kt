package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.OutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNodeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class DecisionTreeBuilderTest {
  private val engine: RulesEngine = mockk()

  @Test
  fun `ruleSet creates and returns RuleSetNodeBuilder`() {
    val ruleSet: RuleSet = mockk()
    every { ruleSet.name } returns "TestRuleSet"
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())

    val result = builder.ruleSet(ruleSet)

    assertThat(result).isInstanceOf(RuleSetNodeBuilder::class.java)
  }

  @Test
  fun `inline ruleSet preserves its name and ordered rules`() {
    val firstRule: Rule = mockk()
    val secondRule: Rule = mockk()
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine)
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
    val firstRule: Rule = mockk()
    val secondRule: Rule = mockk()
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine)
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
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())

    assertThat(builder.confirmed().name).isEqualTo("Current status")
    assertThat(builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE).name)
      .isEqualTo("Not eligible")
    assertThat(builder.outcome(DtrEligibilityTreeStatus.NOT_REQUIRED).name)
      .isEqualTo("Not required")
    assertThat(builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED).name)
      .isEqualTo("Placement booked")
  }

  @Test
  fun `outcome creates OutcomeNode with fixed ServiceResult`() {
    val expectedResult =
      buildEligibilityTreeResult(
        serviceStatus = CrsEligibilityTreeStatus.SUBMITTED,
        url = "https://example.com/crs",
      )
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())

    val result = builder.outcome(CrsEligibilityTreeStatus.SUBMITTED, "https://example.com/crs")

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    // Verify it returns the fixed result
    val evaluationContext =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult).isEqualTo(expectedResult)
  }

  @Test
  fun `confirmed creates OutcomeNode returning current context ServiceResult`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val currentResult =
      buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.PLACEMENT_BOOKED,
      )
    val evaluationContext =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = currentResult,
      )

    val result = builder.confirmed()

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult).isEqualTo(currentResult)
  }

  @Test
  fun `confirmed returns different ServiceResult when context changes`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val initialResult = buildEligibilityTreeResult()
    val updatedResult = buildEligibilityTreeResult(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)
    val initialContext =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = initialResult,
      )
    val updatedContext =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = updatedResult,
      )

    val confirmedNode = builder.confirmed()

    assertThat(confirmedNode.eval(initialContext)).isEqualTo(initialResult)
    assertThat(confirmedNode.eval(updatedContext)).isEqualTo(updatedResult)
  }

  @Test
  fun `confirmed preserves failureReasons when status is NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val failureReasons = listOf(FailureReason.IS_SETTLED)
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        Cas1EligibilityTreeStatus.NOT_ELIGIBLE,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `confirmed strips failureReasons when status is not NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        Cas1EligibilityTreeStatus.NOT_STARTED,
        failureReasons = listOf(FailureReason.IS_SETTLED),
      ),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_STARTED)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `outcome creates OutcomeNode with the given status when status has failure reasons`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())

    val result = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    val evaluationContext =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
  }

  @Test
  fun `outcome returns same result regardless of context status when status has failure reasons`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val context1 =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED),
      )
    val context2 =
      EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(Cas1EligibilityTreeStatus.SUBMITTED),
      )

    val failureOutcomeNode = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val result1 = failureOutcomeNode.eval(context1)
    val result2 = failureOutcomeNode.eval(context2)

    assertThat(result1).isEqualTo(result2)
    assertThat(result1.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
  }

  @Test
  fun `outcome carries failureReasons from current context when status has failure reasons`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val failureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `outcome does not carry failureReasons from current context when status has no failure reasons`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        serviceStatus = Cas1EligibilityTreeStatus.NOT_ELIGIBLE,
        failureReasons = listOf(FailureReason.IS_SETTLED),
      ),
    )

    val result = builder.outcome(Cas1EligibilityTreeStatus.NOT_STARTED).eval(context)

    assertThat(result.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_STARTED)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `confirmed throws a clear error when currentResult has not been set`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = null,
    )

    assertThatIllegalArgumentException()
      .isThrownBy { builder.confirmed().eval(context) }
      .withMessageContaining("confirmed()")
  }

  @Test
  fun `outcome defaults to no failureReasons when currentResult has not been set`() {
    val builder = DecisionTreeBuilder<EligibilityTreeResultStatus>(engine, buildEligibilityTreeInfo())
    val context = EvaluationContext<EligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = null,
    )

    val result = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEmpty()
  }
}
