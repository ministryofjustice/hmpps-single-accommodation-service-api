package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.OutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNodeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildServiceResultV2

class DecisionTreeBuilderTest {
  private val engine: RulesEngine = mockk()

  @Test
  fun `ruleSet creates and returns RuleSetNodeBuilder`() {
    val ruleSet: RuleSet = mockk()
    every { ruleSet.name } returns "TestRuleSet"
    val builder = DecisionTreeBuilder(engine)

    val result = builder.ruleSet(ruleSet)

    assertThat(result).isInstanceOf(RuleSetNodeBuilder::class.java)
  }

  @Test
  fun `named outcomes expose graph labels`() {
    val builder = DecisionTreeBuilder(engine)
    val expectedResult = buildServiceResultV2(serviceStatus = ServiceStatusV2.CAS1_PLACEMENT_BOOKED)

    assertThat(builder.confirmed().name).isEqualTo("Current status")
    assertThat(builder.notEligible(ServiceStatusV2.CAS1_NOT_ELIGIBLE).name).isEqualTo("Not eligible")
    assertThat(builder.notRequired(ServiceStatusV2.DTR_NOT_REQUIRED).name).isEqualTo("Not required")
    assertThat(builder.outcome(expectedResult).name).isEqualTo("Placement booked")
  }

  @Test
  fun `outcome creates OutcomeNode with fixed ServiceResult`() {
    val expectedResult =
      buildServiceResultV2(
        serviceStatus = ServiceStatusV2.CAS1_PLACEMENT_BOOKED,
      )
    val builder = DecisionTreeBuilder(engine)

    val result = builder.outcome(expectedResult)

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    // Verify it returns the fixed result
    val evaluationContext =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult).isEqualTo(expectedResult)
  }

  @Test
  fun `confirmed creates OutcomeNode returning current context ServiceResult`() {
    val builder = DecisionTreeBuilder(engine)
    val currentResult =
      buildServiceResultV2(
        serviceStatus = ServiceStatusV2.CAS1_PLACEMENT_BOOKED,
      )
    val evaluationContext =
      EvaluationContext(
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
    val builder = DecisionTreeBuilder(engine)
    val initialResult = buildServiceResultV2()
    val updatedResult = buildServiceResultV2(ServiceStatusV2.CAS1_PLACEMENT_BOOKED)
    val initialContext =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = initialResult,
      )
    val updatedContext =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = updatedResult,
      )

    val confirmedNode = builder.confirmed()

    assertThat(confirmedNode.eval(initialContext)).isEqualTo(initialResult)
    assertThat(confirmedNode.eval(updatedContext)).isEqualTo(updatedResult)
  }

  @Test
  fun `confirmed preserves failureReasons when status is NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder(engine)
    val failureReasons = listOf(FailureReason.IS_SETTLED)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_NOT_ELIGIBLE, failureReasons = failureReasons),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `confirmed strips failureReasons when status is not NOT_ELIGIBLE`() {
    val builder = DecisionTreeBuilder(engine)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = buildServiceResultV2(
        ServiceStatusV2.CAS1_NOT_STARTED,
        failureReasons = listOf(FailureReason.IS_SETTLED),
      ),
    )

    val result = builder.confirmed().eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_STARTED)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `notEligible creates OutcomeNode with NOT_ELIGIBLE status`() {
    val builder = DecisionTreeBuilder(engine)

    val result = builder.notEligible(ServiceStatusV2.CAS1_NOT_ELIGIBLE)

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    val evaluationContext =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_PLACEMENT_BOOKED),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_ELIGIBLE)
  }

  @Test
  fun `notEligible always returns same result regardless of context`() {
    val builder = DecisionTreeBuilder(engine)
    val context1 =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_PLACEMENT_BOOKED),
      )
    val context2 =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_SUBMITTED),
      )

    val notEligibleNode = builder.notEligible(ServiceStatusV2.CAS1_NOT_ELIGIBLE)

    val result1 = notEligibleNode.eval(context1)
    val result2 = notEligibleNode.eval(context2)

    assertThat(result1).isEqualTo(result2)
    assertThat(result1.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_ELIGIBLE)
  }

  @Test
  fun `notEligible carries failureReasons from current context`() {
    val builder = DecisionTreeBuilder(engine)
    val failureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = buildServiceResultV2(
        serviceStatus = ServiceStatusV2.CAS1_NOT_STARTED,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.notEligible(ServiceStatusV2.CAS1_NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `notRequired creates OutcomeNode with NOT_REQUIRED status`() {
    val builder = DecisionTreeBuilder(engine)

    val result = builder.notRequired(ServiceStatusV2.DTR_NOT_REQUIRED)

    assertThat(result).isInstanceOf(OutcomeNode::class.java)
    val evaluationContext =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_PLACEMENT_BOOKED),
      )
    val actualResult = result.eval(evaluationContext)
    assertThat(actualResult.serviceStatus).isEqualTo(ServiceStatusV2.DTR_NOT_REQUIRED)
  }

  @Test
  fun `notRequired always returns same result regardless of context`() {
    val builder = DecisionTreeBuilder(engine)
    val context1 =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_PLACEMENT_BOOKED),
      )
    val context2 =
      EvaluationContext(
        data = buildDomainData(),
        currentResult = buildServiceResultV2(ServiceStatusV2.CAS1_SUBMITTED),
      )

    val notRequiredNode = builder.notRequired(ServiceStatusV2.DTR_NOT_REQUIRED)

    val result1 = notRequiredNode.eval(context1)
    val result2 = notRequiredNode.eval(context2)

    assertThat(result1).isEqualTo(result2)
    assertThat(result1.serviceStatus).isEqualTo(ServiceStatusV2.DTR_NOT_REQUIRED)
  }

  @Test
  fun `notRequired carries failureReasons from current context`() {
    val builder = DecisionTreeBuilder(engine)
    val failureReasons = listOf(FailureReason.HAS_NEXT_ACCOMMODATION)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = buildServiceResultV2(
        serviceStatus = ServiceStatusV2.DTR_NOT_REQUIRED,
        failureReasons = failureReasons,
      ),
    )

    val result = builder.notRequired(ServiceStatusV2.DTR_NOT_REQUIRED).eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.DTR_NOT_REQUIRED)
    assertThat(result.failureReasons).isEqualTo(failureReasons)
  }

  @Test
  fun `confirmed throws a clear error when currentResult has not been set`() {
    val builder = DecisionTreeBuilder(engine)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = null,
    )

    assertThatIllegalArgumentException()
      .isThrownBy { builder.confirmed().eval(context) }
      .withMessageContaining("confirmed()")
  }

  @Test
  fun `notEligible defaults to no failureReasons when currentResult has not been set`() {
    val builder = DecisionTreeBuilder(engine)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = null,
    )

    val result = builder.notEligible(ServiceStatusV2.CAS1_NOT_ELIGIBLE).eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.CAS1_NOT_ELIGIBLE)
    assertThat(result.failureReasons).isEmpty()
  }

  @Test
  fun `notRequired defaults to no failureReasons when currentResult has not been set`() {
    val builder = DecisionTreeBuilder(engine)
    val context = EvaluationContext(
      data = buildDomainData(),
      currentResult = null,
    )

    val result = builder.notRequired(ServiceStatusV2.DTR_NOT_REQUIRED).eval(context)

    assertThat(result.serviceStatus).isEqualTo(ServiceStatusV2.DTR_NOT_REQUIRED)
    assertThat(result.failureReasons).isEmpty()
  }
}
