package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas3RejectedContextUpdater : ContextUpdater<Cas3EligibilityTreeStatus>() {

  val rejected = "rejected"

  override val outcomes = mapOf(
    rejected to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.REJECTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas3EligibilityTreeStatus>) = outcome(rejected)
}
