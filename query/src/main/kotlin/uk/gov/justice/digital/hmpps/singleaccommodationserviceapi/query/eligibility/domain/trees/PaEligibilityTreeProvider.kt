package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3ApplicationInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.inverted

@Component
class PaEligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val cas1ApplicationNotInflight: Cas1ApplicationNotInflightRule,
  private val cas3ApplicationInflight: Cas3ApplicationInflightRule,
  private val noNextAccommodation: NoNextAccommodationRule,
) : EligibilityTreeProvider<PaEligibilityInput, PaEligibilityTreeStatus> {

  private val tree: DecisionNode<PaEligibilityInput, PaEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<PaEligibilityInput, PaEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "PA",
    fullName = "Proposed accommodation",
    description =
    "Works out whether the person has proposed (next) accommodation and whether any CAS1 or CAS3 applications are " +
      "still active.",
    displayOrder = 6,
  )

  override fun tree(): DecisionNode<PaEligibilityInput, PaEligibilityTreeStatus> = tree

  override fun initialContext(
    data: PaEligibilityInput,
  ): EvaluationContext<PaEligibilityInput, PaEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<PaEligibilityInput, PaEligibilityTreeStatus> {
    val notEligible = builder.outcome(PaEligibilityTreeStatus.NOT_ELIGIBLE)
    val completed = builder.outcome(PaEligibilityTreeStatus.COMPLETED)
    val notStarted = builder.outcome(PaEligibilityTreeStatus.NOT_STARTED)

    val noActiveCas1OrCas3ApplicationsRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application is not active and the CAS3 application is not active",
        cas1ApplicationNotInflight.inverted(
          description = "FAIL if the CAS1 application is in-flight",
          failureReason = FailureReason.SUITABLE_CAS1_APPLICATION,
        ),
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
