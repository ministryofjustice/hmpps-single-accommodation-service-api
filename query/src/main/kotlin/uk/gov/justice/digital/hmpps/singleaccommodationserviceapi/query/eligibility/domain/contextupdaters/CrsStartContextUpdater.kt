package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class CrsStartContextUpdater(
  @Value($$"${service.commissioned-rehabilitative-services-ui.base-url}") crsUiBaseUrl: String,
) : ContextUpdater<EligibilityTreeResultStatus>() {

  val url = crsUiBaseUrl

  val notStartedMale = "notStartedMale"
  val notStartedNonMale = "notStartedNonMale"

  override val outcomes = mapOf(
    notStartedMale to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CRS_NOT_STARTED_ACCOMMODATION_REFERRAL,
      url = url,
    ),
    notStartedNonMale to EligibilityTreeResultSpec(
      serviceStatus = EligibilityTreeResultStatus.CRS_NOT_STARTED_REFERRAL,
      url = url,
    ),
  )

  override fun toServiceResult(
    context: EvaluationContext<EligibilityTreeResultStatus>,
  ) = if (context.data.sex == SexCode.M) {
    outcome(notStartedMale)
  } else {
    outcome(notStartedNonMale)
  }
}
