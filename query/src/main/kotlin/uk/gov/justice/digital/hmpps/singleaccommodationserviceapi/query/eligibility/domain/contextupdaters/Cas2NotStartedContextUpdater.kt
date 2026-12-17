package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas2NotStartedContextUpdater : ContextUpdater<DomainData, Cas2EligibilityTreeStatus>() {

  val notStarted = "notStarted"

  override val outcomes = mapOf(
    notStarted to EligibilityTreeResultSpec(
      serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas2EligibilityTreeStatus, DomainData>) = outcome(notStarted)
}
