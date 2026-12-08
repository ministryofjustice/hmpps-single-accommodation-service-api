package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain

internal object TierRiskScores {

  private val maleHighRiskTiers = setOf(
    "A",
    "B",
    "C",
  )
  private val nonMaleHighRiskTiers = setOf(
    "A",
    "B",
    "C",
    "D",
  )

  fun isBOrCTier(tierScore: String?) = tierScore in setOf("B", "C")

  fun isHighRiskForMale(tierScore: String?) = tierScore in maleHighRiskTiers

  fun isHighRiskForNonMale(tierScore: String?) = tierScore in nonMaleHighRiskTiers
}
