package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason

/**
 * Evaluation context that carries state through decision tree traversal.
 * Contains the domain data and the current best-known ServiceResult.
 *
 */
data class EvaluationContext<out I, S : EligibilityTreeResultStatus>(
  val data: I,
  /**
   * Will be `null` until a [ContextUpdater] sets a concrete status
   */
  val currentResult: EligibilityTreeResult<S>?,
  /**
   * Failure reasons from the most recent failing RuleSet without a fail [ContextUpdater] that gave any reasons.
   * A routing RuleSet that fails without reasons (for example "is not Male") keeps the earlier reasons.
   * Kept here so they survive even while [currentResult] is still `null`.
   */
  val failureReasons: List<FailureReason> = emptyList(),
) {
  /** Passes the context through unchanged, apart from recording the failing RuleSet's failure reasons. */
  fun withFailureReasons(reasons: List<FailureReason>) = copy(
    currentResult = currentResult?.copy(failureReasons = reasons),
    failureReasons = reasons,
  )
}
