package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LinkType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

enum class PpcEligibilityTreeStatus(
  override val apiStatus: ServiceStatusV2,
  override val proposedAction: CaseActionType? = null,
  override val link: Link? = null,
  override val isUpcoming: Boolean = false,
  override val blockingStatusReason: BlockingReason? = null,
  override val hasFailureReasons: Boolean = false,
  override val uiStatusName: String,
) : EligibilityTreeResultStatus {
  NOT_STARTED(
    apiStatus = ServiceStatusV2.PPC_NOT_STARTED,
    proposedAction = CaseActionType.START_PPC,
    link = Link(text = EligibilityKeys.START_PUBLIC_PROTECTION_CHECKER, type = LinkType.PPC_START_CHECKER),
    uiStatusName = "Not Started",
  ),
  NOT_ELIGIBLE(
    apiStatus = ServiceStatusV2.PPC_NOT_ELIGIBLE,
    uiStatusName = "Not Eligible",
    hasFailureReasons = true,
  ),
  COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES,
    uiStatusName = "Completed - Public Protection Required - Managed with Other Measures",
  ),
  COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION,
    uiStatusName = "Completed - Public Protection Required - Managed with Enhanced Supervision",
  ),
  COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED(
    apiStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
    uiStatusName = "Completed - Public Protection Not Required",
  ),
  ;

  override val service = ServiceType.PPC
}
