package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2OfferDeclinedContextUpdater : ContextUpdater<LegacyEligibilityTreeResultStatus>() {

  val offerDeclined = "offerDeclined"

  override val outcomes = mapOf(
    offerDeclined to EligibilityTreeResultSpec(
      serviceStatus = LegacyEligibilityTreeResultStatus.CAS2_OFFER_DECLINED_OR_WITHDRAWN,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<LegacyEligibilityTreeResultStatus>) = outcome(offerDeclined)
}
