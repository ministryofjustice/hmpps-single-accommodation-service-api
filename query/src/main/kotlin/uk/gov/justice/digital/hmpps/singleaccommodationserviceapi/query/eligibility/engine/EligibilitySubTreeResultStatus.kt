package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType

/**
 * To minimise change to engine code this currently extends EligibilityTreeResultStatus
 */
interface EligibilitySubTreeResultStatus : EligibilityTreeResultStatus {
  override val apiStatus: ServiceStatusV2 get() = unsupported()
  override val service: ServiceType get() = unsupported()
  override val proposedAction: CaseActionType? get() = unsupported()
  override val link: Link? get() = unsupported()
  override val isUpcoming: Boolean get() = false
  override val blockingStatusReason: BlockingReason? get() = unsupported()
  override val uiStatusName: String get() = name
}

private fun unsupported(): Nothing = throw UnsupportedOperationException("Subtree statuses are not exposed in the API")
