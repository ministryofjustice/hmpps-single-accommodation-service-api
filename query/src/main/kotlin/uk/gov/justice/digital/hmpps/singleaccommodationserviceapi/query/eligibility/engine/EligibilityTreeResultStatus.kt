package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.BlockingReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseActionType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Link
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType

/**
 * The status of an [EligibilityTreeResult].
 *
 * Internal to the rules engine; each status declares the [ServiceStatusV2] it is exposed as in the API via [apiStatus]
 */
interface EligibilityTreeResultStatus {
  val name: String
  val apiStatus: ServiceStatusV2
  val service: ServiceType
  val proposedAction: CaseActionType?
  val link: Link?
  val isUpcoming: Boolean
  val blockingStatusReason: BlockingReason?
  val hasFailureReasons: Boolean
}

internal fun EligibilityTreeResultStatus.statusNameLabel(): String = name.split('_')
  .joinToString(" ") { word ->
    when (word) {
      "CAS1", "CAS2", "CAS3", "CRS", "DTR", "PPC" -> word
      else -> word.lowercase()
    }
  }.replaceFirstChar(Char::titlecase)
