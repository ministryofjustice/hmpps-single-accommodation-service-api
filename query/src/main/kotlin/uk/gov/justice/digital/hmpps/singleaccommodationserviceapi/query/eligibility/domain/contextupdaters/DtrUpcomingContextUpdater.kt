package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class DtrUpcomingContextUpdater : ContextUpdater<LegacyEligibilityTreeResultStatus>() {
  override val terminalNode = true
  val upcoming = "upcoming"

  override val outcomes = mapOf(
    upcoming to EligibilityTreeResultSpec(
      serviceStatus = LegacyEligibilityTreeResultStatus.DTR_UPCOMING,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<LegacyEligibilityTreeResultStatus>) = outcome(
    key = upcoming,
    actionStartDate = context.data.currentAccommodation!!.endDate!!.minusWeeks(ACTION_START_WEEKS_BEFORE_END),
  )
}

private const val ACTION_START_WEEKS_BEFORE_END = 8L
