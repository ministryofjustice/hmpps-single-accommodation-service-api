package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.HasNextAccommodationRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.NoActiveCas1OrCas3ApplicationsRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PaEligibilityTreeProvider(
  private val builder: DecisionTreeBuilder<PaEligibilityTreeStatus>,
  private val noActiveCas1OrCas3ApplicationsRuleSet: NoActiveCas1OrCas3ApplicationsRuleSet,
  private val hasNextAccommodationRuleSet: HasNextAccommodationRuleSet,
) : EligibilityTreeProvider<PaEligibilityTreeStatus> {

  private val tree: DecisionNode<PaEligibilityTreeStatus> by lazy { build() }

  override val treeInfo = EligibilityTreeInfo(
    name = "PA",
    fullName = "Proposed accommodation",
    description =
    "Works out whether the person has proposed (next) accommodation and whether any CAS1 or CAS3 applications are " +
      "still active.",
    displayOrder = 6,
  )

  override fun tree(): DecisionNode<PaEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<PaEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<PaEligibilityTreeStatus> {
    val notEligible = builder.outcome(PaEligibilityTreeStatus.NOT_ELIGIBLE)
    val completed = builder.outcome(PaEligibilityTreeStatus.COMPLETED)
    val notStarted = builder.outcome(PaEligibilityTreeStatus.NOT_STARTED)

    val noActiveCas1OrCas3ApplicationsRuleSetNode = builder
      .ruleSet(noActiveCas1OrCas3ApplicationsRuleSet)
      .onPass(notStarted)
      .onFail(notEligible)
      .build()

    return builder
      .ruleSet(hasNextAccommodationRuleSet)
      .onPass(completed)
      .onFail(noActiveCas1OrCas3ApplicationsRuleSetNode)
      .build()
  }
}
