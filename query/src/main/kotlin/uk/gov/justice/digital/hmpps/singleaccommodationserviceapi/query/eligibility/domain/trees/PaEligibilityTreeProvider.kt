package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3ApplicationInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PaEligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val cas1ApplicationInflight: Cas1ApplicationInflightRule,
  private val cas3ApplicationInflight: Cas3ApplicationInflightRule,
  private val noNextAccommodation: NoNextAccommodationRule,
) : EligibilityTreeProvider<DomainData, PaEligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, PaEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<PaEligibilityTreeStatus, DomainData>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "PA",
    fullName = "Proposed accommodation",
    description =
    "Works out whether the person has proposed (next) accommodation and whether any CAS1 or CAS3 applications are " +
      "still active.",
    displayOrder = 6,
  )

  override fun tree(): DecisionNode<DomainData, PaEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<PaEligibilityTreeStatus, DomainData> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<DomainData, PaEligibilityTreeStatus> {
    val notEligible = builder.outcome(PaEligibilityTreeStatus.NOT_ELIGIBLE)
    val completed = builder.outcome(PaEligibilityTreeStatus.COMPLETED)
    val notStarted = builder.outcome(PaEligibilityTreeStatus.NOT_STARTED)

    val noActiveCas1OrCas3ApplicationsRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application is not active and the CAS3 application is not active",
        cas1ApplicationInflight,
        cas3ApplicationInflight,
      )
      .onPass(notStarted)
      .onFail(notEligible)
      .build()

    return builder
      .ruleSet("PASS if the person has a next accommodation", noNextAccommodation)
      .onPass(completed)
      .onFail(noActiveCas1OrCas3ApplicationsRuleSetNode)
      .build()
  }
}
