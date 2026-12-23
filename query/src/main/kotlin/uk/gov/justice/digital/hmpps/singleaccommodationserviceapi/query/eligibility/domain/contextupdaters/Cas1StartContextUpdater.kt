package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1StartContextUpdater : ContextUpdater<DomainData, Cas1TreeStatus>() {

  val notStarted = "notStarted"

  override val outcomes = mapOf(
    notStarted to EligibilityTreeResultSpec(
      serviceStatus = Cas1TreeStatus.NOT_STARTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<DomainData, Cas1TreeStatus>) = outcome(notStarted)
}
