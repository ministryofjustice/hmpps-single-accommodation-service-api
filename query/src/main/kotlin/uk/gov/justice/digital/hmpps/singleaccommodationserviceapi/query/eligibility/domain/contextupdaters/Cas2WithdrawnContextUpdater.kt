package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas2WithdrawnContextUpdater : ContextUpdater<DomainData, Cas2TreeStatus>() {

  val withdrawn = "withdrawn"

  override val outcomes = mapOf(
    withdrawn to EligibilityTreeResultSpec(
      serviceStatus = Cas2TreeStatus.WITHDRAWN,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<DomainData, Cas2TreeStatus>) = outcome(withdrawn)
}
