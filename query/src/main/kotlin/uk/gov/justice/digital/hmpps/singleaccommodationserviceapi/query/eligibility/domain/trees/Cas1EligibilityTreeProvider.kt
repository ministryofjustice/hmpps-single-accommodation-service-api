package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationNotPrisonOrCas1Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.MaleRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotAToCRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotAToDRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine

@Component
class Cas1EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val noRoshLevel: NoRoshLevelRule,
  private val currentAccommodationNotPrisonOrCas1: CurrentAccommodationNotPrisonOrCas1Rule,
  private val tierNotAToC: TierNotAToCRule,
  private val tierNotAToD: TierNotAToDRule,
  private val male: MaleRule,
) : EligibilityTreeProvider<Cas1EligibilityInput, Cas1EligibilityTreeStatus> {
  override val treeInfo = EligibilityTreeInfo(
    id = "CAS1_ELIGIBILITY",
    fullName = "CAS1 eligibility checks",
    description = "Checks sex, tier, current accommodation and ROSH for CAS1.",
    displayOrder = 1,
    internal = true,
  )

  private val tree by lazy { build() }

  override fun tree() = tree

  override fun initialContext(
    data: Cas1EligibilityInput,
  ): EvaluationContext<Cas1EligibilityInput, Cas1EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<Cas1EligibilityInput, Cas1EligibilityTreeStatus> {
    val builder = DecisionTreeBuilder<Cas1EligibilityInput, Cas1EligibilityTreeStatus>(engine, treeInfo)
    val eligible = builder.outcome(Cas1EligibilityTreeStatus.ELIGIBLE)
    val notEligible = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

    val hasRoshLevel = builder
      .ruleSet("PASS if the person has a ROSH level", noRoshLevel)
      .onPass(eligible)
      .onFail(notEligible)
      .build()

    val inPrisonOrCas1 = builder
      .ruleSet("PASS if the person is in prison or CAS1", currentAccommodationNotPrisonOrCas1)
      .onPass(hasRoshLevel)
      .onFail(notEligible)
      .build()

    val tierAToC = builder
      .ruleSet("PASS if the person's tier is A, B or C", tierNotAToC)
      .onPass(inPrisonOrCas1)
      .onFail(notEligible)
      .build()

    val tierAToD = builder
      .ruleSet("PASS if the person's tier is A, B, C or D", tierNotAToD)
      .onPass(inPrisonOrCas1)
      .onFail(notEligible)
      .build()

    return builder
      .ruleSet("PASS if the person is not Male", male)
      .onPass(tierAToD)
      .onFail(tierAToC)
      .build()
  }
}
