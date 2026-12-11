package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2

/**
 * Generic builder for constructing decision trees. Allows declaratively to chain rulesets and outcomes.
 */
@Component
class DecisionTreeBuilder(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
) {
  fun ruleSet(
    ruleSet: RuleSet,
  ) = RuleSetNodeBuilder(
    name = ruleSet.name,
    ruleSet = ruleSet,
    engine = engine,
  )

  /**
   * Creates a terminal outcome node that returns the given status
   *
   * Failure reasons are copied from the context only if [ServiceStatusV2.hasFailureReasons] is true
   */
  fun outcome(status: ServiceStatusV2, url: String? = null) = OutcomeNode(
    name = status.uiStatusName,
    key = status.name,
  ) { ctx ->
    ServiceResultV2(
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
   * Failure reasons are copied from the context only if [ServiceStatusV2.hasFailureReasons] is true
   **/
  fun confirmed() = OutcomeNode(name = "Current status", key = "confirmed") { ctx ->
    val result = requireNotNull(ctx.currentResult) {
      "confirmed() reached without a currentResult being set - a context updater is missing earlier in the tree"
    }
    if (result.serviceStatus.hasFailureReasons) result else result.copy(failureReasons = emptyList())
  }
}
