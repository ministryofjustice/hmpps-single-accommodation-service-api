package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

data class EligibilityTreeInfo(
  /** Unique across all trees; for machine use (e.g. graph node ids), not for display. */
  val id: String,
  val name: String,
  val fullName: String,
  val description: String,
  val displayOrder: Int,
  val isInternal: Boolean = false,
)
