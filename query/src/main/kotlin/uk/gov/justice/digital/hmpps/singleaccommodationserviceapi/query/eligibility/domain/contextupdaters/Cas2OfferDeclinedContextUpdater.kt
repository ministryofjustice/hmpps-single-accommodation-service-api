package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext

@Component
class Cas2OfferDeclinedContextUpdater : ContextUpdater<Cas2EligibilityTreeStatus>() {

  val offerDeclined = "offerDeclined"

  override val outcomes = mapOf(
    offerDeclined to EligibilityTreeResultSpec(
      serviceStatus = Cas2EligibilityTreeStatus.OFFER_DECLINED_OR_WITHDRAWN,
    ),
  )

  override fun toServiceResult(context: EvaluationContext<Cas2EligibilityTreeStatus>) = outcome(offerDeclined)
}
