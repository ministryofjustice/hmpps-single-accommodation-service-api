package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas3NotStartedNewContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  val notStartedNew = "notStartedNew"

  override val outcomes = mapOf(
    notStartedNew to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CAS3_NOT_STARTED_NEW,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<EligibilityTreeResultStatus>) = outcome(notStartedNew)
}
