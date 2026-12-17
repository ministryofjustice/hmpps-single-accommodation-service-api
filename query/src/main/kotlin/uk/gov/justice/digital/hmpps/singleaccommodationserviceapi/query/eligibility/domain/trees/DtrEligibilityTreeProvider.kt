package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.DtrUpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrExpiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrNotAcceptedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrNotNotAcceptedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrWithdrawnRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside8WeeksRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class DtrEligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val leavingOutside8Weeks: LeavingOutside8WeeksRule,
  private val dtrUpcomingContextUpdater: DtrUpcomingContextUpdater,
  private val dtrNotPresent: DtrNotPresentRule,
  private val dtrWithdrawn: DtrWithdrawnRule,
  private val dtrExpired: DtrExpiredRule,
  private val dtrNotAccepted: DtrNotAcceptedRule,
  private val dtrNotNotAccepted: DtrNotNotAcceptedRule,
  private val hasNextAccommodation: HasNextAccommodationRule,
) : EligibilityTreeProvider<DomainData, DtrEligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, DtrEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<DomainData, DtrEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "DTR",
    fullName = "Duty to Refer",
    description =
    "Works out whether a Duty to Refer to the local authority is needed and tracks whether it has been submitted, " +
      "accepted or not accepted.",
    displayOrder = 4,
  )

  override fun tree(): DecisionNode<DomainData, DtrEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, DtrEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<DomainData, DtrEligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notRequired = builder.outcome(DtrEligibilityTreeStatus.NOT_REQUIRED)
    val notStarted = builder.outcome(DtrEligibilityTreeStatus.NOT_STARTED)
    val submitted = builder.outcome(DtrEligibilityTreeStatus.SUBMITTED)
    val accepted = builder.outcome(DtrEligibilityTreeStatus.ACCEPTED)
    val notAccepted = builder.outcome(DtrEligibilityTreeStatus.NOT_ACCEPTED)

    // Runs when the person has no next accommodation and no active DTR.
    val leavingWithin8WeeksRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 8 weeks of today", leavingOutside8Weeks)
      .applyContextUpdaterOnFailure(dtrUpcomingContextUpdater)
      .onPass(notStarted)
      .onFail(confirmed)
      .build()

    //  has next accommodation to produce NOT_REQUIRED
    val noNextAccommodationRuleSetNode = builder
      .ruleSet("PASS if the person has no next accommodation", hasNextAccommodation)
      .onPass(leavingWithin8WeeksRuleSetNode)
      .onFail(notRequired)
      .build()

    val dtrNotAcceptedRuleSetNode = builder
      .ruleSet("PASS if the DTR status is '${DtrStatus.NOT_ACCEPTED.title}'", dtrNotNotAccepted)
      .onPass(notAccepted)
      .onFail(submitted)
      .build()

    val dtrAcceptedRuleSetNode = builder
      .ruleSet("PASS if the DTR status is '${DtrStatus.ACCEPTED.title}'", dtrNotAccepted)
      .onPass(accepted)
      .onFail(dtrNotAcceptedRuleSetNode)
      .build()

    // An active DTR takes precedence over the 8-week release window.
    return builder
      .ruleSet("PASS if the DTR is relevant", dtrNotPresent, dtrWithdrawn, dtrExpired)
      .onPass(dtrAcceptedRuleSetNode)
      .onFail(noNextAccommodationRuleSetNode)
      .build()
  }
}
