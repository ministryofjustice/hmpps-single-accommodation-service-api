package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1ApplicationTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas1StartContextUpdater : ContextUpdater<Cas1ApplicationTreeStatus>() {

  val notStarted = "notStarted"

  override val outcomes = mapOf(
    notStarted to EligibilityTreeResultSpec(
      serviceStatus = Cas1ApplicationTreeStatus.NOT_STARTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas1ApplicationTreeStatus>) = outcome(notStarted)
}
