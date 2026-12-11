package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class LegacyEligibilityTreeResultStatus(
  override val apiStatus: ServiceStatusV2,
  override val service: ServiceType,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {

  // PPC Service Statuses
  PPC_NOT_STARTED(
    apiStatus = ServiceStatusV2.PPC_NOT_STARTED,
    service = ServiceType.PPC,
    proposedAction = CaseActionType.START_PPC,
    link = Link(text = EligibilityKeys.START_PUBLIC_PROTECTION_CHECKER, type = LinkType.PPC_START_CHECKER),
    uiStatusName = "Not Started",
  ),
  PPC_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_NOT_REQUIRED,
    service = ServiceType.PPC,
    hasFailureReasons = true,
    uiStatusName = "Not Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED,
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Required",
  ),
  PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
    service = ServiceType.PPC,
    uiStatusName = "Completed - Public Protection Not Required",
  ),
  PPC_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.PPC_UPSTREAM_ERROR,
    service = ServiceType.PPC,
    uiStatusName = "Upstream Error",
  ),

  // PA Service Statuses
  PA_NOT_STARTED(
    apiStatus = ServiceStatusV2.PA_NOT_STARTED,
    service = ServiceType.PA,
    proposedAction = CaseActionType.ADD_AND_CONFIRM_PROPOSED_ADDRESS,
    uiStatusName = "Not Started",
  ),
  PA_NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.PA_NOT_ELIGIBLE,
    service = ServiceType.PA,
    hasFailureReasons = true,
    uiStatusName = "Not Eligible",
  ),
  PA_COMPLETED(
    apiStatus = ServiceStatusV2.PA_COMPLETED,
    service = ServiceType.PA,
    uiStatusName = "Completed",
  ),
  PA_UPSTREAM_ERROR(
    apiStatus = ServiceStatusV2.PA_UPSTREAM_ERROR,
    service = ServiceType.PA,
    uiStatusName = "Upstream Error",
  ),
}
