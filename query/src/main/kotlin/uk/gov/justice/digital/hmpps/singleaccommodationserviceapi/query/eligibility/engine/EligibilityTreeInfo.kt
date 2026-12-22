package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

data class EligibilityTreeInfo(
  /** Unique across all trees; for machine use (e.g. graph node ids), not for display. */
  val id: String,
  val fullName: String,
  val description: String,
  val displayOrder: Int,
  /** Internal trees (e.g. subtrees) are only called by other trees and don't present a service of their own. */
  val internal: Boolean = false,
)
