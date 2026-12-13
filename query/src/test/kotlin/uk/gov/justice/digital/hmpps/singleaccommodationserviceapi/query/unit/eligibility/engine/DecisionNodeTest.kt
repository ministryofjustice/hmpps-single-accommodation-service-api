package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1ApplicationTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PaEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ConfirmedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.FixedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.SubtreeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class DecisionNodeTest {

  private fun context(
    currentResult: EligibilityTreeResult<EligibilityTreeResultStatus>?,
    failureReasons: List<FailureReason> = emptyList(),
  ) = EvaluationContext(data = buildDomainData(), currentResult = currentResult, failureReasons = failureReasons)

  @Nested
  inner class FixedOutcomeNodeTests {
    private fun fixedOutcome(status: EligibilityTreeResultStatus, url: String? = null) = FixedOutcomeNode(
      status = status,
      treeId = "TEST",
      url = url,
    )

    @Test
    fun `returns its status and url regardless of the current result`() {
      val node = fixedOutcome(CrsEligibilityTreeStatus.SUBMITTED, "https://example.com/crs")

      val results = listOf(
        node.eval(context(buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED))),
        node.eval(context(buildEligibilityTreeResult(Cas1ApplicationTreeStatus.SUBMITTED))),
        node.eval(context(currentResult = null)),
      )

      assertThat(results).allSatisfy {
        assertThat(it).isEqualTo(
          buildEligibilityTreeResult(CrsEligibilityTreeStatus.SUBMITTED, url = "https://example.com/crs"),
        )
      }
    }

    @Test
    fun `carries failureReasons from the current result when status has failure reasons`() {
      val failureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
      val context = context(
        currentResult = buildEligibilityTreeResult(
          Cas1ApplicationTreeStatus.NOT_STARTED,
          failureReasons = failureReasons,
        ),
        failureReasons = listOf(FailureReason.SUITABLE_CAS3_APPLICATION),
      )

      val result = fixedOutcome(Cas1ApplicationTreeStatus.NOT_ELIGIBLE).eval(context)

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
      assertThat(result.failureReasons).isEqualTo(failureReasons)
    }

    @Test
    fun `falls back to context failureReasons when there is no current result and status has failure reasons`() {
      val failureReasons = listOf(FailureReason.IS_SETTLED)
      val context = context(currentResult = null, failureReasons = failureReasons)

      val result = fixedOutcome(Cas1ApplicationTreeStatus.NOT_ELIGIBLE).eval(context)

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
      assertThat(result.failureReasons).isEqualTo(failureReasons)
    }

    @Test
    fun `has no failureReasons when status has failure reasons but none have been recorded`() {
      val result = fixedOutcome(Cas1ApplicationTreeStatus.NOT_ELIGIBLE).eval(context(currentResult = null))

      assertThat(result.failureReasons).isEmpty()
    }

    @Test
    fun `does not carry failureReasons when status has no failure reasons`() {
      val context = context(
        currentResult = buildEligibilityTreeResult(
          Cas1ApplicationTreeStatus.NOT_ELIGIBLE,
          failureReasons = listOf(FailureReason.IS_SETTLED),
        ),
        failureReasons = listOf(FailureReason.SUITABLE_CAS3_APPLICATION),
      )

      val result = fixedOutcome(Cas1ApplicationTreeStatus.NOT_STARTED).eval(context)

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_STARTED)
      assertThat(result.failureReasons).isEmpty()
    }
  }

  @Nested
  inner class ConfirmedOutcomeNodeTests {
    private val node = ConfirmedOutcomeNode<EligibilityTreeResultStatus>("TEST")

    @Test
    fun `returns the current result`() {
      val initialResult = buildEligibilityTreeResult()
      val updatedResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED)

      assertThat(node.eval(context(initialResult))).isEqualTo(initialResult)
      assertThat(node.eval(context(updatedResult))).isEqualTo(updatedResult)
    }

    @Test
    fun `preserves failureReasons when status has failure reasons`() {
      val failureReasons = listOf(FailureReason.IS_SETTLED)
      val context = context(
        buildEligibilityTreeResult(Cas1ApplicationTreeStatus.NOT_ELIGIBLE, failureReasons = failureReasons),
      )

      val result = node.eval(context)

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
      assertThat(result.failureReasons).isEqualTo(failureReasons)
    }

    @Test
    fun `strips failureReasons when status has no failure reasons`() {
      val context = context(
        buildEligibilityTreeResult(
          Cas1ApplicationTreeStatus.NOT_STARTED,
          failureReasons = listOf(FailureReason.IS_SETTLED),
        ),
      )

      val result = node.eval(context)

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_STARTED)
      assertThat(result.failureReasons).isEmpty()
    }

    @Test
    fun `throws a clear error when there is no current result`() {
      assertThatIllegalArgumentException()
        .isThrownBy { node.eval(context(currentResult = null)) }
        .withMessageContaining("confirmed()")
    }
  }

  @Nested
  inner class RuleSetNodeTests {
    @Test
    fun `RuleSetNode on PASS executes ruleset and evaluates onPass node with unchanged context`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailContextUpdater: ContextUpdater<EligibilityTreeResultStatus> = mockk()

      val initialContext =
        EvaluationContext<EligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
        )
      val expectedResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED)

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.PASS, emptyList())
      every { onPassNode.eval(initialContext) } returns expectedResult

      val ruleSetNode =
        RuleSetNode<EligibilityTreeResultStatus>(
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
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val failureReasons = listOf(FailureReason.SUITABLE_CAS3_APPLICATION)
      val initialContext = EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = null,
      )
      val expectedResult = buildEligibilityTreeResult(PaEligibilityTreeStatus.NOT_ELIGIBLE)
      val contextSlot = slot<EvaluationContext<EligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.FAIL, failureReasons)
      every { onFailNode.eval(capture(contextSlot)) } returns expectedResult

      val result = RuleSetNode<EligibilityTreeResultStatus>(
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
      val contextUpdater: ContextUpdater<EligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()

      val initialContext =
        EvaluationContext<EligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
        )
      val updatedContext =
        EvaluationContext<EligibilityTreeResultStatus>(
          data = initialContext.data,
          currentResult = buildEligibilityTreeResult(),
        )
      val expectedResult = buildEligibilityTreeResult()

      every { engine.execute(ruleSet, initialContext.data) } returns RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { contextUpdater.update(initialContext, emptyList()) } returns updatedContext
      every { onFailNode.eval(updatedContext) } returns expectedResult

      val ruleSetNode =
        RuleSetNode<EligibilityTreeResultStatus>(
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
      val contextUpdater: ContextUpdater<EligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()

      val domainData = buildDomainData()
      val context =
        EvaluationContext<EligibilityTreeResultStatus>(
          data = domainData,
          currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
        )

      every { engine.execute(any(), any()) } returns RuleSetResult(RuleSetStatus.PASS, emptyList())
      every { onPassNode.eval(any()) } returns
        buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED)

      val ruleSetNode =
        RuleSetNode<EligibilityTreeResultStatus>(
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
      val contextUpdater: ContextUpdater<EligibilityTreeResultStatus> = mockk()
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()

      val context =
        EvaluationContext<EligibilityTreeResultStatus>(
          data = buildDomainData(),
          currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
        )
      val updatedContext = EvaluationContext<EligibilityTreeResultStatus>(
        data = context.data,
        currentResult = buildEligibilityTreeResult(),
      )

      every { engine.execute(any(), any()) } returns RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { contextUpdater.update(context, emptyList()) } returns updatedContext
      every { onFailNode.eval(any()) } returns buildEligibilityTreeResult()

      val ruleSetNode =
        RuleSetNode<EligibilityTreeResultStatus>(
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
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val contextUpdater = object : ContextUpdater<EligibilityTreeResultStatus>() {
        override val propagatesFailureReasons = true
        override fun toServiceResult(
          context: EvaluationContext<EligibilityTreeResultStatus>,
        ): EligibilityTreeResult<EligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = Cas1ApplicationTreeStatus.NOT_ELIGIBLE,
        )
      }

      val initialContext = EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
      )
      val ruleFailureReasons = listOf(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
      val capturedContext = slot<EvaluationContext<EligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns
        RuleSetResult(RuleSetStatus.FAIL, ruleFailureReasons)
      every { onFailNode.eval(capture(capturedContext)) } returns
        buildEligibilityTreeResult()

      val ruleSetNode = RuleSetNode<EligibilityTreeResultStatus>(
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
        .isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
      assertThat(capturedContext.captured.currentResult!!.failureReasons)
        .containsExactly(FailureReason.IS_SETTLED, FailureReason.MALE_NOT_HIGH_RISK_TIER)
    }

    @Test
    fun `RuleSetNode on FAIL falls back to contextUpdater failure reasons when rules supply none`() {
      val ruleSet: RuleSet = mockk()
      val engine: RulesEngine = mockk()
      val onPassNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val onFailNode: DecisionNode<EligibilityTreeResultStatus> = mockk()
      val contextUpdater = object : ContextUpdater<EligibilityTreeResultStatus>() {
        override fun toServiceResult(
          context: EvaluationContext<EligibilityTreeResultStatus>,
        ): EligibilityTreeResult<EligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = Cas1ApplicationTreeStatus.NOT_ELIGIBLE,
          failureReasons = listOf(FailureReason.IS_SETTLED),
        )
      }

      val initialContext = EvaluationContext<EligibilityTreeResultStatus>(
        data = buildDomainData(),
        currentResult = buildEligibilityTreeResult(Cas1ApplicationTreeStatus.PLACEMENT_BOOKED),
      )
      val capturedContext = slot<EvaluationContext<EligibilityTreeResultStatus>>()

      every { engine.execute(ruleSet, initialContext.data) } returns
        RuleSetResult(RuleSetStatus.FAIL, emptyList())
      every { onFailNode.eval(capture(capturedContext)) } returns
        buildEligibilityTreeResult()

      val ruleSetNode = RuleSetNode<EligibilityTreeResultStatus>(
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

  @Nested
  inner class SubtreeNodeTests {
    private val engine: RulesEngine = mockk()
    private val ruleSet: RuleSet = mockk(relaxed = true)
    private val info = buildEligibilityTreeInfo(id = "SUBTREE")
    private val builder = DecisionTreeBuilder<Cas1ApplicationTreeStatus>(engine, info)

    private fun provider(subtreeStatus: Cas1EligibilityTreeStatus) = object :
      EligibilityTreeProvider<Cas1EligibilityTreeStatus> {
      private val subtreeBuilder = DecisionTreeBuilder<Cas1EligibilityTreeStatus>(engine, info)
      override val treeInfo = info
      override fun tree() = subtreeBuilder.outcome(subtreeStatus)
      override fun initialContext(data: DomainData) = EvaluationContext<Cas1EligibilityTreeStatus>(data, null)
    }

    private fun subtreeNode(subtreeStatus: Cas1EligibilityTreeStatus) = builder
      .subtree(provider(subtreeStatus))
      .on(Cas1EligibilityTreeStatus.ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_STARTED))
      .on(Cas1EligibilityTreeStatus.NOT_ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_ELIGIBLE))
      .build()

    private fun parentContext() = EvaluationContext<Cas1ApplicationTreeStatus>(
      data = buildDomainData(),
      currentResult = null,
    )

    @Test
    fun `continues with the branch matching the status returned by the subtree`() {
      assertThat(subtreeNode(Cas1EligibilityTreeStatus.ELIGIBLE).eval(parentContext()).serviceStatus)
        .isEqualTo(Cas1ApplicationTreeStatus.NOT_STARTED)
      assertThat(subtreeNode(Cas1EligibilityTreeStatus.NOT_ELIGIBLE).eval(parentContext()).serviceStatus)
        .isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
    }

    @Test
    fun `supports any number of statuses`() {
      val node = SubtreeNode(
        provider = provider(Cas1EligibilityTreeStatus.ELIGIBLE),
        branches = mapOf(
          Cas1EligibilityTreeStatus.ELIGIBLE to builder.outcome(Cas1ApplicationTreeStatus.UPCOMING),
        ),
      )

      assertThat(node.branches).hasSize(1)
    }

    @Test
    fun `passes the failure reasons of a failing subtree to the next node`() {
      val subtreeBuilder = DecisionTreeBuilder<Cas1EligibilityTreeStatus>(engine, info)
      val subtree = subtreeBuilder.ruleSet(ruleSet)
        .onPass(subtreeBuilder.outcome(Cas1EligibilityTreeStatus.ELIGIBLE))
        .onFail(subtreeBuilder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE))
        .build()
      val subtreeProvider = object : EligibilityTreeProvider<Cas1EligibilityTreeStatus> {
        override val treeInfo = info
        override fun tree() = subtree
        override fun initialContext(
          data: DomainData,
        ) = EvaluationContext<Cas1EligibilityTreeStatus>(data = data, currentResult = null)
      }
      every { engine.execute(ruleSet, any()) } returns
        RuleSetResult(RuleSetStatus.FAIL, listOf(FailureReason.IS_SETTLED))
      val node = builder
        .subtree(subtreeProvider)
        .on(Cas1EligibilityTreeStatus.ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_STARTED))
        .on(Cas1EligibilityTreeStatus.NOT_ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_ELIGIBLE))
        .build()

      val result = node.eval(parentContext())

      assertThat(result.serviceStatus).isEqualTo(Cas1ApplicationTreeStatus.NOT_ELIGIBLE)
      assertThat(result.failureReasons).containsExactly(FailureReason.IS_SETTLED)
    }

    @Test
    fun `builder rejects a subtree with an unhandled status`() {
      assertThatIllegalArgumentException().isThrownBy {
        builder
          .subtree(provider(Cas1EligibilityTreeStatus.ELIGIBLE))
          .on(Cas1EligibilityTreeStatus.ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_STARTED))
          .build()
      }.withMessageContaining("NOT_ELIGIBLE")
    }

    @Test
    fun `builder rejects a status with two branches`() {
      assertThatIllegalArgumentException().isThrownBy {
        builder
          .subtree(provider(Cas1EligibilityTreeStatus.ELIGIBLE))
          .on(Cas1EligibilityTreeStatus.ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.NOT_STARTED))
          .on(Cas1EligibilityTreeStatus.ELIGIBLE, builder.outcome(Cas1ApplicationTreeStatus.UPCOMING))
      }
    }
  }
}
