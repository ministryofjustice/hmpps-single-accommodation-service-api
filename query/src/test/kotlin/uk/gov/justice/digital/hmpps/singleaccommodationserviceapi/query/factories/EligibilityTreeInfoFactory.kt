package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo

fun buildEligibilityTreeInfo(
  id: String = "TEST",
  fullName: String = "Test tree",
  description: String = "A tree used in tests",
  displayOrder: Int = 1,
  internal: Boolean = false,
) = EligibilityTreeInfo(
  id = id,
  fullName = fullName,
  description = description,
  displayOrder = displayOrder,
  internal = internal,
)
