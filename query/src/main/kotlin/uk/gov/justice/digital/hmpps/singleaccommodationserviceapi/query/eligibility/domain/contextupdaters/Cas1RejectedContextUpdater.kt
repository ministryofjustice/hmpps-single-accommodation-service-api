package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1ApplicationTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas1RejectedContextUpdater : ContextUpdater<Cas1ApplicationTreeStatus>() {

  val applicationRejected = "applicationRejected"

  override val outcomes = mapOf(
    applicationRejected to EligibilityTreeResultSpec(
      serviceStatus = Cas1ApplicationTreeStatus.APPLICATION_REJECTED,
    ),
  )

  override val terminalNode = false

  override fun toServiceResult(
    context: EvaluationContext<Cas1ApplicationTreeStatus>,
  ) = outcome(applicationRejected)
}
