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

  /** Creates a terminal outcome node that returns a fixed ServiceResult. */
  fun outcome(
    result: ServiceResultV2,
  ) = OutcomeNode(name = result.serviceStatus.uiStatusName, key = result.serviceStatus.name) { _ -> result }

  /** Creates a terminal outcome node that returns the current context's ServiceResult. */
  fun confirmed() = OutcomeNode(name = "Current status", key = "confirmed") { ctx ->
    val result = requireNotNull(ctx.currentResult) {
      "confirmed() reached without a currentResult being set - a context updater is missing earlier in the tree"
    }
    when (result.serviceStatus) {
      ServiceStatusV2.CAS1_NOT_ELIGIBLE,
      ServiceStatusV2.CAS2_NOT_ELIGIBLE,
      ServiceStatusV2.CAS3_NOT_ELIGIBLE,
      ServiceStatusV2.CRS_NOT_REQUIRED,
      ServiceStatusV2.DTR_NOT_REQUIRED,
      ServiceStatusV2.PPC_NOT_REQUIRED,
      ServiceStatusV2.PA_NOT_ELIGIBLE,
      ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION,
      ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS,
      ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION,
      ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_CRS,
      ServiceStatusV2.CAS3_CANNOT_START_YET_SUBMIT_DTR,
      -> result

      else -> result.copy(failureReasons = emptyList())
    }
  }

  /** Creates a terminal outcome node for a not eligible status, carrying the context's failure reasons */
  fun notEligible(status: ServiceStatusV2) = failureOutcome(status)

  /** Creates a terminal outcome node for a not required status, carrying the context's failure reasons */
  fun notRequired(status: ServiceStatusV2, url: String? = null) = failureOutcome(status, url)

  private fun failureOutcome(status: ServiceStatusV2, url: String? = null) = OutcomeNode(
    name = status.uiStatusName,
    key = status.name,
  ) { ctx ->
    ServiceResultV2(
      serviceStatus = status,
      url = url,
      failureReasons = ctx.currentResult?.failureReasons ?: ctx.failureReasons,
    )
  }
}
