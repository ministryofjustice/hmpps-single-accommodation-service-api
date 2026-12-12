package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas3NotStartedNewContextUpdater : ContextUpdater<Cas3EligibilityTreeStatus>() {

  val notStartedNew = "notStartedNew"

  override val outcomes = mapOf(
    notStartedNew to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED_NEW,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas3EligibilityTreeStatus>) = outcome(notStartedNew)
}
