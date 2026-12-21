package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeInfo

class SubtreeNodeTest {
  private val builder = DecisionTreeBuilder<String, Cas2TreeStatus>(mockk(), buildEligibilityTreeInfo(id = "parent"))
  private val child: DecisionNode<Int, Cas2EligibilityTreeStatus> = mockk()
  private val provider = object : EligibilityTreeProvider<Int, Cas2EligibilityTreeStatus> {
    override val treeInfo = buildEligibilityTreeInfo(id = "child")
    override fun tree() = child
    override fun initialContext(data: Int) = EvaluationContext<Int, Cas2EligibilityTreeStatus>(data, currentResult = null)
  }
  private val context = EvaluationContext(
    data = "parent input",
    currentResult = EligibilityTreeResult(Cas2TreeStatus.NOT_STARTED, url = "https://example.com/start"),
    failureReasons = listOf(FailureReason.IN_PRISON_NO_RELEASE_DATE),
  )
  private val branchContext = slot<EvaluationContext<String, Cas2TreeStatus>>()
  private val eligible: DecisionNode<String, Cas2TreeStatus> = mockk()
  private val notEligible: DecisionNode<String, Cas2TreeStatus> = mockk()
  private val subtree = builder.subtree(provider, String::length)
    .on(Cas2EligibilityTreeStatus.ELIGIBLE, eligible)
    .on(Cas2EligibilityTreeStatus.NOT_ELIGIBLE, notEligible)
    .build()

  @BeforeEach
  fun setUp() {
    every { eligible.eval(capture(branchContext)) } answers { builder.confirmed().eval(firstArg()) }
    every { notEligible.eval(capture(branchContext)) } answers { builder.outcome(Cas2TreeStatus.NOT_ELIGIBLE).eval(firstArg()) }
  }

  @Test
  fun `maps the parent input into a fresh child context`() {
    childReturns(Cas2EligibilityTreeStatus.ELIGIBLE)

    subtree.eval(context)

    verify(exactly = 1) { child.eval(EvaluationContext(12, currentResult = null)) }
  }

  @Test
  fun `replaces parent failure reasons with the child failure reasons`() {
    val reasons = listOf(FailureReason.INVALID_TIER, FailureReason.IN_COMMUNITY)
    childReturns(Cas2EligibilityTreeStatus.NOT_ELIGIBLE, reasons)

    val result = subtree.eval(context)

    assertThat(branchContext.captured.failureReasons).containsExactlyElementsOf(reasons)
    assertThat(result.failureReasons).containsExactlyElementsOf(reasons)
  }

  @Test
  fun `preserves parent failure reasons when the child status has none`() {
    childReturns(Cas2EligibilityTreeStatus.ELIGIBLE)

    subtree.eval(context)

    assertThat(branchContext.captured).isSameAs(context)
  }

  @ParameterizedTest
  @CsvSource("ELIGIBLE, NOT_STARTED", "NOT_ELIGIBLE, NOT_ELIGIBLE")
  fun `resumes the matching branch with the original parent input`(
    childStatus: Cas2EligibilityTreeStatus,
    expectedParentStatus: Cas2TreeStatus,
  ) {
    childReturns(childStatus)

    val result = subtree.eval(context)

    assertThat(branchContext.captured.data).isEqualTo(context.data)
    assertThat(result.serviceStatus).isEqualTo(expectedParentStatus)
  }

  private fun childReturns(status: Cas2EligibilityTreeStatus, failureReasons: List<FailureReason> = emptyList()) {
    every { child.eval(any()) } returns EligibilityTreeResult(status, failureReasons = failureReasons)
  }
}
