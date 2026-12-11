package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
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
) : EligibilityTreeResultStatus
