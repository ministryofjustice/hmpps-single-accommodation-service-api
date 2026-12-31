package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1StartabilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1StartabilityEvaluator(
  private val cas1StartabilityTreeProvider: Cas1StartabilityTreeProvider,
) {
  fun isStartable(data: DomainData): Boolean {
    val status = cas1StartabilityTreeProvider.tree()
      .eval(cas1StartabilityTreeProvider.initialContext(data))
      .serviceStatus

    return status in passingStatuses
  }

  private companion object {
    val passingStatuses = setOf(
      Cas1TreeStatus.UPCOMING,
      Cas1TreeStatus.NOT_STARTED,
      Cas1TreeStatus.APPLICATION_REJECTED,
    )
  }
}
