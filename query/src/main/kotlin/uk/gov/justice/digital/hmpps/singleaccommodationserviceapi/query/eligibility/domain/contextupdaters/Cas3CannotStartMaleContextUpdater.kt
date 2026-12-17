package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas3CannotStartMaleContextUpdater : ContextUpdater<DomainData, Cas3EligibilityTreeStatus>() {
  override val terminalNode = true

  val dtrAndCrsAccommodation = "dtrAndCrsAccommodation"
  val crsAccommodation = "crsAccommodation"
  val dtr = "dtr"

  override val outcomes = mapOf(
    dtrAndCrsAccommodation to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION,
      failureReasons = listOf(FailureReason.DTR_REFERRAL_EXPIRED, FailureReason.CRS_NOT_LIVE),
    ),
    crsAccommodation to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION,
      failureReasons = listOf(FailureReason.CRS_NOT_LIVE),
    ),
    dtr to EligibilityTreeResultSpec(
      serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_DTR,
      failureReasons = listOf(FailureReason.DTR_REFERRAL_EXPIRED),
    ),
  )

  override fun toServiceResult(
    context: EvaluationContext<Cas3EligibilityTreeStatus, DomainData>,
  ): EligibilityTreeResult<Cas3EligibilityTreeStatus> {
    val currentFailureReasons = context.failureReasons.toSet()
    return outcomes.values
      .single { it.failureReasons.toSet() == currentFailureReasons }
      .toResult()
  }
}
