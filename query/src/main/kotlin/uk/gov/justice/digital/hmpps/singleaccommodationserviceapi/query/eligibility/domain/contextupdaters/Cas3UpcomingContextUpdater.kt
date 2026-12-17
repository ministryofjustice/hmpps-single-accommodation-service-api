package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas3UpcomingContextUpdater : ContextUpdater<DomainData, Cas3EligibilityTreeStatus>() {
  val upcoming = "upcoming"

  override val terminalNode = true

  override val outcomes = mapOf(
    upcoming to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.UPCOMING,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<DomainData, Cas3EligibilityTreeStatus>) = outcome(
    key = upcoming,
    actionStartDate = context.data.currentAccommodation!!.endDate!!.minusDays(ACTION_START_DAYS_BEFORE_END),
  )
}

private const val ACTION_START_DAYS_BEFORE_END = 15L
