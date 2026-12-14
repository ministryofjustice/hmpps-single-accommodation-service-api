package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.CrsStartContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.CrsUpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.CrsLiveRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.LeavingWithin12WeeksRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.NoNextAccommodationRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.NotSettledRuleSet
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
  private val notSettledRuleSet: NotSettledRuleSet,
  private val noNextAccommodationRuleSet: NoNextAccommodationRuleSet,
  private val crsLiveRuleSet: CrsLiveRuleSet,
  private val crsStartContextUpdater: CrsStartContextUpdater,
  private val leavingWithin12WeeksRuleSet: LeavingWithin12WeeksRuleSet,
  private val crsUpcomingContextUpdater: CrsUpcomingContextUpdater,
  @Value($$"${service.commissioned-rehabilitative-services-ui.base-url}") crsUiBaseUrl: String,
) : EligibilityTreeProvider<CrsEligibilityTreeStatus> {

  val url = crsUiBaseUrl

  private val tree: DecisionNode<CrsEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<CrsEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CRS",
    name = "CRS",
    fullName = "Commissioned Rehabilitative Services",
    description =
    "Works out whether a Commissioned Rehabilitative Services (CRS) accommodation referral is needed and whether a " +
      "live referral exists.",
    displayOrder = 5,
  )

  override fun tree(): DecisionNode<CrsEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<CrsEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<CrsEligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notRequired = builder.outcome(CrsEligibilityTreeStatus.NOT_REQUIRED, url)
    val submitted = builder.outcome(CrsEligibilityTreeStatus.SUBMITTED, url)

    val leavingWithin12WeeksRuleSetNode = builder
      .ruleSet(leavingWithin12WeeksRuleSet)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(crsUpcomingContextUpdater)
      .build()

    val noNextAccommodationRuleSetNode = builder
      .ruleSet(noNextAccommodationRuleSet)
      .onPass(leavingWithin12WeeksRuleSetNode)
      .onFail(notRequired)
      .build()

    val notSettledRuleSetNode = builder
      .ruleSet(notSettledRuleSet)
      .onPass(noNextAccommodationRuleSetNode)
      .onFail(notRequired)
      .build()

    return builder
      .ruleSet(crsLiveRuleSet)
      .onPass(submitted)
      .onFail(notSettledRuleSetNode).applyContextUpdaterOnFailure(crsStartContextUpdater)
      .build()
  }
}
