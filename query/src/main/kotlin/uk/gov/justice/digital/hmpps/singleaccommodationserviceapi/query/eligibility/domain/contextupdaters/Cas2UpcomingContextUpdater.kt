package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2UpcomingContextUpdater : ContextUpdater<Cas2EligibilityTreeStatus>() {
  val upcoming = "upcoming"

  override val terminalNode = true

  override val outcomes = mapOf(
    upcoming to EligibilityTreeResultSpec(
      serviceStatus = Cas2EligibilityTreeStatus.UPCOMING,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas2EligibilityTreeStatus>) = outcome(
    key = upcoming,
    actionStartDate = context.data.currentAccommodation!!.endDate!!.minusDays(ACTION_START_DAYS_BEFORE_END),
  )
}

private const val ACTION_START_DAYS_BEFORE_END = 15L
