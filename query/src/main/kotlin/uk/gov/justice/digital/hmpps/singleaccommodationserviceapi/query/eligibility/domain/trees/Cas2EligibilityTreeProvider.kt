package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCas2Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCas3Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCommunityRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasSexualOffenceRegistrationsRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.InPrisonNoReleaseDateRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoHighRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotBToCRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Under18Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine

@Component
class Cas2EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val under18: Under18Rule,
  private val tierNotBToC: TierNotBToCRule,
  private val hasSexualOffenceRegistrations: HasSexualOffenceRegistrationsRule,
  private val inPrisonNoReleaseDate: InPrisonNoReleaseDateRule,
  private val currentAccommodationTypeIsCas3: CurrentAccommodationTypeIsCas3Rule,
  private val currentAccommodationTypeIsCas2: CurrentAccommodationTypeIsCas2Rule,
  private val currentAccommodationTypeIsCommunity: CurrentAccommodationTypeIsCommunityRule,
  private val hasNextAccommodation: HasNextAccommodationRule,
  private val noHighRoshLevel: NoHighRoshLevelRule,
) : EligibilityTreeProvider<Cas2EligibilityInput, Cas2EligibilityTreeStatus> {
  override val treeInfo = EligibilityTreeInfo(
    id = "CAS2_ELIGIBILITY",
    fullName = "CAS2 eligibility checks",
    description = "Checks personal eligibility, accommodation and ROSH for CAS2.",
    displayOrder = 2,
    internal = true,
  )

  private val tree by lazy { build() }

  override fun tree() = tree

  override fun initialContext(data: Cas2EligibilityInput) = EvaluationContext<Cas2EligibilityInput, Cas2EligibilityTreeStatus>(data = data, currentResult = null)

  private fun build(): DecisionNode<Cas2EligibilityInput, Cas2EligibilityTreeStatus> {
    val builder = DecisionTreeBuilder<Cas2EligibilityInput, Cas2EligibilityTreeStatus>(engine, treeInfo)
    val eligible = builder.outcome(Cas2EligibilityTreeStatus.ELIGIBLE)
    val notEligible = builder.outcome(Cas2EligibilityTreeStatus.NOT_ELIGIBLE)

    val hasHighRoshLevelRuleSetNode = builder
      .ruleSet("PASS if the person has a 'High' ROSH level", noHighRoshLevel)
      .onPass(eligible)
      .onFail(notEligible)
      .build()

    val noNextAccommodationRuleSetNode = builder
      .ruleSet("PASS if the person has no next accommodation", hasNextAccommodation)
      .onPass(hasHighRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val currentAccommodationNotCas2Cas3OrCommunityRuleSetNode = builder
      .ruleSet(
        "PASS if the person is not in CAS2, CAS3 or the community",
        currentAccommodationTypeIsCas3,
        currentAccommodationTypeIsCas2,
        currentAccommodationTypeIsCommunity,
        rulesAreMutuallyExclusive = true,
      )
      .onPass(noNextAccommodationRuleSetNode)
      .onFail(notEligible)
      .build()

    val notInPrisonWithoutReleaseDateRuleSetNode = builder
      .ruleSet("PASS if the person is not in prison, or has a release date", inPrisonNoReleaseDate)
      .onPass(currentAccommodationNotCas2Cas3OrCommunityRuleSetNode)
      .onFail(notEligible)
      .build()

    return builder
      .ruleSet("PASS if the person is eligible", under18, tierNotBToC, hasSexualOffenceRegistrations)
      .onPass(notInPrisonWithoutReleaseDateRuleSetNode)
      .onFail(notEligible)
      .build()
  }
}
