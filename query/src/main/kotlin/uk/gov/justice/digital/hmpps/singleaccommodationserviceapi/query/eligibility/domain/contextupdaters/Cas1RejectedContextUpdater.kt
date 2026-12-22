package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1RejectedContextUpdater : ContextUpdater<DomainData, Cas1TreeStatus>() {

  val applicationRejected = "applicationRejected"

  override val outcomes = mapOf(
    applicationRejected to EligibilityTreeResultSpec(
      serviceStatus = Cas1TreeStatus.APPLICATION_REJECTED,
    ),
  )

  override val terminalNode = false

  override fun toServiceResult(
    context: EvaluationContext<DomainData, Cas1TreeStatus>,
  ) = outcome(applicationRejected)
}
