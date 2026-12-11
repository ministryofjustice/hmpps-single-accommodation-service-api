package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2CancelledContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  val cancelled = "cancelled"

  override val outcomes = mapOf(
    cancelled to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CAS2_CANCELLED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<EligibilityTreeResultStatus>) = outcome(cancelled)
}
