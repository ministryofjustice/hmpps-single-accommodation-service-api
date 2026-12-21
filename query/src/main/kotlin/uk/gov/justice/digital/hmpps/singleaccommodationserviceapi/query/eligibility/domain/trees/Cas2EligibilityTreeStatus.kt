package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilitySubTreeResultStatus

enum class Cas2EligibilityTreeStatus(override val hasFailureReasons: Boolean) : EligibilitySubTreeResultStatus {
  ELIGIBLE(false),
  NOT_ELIGIBLE(true),
}
