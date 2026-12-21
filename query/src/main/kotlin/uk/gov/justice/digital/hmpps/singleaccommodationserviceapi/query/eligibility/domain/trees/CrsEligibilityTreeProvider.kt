package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.CrsStartContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.CrsUpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CrsNotLiveRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.IsSettledRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside12WeeksRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class CrsEligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val isSettled: IsSettledRule,
  private val hasNextAccommodation: HasNextAccommodationRule,
  private val crsNotLive: CrsNotLiveRule,
  private val crsStartContextUpdater: CrsStartContextUpdater,
  private val leavingOutside12Weeks: LeavingOutside12WeeksRule,
  private val crsUpcomingContextUpdater: CrsUpcomingContextUpdater,
  @Value($$"${service.commissioned-rehabilitative-services-ui.base-url}") crsUiBaseUrl: String,
) : EligibilityTreeProvider<DomainData, CrsEligibilityTreeStatus> {

  val url = crsUiBaseUrl

  private val tree: DecisionNode<DomainData, CrsEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<DomainData, CrsEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CRS",
    fullName = "Commissioned Rehabilitative Services",
    description =
    "Works out whether a Commissioned Rehabilitative Services (CRS) accommodation referral is needed and whether a " +
      "live referral exists.",
    displayOrder = 5,
  )

  override fun tree(): DecisionNode<DomainData, CrsEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, CrsEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<DomainData, CrsEligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notRequired = builder.outcome(CrsEligibilityTreeStatus.NOT_REQUIRED, url)
    val submitted = builder.outcome(CrsEligibilityTreeStatus.SUBMITTED, url)

    val leavingWithin12WeeksRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 12 weeks of today", leavingOutside12Weeks)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(crsUpcomingContextUpdater)
      .build()

    val noNextAccommodationRuleSetNode = builder
      .ruleSet("PASS if the person has no next accommodation", hasNextAccommodation)
      .onPass(leavingWithin12WeeksRuleSetNode)
      .onFail(notRequired)
      .build()

    val notSettledRuleSetNode = builder
      .ruleSet("PASS if person is not settled", isSettled)
      .onPass(noNextAccommodationRuleSetNode)
      .onFail(notRequired)
      .build()

    return builder
      .ruleSet("PASS if there is a live CRS referral", crsNotLive)
      .onPass(submitted)
      .onFail(notSettledRuleSetNode).applyContextUpdaterOnFailure(crsStartContextUpdater)
      .build()
  }
}
