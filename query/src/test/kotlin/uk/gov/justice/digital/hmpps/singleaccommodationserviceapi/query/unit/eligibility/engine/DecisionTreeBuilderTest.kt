package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.OutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNodeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class DecisionTreeBuilderTest {
  private val engine: RulesEngine = mockk()

  @Test
  fun `ruleSet creates and returns RuleSetNodeBuilder`() {
    val ruleSet: RuleSet = mockk()
    every { ruleSet.name } returns "TestRuleSet"
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)

    val result = builder.ruleSet(ruleSet)

    assertThat(result).isInstanceOf(RuleSetNodeBuilder::class.java)
  }

  @Test
  fun `named outcomes expose graph labels`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)

    assertThat(builder.confirmed().name).isEqualTo("Current status")
    assertThat(builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE).name)
      .isEqualTo("Not eligible")
    assertThat(builder.outcome(LegacyEligibilityTreeResultStatus.DTR_NOT_REQUIRED).name)
      .isEqualTo("Not required")
    assertThat(builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED).name)
      .isEqualTo("Placement booked")
  }

  @Test
  fun `outcome creates OutcomeNode with fixed ServiceResult`() {
    val expectedResult =
      buildEligibilityTreeResult(
        serviceStatus = LegacyEligibilityTreeResultStatus.CRS_SUBMITTED,
        url = "https://example.com/crs",
      )
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)

    val result = builder.outcome(LegacyEligibilityTreeResultStatus.CRS_SUBMITTED, "https://example.com/crs")

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    // Verify it returns the fixed result
    val evaluationContext =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult).isEqualTo(expectedResult)
  }

  @Test
  fun `confirmed creates OutcomeNode returning current context ServiceResult`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val currentResult =
      buildEligibilityTreeResult(
        serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED,
      )
    val evaluationContext =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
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
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val initialResult = buildEligibilityTreeResult()
    val updatedResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED)
    val initialContext =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = initialResult,
      )
    val updatedContext =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = updatedResult,
      )

    val confirmedNode = builder.confirmed()

    assertThat(confirmedNode.eval(initialContext)).isEqualTo(initialResult)
    assertThat(confirmedNode.eval(updatedContext)).isEqualTo(updatedResult)
  }

  @Test
  fun `confirmed preserves failureReasons when status is NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val failureReasons = listOf(FailureReason.IS_SETTLED)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `confirmed strips failureReasons when status is not NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        LegacyEligibilityTreeResultStatus.CAS1_NOT_STARTED,
        failureReasons = listOf(FailureReason.IS_SETTLED),
      ),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_STARTED)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `outcome creates OutcomeNode with the given status when status has failure reasons`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)

    val result = builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    val evaluationContext =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
  }

  @Test
  fun `outcome returns same result regardless of context status when status has failure reasons`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val context1 =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
      )
    val context2 =
      EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_SUBMITTED),
      )

    val failureOutcomeNode = builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)

    val result1 = failureOutcomeNode.eval(context1)
    val result2 = failureOutcomeNode.eval(context2)

    assertThat(result1).isEqualTo(result2)
    assertThat(result1.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
  }

  @Test
  fun `outcome carries failureReasons from current context when status has failure reasons`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val failureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_NOT_STARTED,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `outcome does not carry failureReasons from current context when status has no failure reasons`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = buildEligibilityTreeResult(
        serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE,
        failureReasons = listOf(FailureReason.IS_SETTLED),
      ),
    )

    val result = builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_STARTED).eval(context)

    assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_STARTED)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `confirmed throws a clear error when currentResult has not been set`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = null,
    )

    assertThatIllegalArgumentException()
      .isThrownBy { builder.confirmed().eval(context) }
      .withMessageContaining("confirmed()")
  }

  @Test
  fun `outcome defaults to no failureReasons when currentResult has not been set`() {
    val builder = DecisionTreeBuilder<LegacyEligibilityTreeResultStatus>(engine)
    val context = EvaluationContext<LegacyEligibilityTreeResultStatus>(
      data = buildDomainData(),
      currentResult = null,
    )

    val result = builder.outcome(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEmpty()
  }
}
