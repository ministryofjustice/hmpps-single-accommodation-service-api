package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component

/**
 * Generic builder for constructing decision trees. Allows declaratively to chain rulesets and outcomes.
 */
@Component
class DecisionTreeBuilder<S : EligibilityTreeResultStatus>(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
) {
  fun ruleSet(
    ruleSet: RuleSet,
  ) = RuleSetNodeBuilder<S>(
    name = ruleSet.name,
    ruleSet = ruleSet,
    engine = engine,
  )

  fun ruleSet(
    name: String,
    vararg rules: Rule,
    rulesAreMutuallyExclusive: Boolean = false,
  ): RuleSetNodeBuilder<S> = ruleSet(
    object : RuleSet {
      override val name: String = name
      override val rulesAreMutuallyExclusive: Boolean = rulesAreMutuallyExclusive
      override fun getRules(): List<Rule> = rules.toList()
    },
  )

  /**
   * Creates a terminal outcome node that returns the given status
   *
   * Failure reasons are copied from the context only if [EligibilityTreeResultStatus.hasFailureReasons] is true
   */
  fun outcome(status: S, url: String? = null) = OutcomeNode<S>(
    name = status.uiStatusName,
    key = status.apiStatus.name,
  ) { ctx ->
    EligibilityTreeResult(
      serviceStatus = status,
      url = url,
      failureReasons = if (status.hasFailureReasons) {
        ctx.currentResult?.failureReasons ?: ctx.failureReasons
      } else {
        emptyList()
      },
    )
  }

  /**
   * Creates a terminal outcome node that returns the current context's ServiceResult.
   *
   * Failure reasons are copied from the context only if [EligibilityTreeResultStatus.hasFailureReasons] is true
   **/
  fun confirmed() = OutcomeNode<S>(name = "Current status", key = "confirmed") { ctx ->
    val result = requireNotNull(ctx.currentResult) {
      "confirmed() reached without a currentResult being set - a context updater is missing earlier in the tree"
    }
    if (result.serviceStatus.hasFailureReasons) result else result.copy(failureReasons = emptyList())
  }
}
