package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class CrsUpcomingContextUpdater : ContextUpdater<EligibilityTreeResultStatus>() {

  override val terminalNode = true

  val upcomingMale = "upcomingMale"
  val upcomingNonMale = "upcomingNonMale"

  override val outcomes = mapOf(
    upcomingMale to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CRS_UPCOMING_ACCOMMODATION_REFERRAL,
    ),
    upcomingNonMale to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CRS_UPCOMING_REFERRAL,
    ),
  )

  override fun toServiceResult(
    context: EvaluationContext<EligibilityTreeResultStatus>,
  ): EligibilityTreeResult<EligibilityTreeResultStatus> {
    val key = if (context.data.sex == SexCode.M) upcomingMale else upcomingNonMale

    return outcome(
      key = key,
      actionStartDate = context.data.currentAccommodation!!.endDate!!.minusWeeks(ACTION_START_WEEKS_BEFORE_END),
    )
  }
}

private const val ACTION_START_WEEKS_BEFORE_END = 12L
