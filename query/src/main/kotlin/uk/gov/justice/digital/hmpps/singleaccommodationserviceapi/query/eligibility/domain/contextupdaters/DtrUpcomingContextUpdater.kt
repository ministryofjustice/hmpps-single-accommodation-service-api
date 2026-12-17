package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class DtrUpcomingContextUpdater : ContextUpdater<DomainData, DtrEligibilityTreeStatus>() {
  override val terminalNode = true
  val upcoming = "upcoming"

  override val outcomes = mapOf(
    upcoming to EligibilityTreeResultSpec(
      serviceStatus = DtrEligibilityTreeStatus.UPCOMING,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<DtrEligibilityTreeStatus, DomainData>) = outcome(
    key = upcoming,
    actionStartDate = context.data.currentAccommodation!!.endDate!!.minusWeeks(ACTION_START_WEEKS_BEFORE_END),
  )
}

private const val ACTION_START_WEEKS_BEFORE_END = 8L
