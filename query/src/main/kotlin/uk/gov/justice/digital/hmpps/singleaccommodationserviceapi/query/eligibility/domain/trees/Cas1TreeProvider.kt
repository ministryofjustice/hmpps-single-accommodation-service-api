package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusNotStartedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusOtherMeasuresRequiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusPublicProtectionNotRequiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1TreeProvider(
  private val cas1TreeBuilder: Cas1TreeBuilder,
  private val ppcStatusNotStartedRule: PpcStatusNotStartedRule,
  private val ppcStatusOtherMeasuresRequiredRule: PpcStatusOtherMeasuresRequiredRule,
  private val ppcStatusPublicProtectionNotRequiredRule: PpcStatusPublicProtectionNotRequiredRule,
) : EligibilityTreeProvider<DomainData, Cas1TreeStatus> {

  override val treeInfo = EligibilityTreeInfo(
    id = "CAS1",
    fullName = "Approved Premises",
    description =
    "Works out whether the person is eligible for an Approved Premises (CAS1) placement and where they are in the " +
      "process, from application and assessment through to placement request and status.",
    displayOrder = 1,
  )

  private val tree: DecisionNode<DomainData, Cas1TreeStatus> by lazy {
    cas1TreeBuilder.build(
      treeInfo = treeInfo,
      ppcRules = listOf(
        ppcStatusNotStartedRule,
        ppcStatusOtherMeasuresRequiredRule,
        ppcStatusPublicProtectionNotRequiredRule,
      ),
    )
  }

  override fun tree(): DecisionNode<DomainData, Cas1TreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, Cas1TreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )
}
