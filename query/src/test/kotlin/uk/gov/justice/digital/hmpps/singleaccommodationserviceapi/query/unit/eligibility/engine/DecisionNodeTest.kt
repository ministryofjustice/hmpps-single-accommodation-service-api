package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.OutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class DecisionNodeTest {

  @Nested
  inner class OutcomeNodeTests {
    @Test
    fun `OutcomeNode returns correct ServiceResult from outcome function`() {
      val expectedResult =
        buildEligibilityTreeResult(
          serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED,
        )
      val outcomeNode = OutcomeNode<LegacyEligibilityTreeResultStatus> { _ -> expectedResult }
      val context =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(),
        )

      val result = outcomeNode.eval(context)

      assertThat(result).isEqualTo(expectedResult)
    }

    @Test
    fun `OutcomeNode handles context-based outcome function`() {
      val context =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult =
          buildEligibilityTreeResult(
            serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED,
          ),
        )
      val outcomeNode = OutcomeNode<LegacyEligibilityTreeResultStatus> { context -> context.currentResult!! }

      val result = outcomeNode.eval(context)

      assertThat(result).isEqualTo(context.currentResult)
    }

    @Test
    fun `OutcomeNode can transform context to different ServiceResult`() {
      val context =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(),
        )
      val outcomeNode = OutcomeNode<LegacyEligibilityTreeResultStatus> { _ ->
        buildEligibilityTreeResult(
          serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED,
        )
      }

      val result = outcomeNode.eval(context)

      assertThat(result.serviceStatus).isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED)
    }
  }

  @Nested
  inner class RuleSetNodeTests {
    @Test
    fun `RuleSetNode on PASS executes ruleset and evaluates onPass node with unchanged context`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailContextUpdater: ContextUpdater<LegacyEligibilityTreeResultStatus> = mockk()

      val initialContext =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
        )
      val expectedResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED)

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.PASS, emptyList())
      every { onPassNode.eval(initialContext) } returns expectedResult

      val ruleSetNode =
        RuleSetNode<LegacyEligibilityTreeResultStatus>(
          ruleSet = ruleSet,
          engine = engine,
          onPass = onPassNode,
          onPassContextUpdater = null,
          onFail = onFailNode,
          onFailContextUpdater = onFailContextUpdater,
          ruleSetName = "Test RuleSet",
        )

      val result = ruleSetNode.eval(initialContext)

      assertThat(result).isEqualTo(expectedResult)
      verify { engine.execute(ruleSet, initialContext.data) }
      verify { onPassNode.eval(initialContext) }
      verify(exactly = 0) { onFailContextUpdater.update(any(), any()) }
      verify(exactly = 0) { onFailNode.eval(any()) }
    }

    @Test
    fun `RuleSetNode on FAIL without context updater passes context through with failure reasons`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val failureReasons = listOf(FailureReason.SUITABLE_CAS3_APPLICATION)
      val initialContext = EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = null,
      )
      val expectedResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.PA_NOT_ELIGIBLE)
      val contextSlot = slot<EvaluationContext<LegacyEligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.FAIL, failureReasons)
      every { onFailNode.eval(capture(contextSlot)) } returns expectedResult

      val result = RuleSetNode<LegacyEligibilityTreeResultStatus>(
        ruleSetName = "Test RuleSet",
        ruleSet = ruleSet,
        engine = engine,
        onPass = mockk(),
        onPassContextUpdater = null,
        onFail = onFailNode,
        onFailContextUpdater = null,
      ).eval(initialContext)

      assertThat(result).isEqualTo(expectedResult)
      assertThat(contextSlot.captured.currentResult).isNull()
      assertThat(contextSlot.captured.failureReasons).isEqualTo(failureReasons)
    }

    @Test
    fun `RuleSetNode on FAIL executes ruleset, updates context, and evaluates onFail node`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val contextUpdater: ContextUpdater<LegacyEligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()

      val initialContext =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
        )
      val updatedContext =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = initialContext.data,
          currentResult = buildEligibilityTreeResult(),
        )
      val expectedResult = buildEligibilityTreeResult()

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { contextUpdater.update(initialContext, emptyList()) } returns updatedContext
      every { onFailNode.eval(updatedContext) } returns expectedResult

      val ruleSetNode =
        RuleSetNode<LegacyEligibilityTreeResultStatus>(
          ruleSet = ruleSet,
          engine = engine,
          onPass = onPassNode,
          onPassContextUpdater = null,
          onFail = onFailNode,
          onFailContextUpdater = contextUpdater,
          ruleSetName = "Test RuleSet",
        )

      val result = ruleSetNode.eval(initialContext)

      assertThat(result).isEqualTo(expectedResult)
      verify { engine.execute(ruleSet, initialContext.data) }
      verify { contextUpdater.update(initialContext, emptyList()) }
      verify { onFailNode.eval(updatedContext) }
      verify(exactly = 0) { onPassNode.eval(any()) }
    }

    @Test
    fun `RuleSetNode passes correct parameters to RulesEngine execute`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val contextUpdater: ContextUpdater<LegacyEligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()

      val domainData = buildDomainData()
      val context =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = domainData,
          currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
        )

      every { engine.execute(any(), any()) } returns RuleSetResult(RuleSetStatus.PASS, emptyList())
      every { onPassNode.eval(any()) } returns
        buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED)

      val ruleSetNode =
        RuleSetNode<LegacyEligibilityTreeResultStatus>(
          ruleSet = ruleSet,
          engine = engine,
          onPass = onPassNode,
          onPassContextUpdater = null,
          onFail = onFailNode,
          onFailContextUpdater = contextUpdater,
          ruleSetName = "Test RuleSet",
        )

      ruleSetNode.eval(context)

      verify { engine.execute(ruleSet, domainData) }
    }

    @Test
    fun `RuleSetNode passes correct parameters to ContextUpdater on FAIL`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val contextUpdater: ContextUpdater<LegacyEligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()

      val context =
        EvaluationContext<LegacyEligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
        )
      val updatedContext = EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = context.data,
        currentResult = buildEligibilityTreeResult(),
      )

      every { engine.execute(any(), any()) } returns RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { contextUpdater.update(context, emptyList()) } returns updatedContext
      every { onFailNode.eval(any()) } returns buildEligibilityTreeResult()

      val ruleSetNode =
        RuleSetNode<LegacyEligibilityTreeResultStatus>(
          ruleSet = ruleSet,
          engine = engine,
          onPass = onPassNode,
          onPassContextUpdater = null,
          onFail = onFailNode,
          onFailContextUpdater = contextUpdater,
          ruleSetName = "Test RuleSet",
        )

      ruleSetNode.eval(context)

      verify { contextUpdater.update(context, emptyList()) }
    }

    @Test
    fun `RuleSetNode on FAIL threads non-empty failure reasons through to onFail context`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val contextUpdater = object : ContextUpdater<LegacyEligibilityTreeResultStatus>() {
        override val propagatesFailureReasons = true
        override fun toServiceResult(
          context: EvaluationContext<LegacyEligibilityTreeResultStatus>,
        ): EligibilityTreeResult<LegacyEligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE,
        )
      }

      val initialContext = EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
      )
      val ruleFailureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
      val capturedContext = slot<EvaluationContext<LegacyEligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns
        RuleSetResult(RuleSetStatus.FAIL, ruleFailureReasons)
      every { onFailNode.eval(capture(capturedContext)) } returns
        buildEligibilityTreeResult()

      val ruleSetNode = RuleSetNode<LegacyEligibilityTreeResultStatus>(
        ruleSet = ruleSet,
        engine = engine,
        onPass = onPassNode,
        onPassContextUpdater = null,
        onFail = onFailNode,
        onFailContextUpdater = contextUpdater,
        ruleSetName = "Test RuleSet",
      )

      ruleSetNode.eval(initialContext)

      assertThat(capturedContext.captured.currentResult!!.serviceStatus)
        .isEqualTo(LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE)
      assertThat(capturedContext.captured.currentResult!!.failureReasons)
        .containsExactly(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
    }

    @Test
    fun `RuleSetNode on FAIL falls back to contextUpdater failure reasons when rules supply none`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onPassNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<LegacyEligibilityTreeResultStatus> = mockk()
      val contextUpdater = object : ContextUpdater<LegacyEligibilityTreeResultStatus>() {
        override fun toServiceResult(
          context: EvaluationContext<LegacyEligibilityTreeResultStatus>,
        ): EligibilityTreeResult<LegacyEligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = LegacyEligibilityTreeResultStatus.CAS1_NOT_ELIGIBLE,
          failureReasons = listOf(FailureReason.IS_SETTLED),
        )
      }

      val initialContext = EvaluationContext<LegacyEligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(LegacyEligibilityTreeResultStatus.CAS1_PLACEMENT_BOOKED),
      )
      val capturedContext = slot<EvaluationContext<LegacyEligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns
        RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { onFailNode.eval(capture(capturedContext)) } returns
        buildEligibilityTreeResult()

      val ruleSetNode = RuleSetNode<LegacyEligibilityTreeResultStatus>(
        ruleSet = ruleSet,
        engine = engine,
        onPass = onPassNode,
        onPassContextUpdater = null,
        onFail = onFailNode,
        onFailContextUpdater = contextUpdater,
        ruleSetName = "Test RuleSet",
      )

      ruleSetNode.eval(initialContext)

      assertThat(capturedContext.captured.currentResult!!.failureReasons)
        .containsExactly(FailureReason.IS_SETTLED)
    }
  }
}
