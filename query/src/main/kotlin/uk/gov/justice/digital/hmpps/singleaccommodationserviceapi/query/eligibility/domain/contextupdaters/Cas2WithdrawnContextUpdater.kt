package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2WithdrawnContextUpdater : ContextUpdater<Cas2EligibilityTreeStatus>() {

  val withdrawn = "withdrawn"

  override val outcomes = mapOf(
    withdrawn to EligibilityTreeResultSpec(
      serviceStatus = Cas2EligibilityTreeStatus.WITHDRAWN,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas2EligibilityTreeStatus>) = outcome(withdrawn)
}
