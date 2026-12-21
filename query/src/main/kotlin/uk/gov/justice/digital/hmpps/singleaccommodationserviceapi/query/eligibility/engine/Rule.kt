package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason

interface Rule<in I> {
  val description: String
  fun evaluate(data: I): RuleResult
  val failureReason: FailureReason? get() = null
}
