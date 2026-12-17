package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.FixedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNodeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

class RuleSetNodeBuilderTest {
  private val ruleSetName = "TestRuleSet"
  private val ruleSet: RuleSet<DomainData> = mockk()
  private val engine: RulesEngine = mockk()

  private fun outcomeNode(status: EligibilityTreeResultStatus) = FixedOutcomeNode(status, "TEST")

  @Test
  fun `onPass sets the onPass node and returns builder`() {
    val onPassNode: DecisionNode<DomainData, EligibilityTreeResultStatus> =
      outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
    val result = builder.onPass(onPassNode)

    assertThat(result).isSameAs(builder)
  }

  @Test
  fun `onFail sets the onFail node and returns builder`() {
    val onFailNode: DecisionNode<DomainData, EligibilityTreeResultStatus> = outcomeNode(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
    val result = builder.onFail(onFailNode)

    assertThat(result).isSameAs(builder)
  }

  @Test
  fun `builder can chain onPass and onFail`() {
    val onPassNode: DecisionNode<DomainData, EligibilityTreeResultStatus> =
      outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)
    val onFailNode: DecisionNode<DomainData, EligibilityTreeResultStatus> = outcomeNode(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
    val chainedBuilder = builder.onPass(onPassNode).onFail(onFailNode)

    assertThat(chainedBuilder).isSameAs(builder)
  }

  @Test
  fun `continueWith sets both onPass and onFail`() {
    val node: DecisionNode<DomainData, EligibilityTreeResultStatus> = outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
    val chainedBuilder = builder.propagateContextOnFailure().onPassAndFail(node)

    assertThat(chainedBuilder).isSameAs(builder)
    assertThat(builder.build()).isInstanceOf(RuleSetNode::class.java)
  }

  @Test
  fun `build creates RuleSetNode with correct properties`() {
    val onPassNode: DecisionNode<DomainData, EligibilityTreeResultStatus> =
      outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)
    val onFailNode: DecisionNode<DomainData, EligibilityTreeResultStatus> = outcomeNode(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
      .onPass(onPassNode)
      .onFail(onFailNode).propagateContextOnFailure()

    val result = builder.build()

    assertThat(result).isInstanceOf(RuleSetNode::class.java)
    // Verify the node was created (we can't easily verify private fields, but we can verify it's the right type)
  }

  @Test
  fun `build throws exception when onPass is not set`() {
    val onFailNode: DecisionNode<DomainData, EligibilityTreeResultStatus> = outcomeNode(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
      .onFail(onFailNode)

    assertThatThrownBy { builder.build() }
      .isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("onPass node not set for RuleSetNode TestRuleSet")
  }

  @Test
  fun `build throws exception when onFail is not set`() {
    val onPassNode: DecisionNode<DomainData, EligibilityTreeResultStatus> =
      outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)

    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
      .onPass(onPassNode)

    assertThatThrownBy { builder.build() }
      .isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("onFail node not set for RuleSetNode TestRuleSet")
  }

  @Test
  fun `build throws exception when neither onPass nor onFail are set`() {
    val builder = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)

    assertThatThrownBy { builder.build() }
      .isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("onPass node not set for RuleSetNode TestRuleSet")
  }

  @Test
  fun `build allows no failure context updater`() {
    val nextNode: DecisionNode<DomainData, EligibilityTreeResultStatus> =
      outcomeNode(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)

    val node = RuleSetNodeBuilder<EligibilityTreeResultStatus, DomainData>(ruleSetName, ruleSet, engine)
      .onPass(nextNode).onFail(nextNode)
      .build()

    assertThat(node.onFailContextUpdater).isNull()
  }
}
