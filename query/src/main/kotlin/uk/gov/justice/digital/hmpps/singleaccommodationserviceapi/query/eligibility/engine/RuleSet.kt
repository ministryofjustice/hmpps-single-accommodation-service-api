package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

interface RuleSet {
  /**
   * Human-readable label
   */
  val name: String

  fun getRules(): List<Rule>

  /**
   * True when at most one rule can fail at a time, so the rules graph shows one failure reason per card
   */
  val rulesAreMutuallyExclusive: Boolean get() = false
}
