package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo

fun buildEligibilityTreeInfo(
  name: String = "TEST",
  fullName: String = "Test tree",
  description: String = "A tree used in tests",
  displayOrder: Int = 1,
) = EligibilityTreeInfo(
  name = name,
  fullName = fullName,
  description = description,
  displayOrder = displayOrder,
)
