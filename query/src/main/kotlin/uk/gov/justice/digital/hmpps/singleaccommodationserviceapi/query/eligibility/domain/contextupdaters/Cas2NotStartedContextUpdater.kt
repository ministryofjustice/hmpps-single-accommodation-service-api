package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2NotStartedContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  val notStarted = "notStarted"

  override val outcomes = mapOf(
    notStarted to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CAS2_NOT_STARTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<EligibilityTreeResultStatus>) = outcome(notStarted)
}
