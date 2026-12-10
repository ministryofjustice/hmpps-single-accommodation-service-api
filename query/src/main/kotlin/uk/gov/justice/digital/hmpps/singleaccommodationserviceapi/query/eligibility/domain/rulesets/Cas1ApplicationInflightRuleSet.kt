package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1ApplicationInflightRuleSet(
  applicationNotInflight: Cas1ApplicationNotInflightRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    applicationNotInflight,
  )

  override val name: String = "PASS if the CAS1 application is in-flight"

  override fun getRules(): List<Rule> = rules
}
