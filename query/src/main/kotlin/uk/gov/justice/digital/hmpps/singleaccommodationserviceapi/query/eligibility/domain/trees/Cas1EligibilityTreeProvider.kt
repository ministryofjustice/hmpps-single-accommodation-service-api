package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.CurrentAccommodationPrisonOrCas1RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.HasRoshLevelRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.NotMaleRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.TierAToCRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.TierAToDRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

/**
 * Internal tree that works out whether the person is eligible for CAS1, for use by [Cas1ApplicationTreeProvider].
 */
@Component
class Cas1EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val notMaleRuleSet: NotMaleRuleSet,
  private val tierAToCRuleSet: TierAToCRuleSet,
  private val tierAToDRuleSet: TierAToDRuleSet,
  private val currentAccommodationPrisonOrCas1RuleSet: CurrentAccommodationPrisonOrCas1RuleSet,
  private val hasRoshLevelRuleSet: HasRoshLevelRuleSet,
) : EligibilityTreeProvider<Cas1EligibilityTreeStatus> {

  private val tree: DecisionNode<Cas1EligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<Cas1EligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CAS1_ELIGIBILITY",
    name = "CAS1 Eligibility",
    fullName = "Approved Premises eligibility",
    description =
    "Works out whether the person is eligible for an Approved Premises (CAS1) placement. Used internally by the " +
      "CAS1 tree.",
    displayOrder = 8,
    isInternal = true,
  )

  override fun tree(): DecisionNode<Cas1EligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<Cas1EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<Cas1EligibilityTreeStatus> {
    val eligible = builder.outcome(Cas1EligibilityTreeStatus.ELIGIBLE)
    val notEligible = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val hasRoshLevelRuleSetNode = builder
      .ruleSet(hasRoshLevelRuleSet)
      .onPass(eligible)
      .onFail(notEligible)
      .build()

    val currentAccommodationPrisonOrCas1RuleSetNode = builder
      .ruleSet(currentAccommodationPrisonOrCas1RuleSet)
      .onPass(hasRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToCRuleSetNode = builder
      .ruleSet(tierAToCRuleSet)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToDRuleSetNode = builder
      .ruleSet(tierAToDRuleSet)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    return builder
      .ruleSet(notMaleRuleSet)
      .onPass(tierAToDRuleSetNode)
      .onFail(tierAToCRuleSetNode)
      .build()
  }
}
