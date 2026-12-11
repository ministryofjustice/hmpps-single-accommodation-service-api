package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas3RejectedContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  val rejected = "rejected"

  override val outcomes = mapOf(
    rejected to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CAS3_REJECTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<EligibilityTreeResultStatus>) = outcome(rejected)
}
