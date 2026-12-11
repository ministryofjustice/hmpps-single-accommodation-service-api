package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas1RejectedContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  val applicationRejected = "applicationRejected"

  override val outcomes = mapOf(
    applicationRejected to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CAS1_APPLICATION_REJECTED,
    ),
  )

  override val terminalNode = false

  override fun toServiceResult(context: EvaluationContext<EligibilityTreeResultStatus>) = outcome(applicationRejected)
}
