package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.RiskLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationTypeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildAccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1UpcomingOrStartableRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.time.LocalDate

class Cas1UpcomingOrStartableRuleSetTest : EligibilityScenarioTestBase() {
  @Autowired
  private lateinit var cas1Tree: Cas1EligibilityTreeProvider

  @Autowired
  private lateinit var ruleset: Cas1UpcomingOrStartableRuleSet

  @Autowired
  private lateinit var ppcTree: PpcEligibilityTreeProvider

  @ParameterizedTest
  @CsvSource(
    ", 2025-01-01, true, true, NOT_STARTED, NOT_STARTED, PASS, " +
      "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
    "REJECTED, 2025-01-01, true, true, APPLICATION_REJECTED, APPLICATION_REJECTED, PASS, " +
      "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
    ", 2026-01-01, true, true, UPCOMING, UPCOMING, PASS, " +
      "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
    "REJECTED, 2025-01-01, false, true, NOT_ELIGIBLE, NOT_ELIGIBLE, FAIL, " +
      "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
    "STARTED, 2025-01-01, true, true, NOT_SUBMITTED, NOT_SUBMITTED, FAIL, " +
      "COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION",
    ", 2025-01-01, true, false, HIDE, NOT_STARTED, PASS, NOT_STARTED",
    "REJECTED, 2025-01-01, true, false, HIDE, APPLICATION_REJECTED, PASS, NOT_STARTED",
    ", 2026-01-01, true, false, HIDE, UPCOMING, PASS, NOT_STARTED",
    ", 2025-01-01, false, false, HIDE, NOT_ELIGIBLE, FAIL, HIDE",
    "STARTED, 2025-01-01, true, false, NOT_SUBMITTED, NOT_SUBMITTED, FAIL, HIDE",
  )
  fun `ruleset uses the CAS1 status ignoring PPC answers`(
    applicationStatus: Cas1ApplicationStatus?,
    accommodationEndDate: LocalDate,
    isEligible: Boolean,
    hasAnswers: Boolean,
    expectedCas1Status: Cas1EligibilityTreeStatus,
    expectedCas1StatusIgnoringPpc: Cas1EligibilityTreeStatus,
    expectedRuleStatus: RuleStatus,
    expectedPpcStatus: PpcEligibilityTreeStatus,
  ) {
    clock.setNow(LocalDate.of(2025, 1, 1))
    val application = applicationStatus?.let { buildCas1ApplicationV2(status = it) }
    val data = buildDomainData(
      tierScore = if (isEligible) "A" else "D",
      sex = SexCode.M,
      roshLevel = buildRoshLevel(code = RiskLevel.LOW.code),
      currentAccommodation = buildAccommodationSummaryDto(
        type = buildAccommodationTypeDto(code = "A02"),
        endDate = accommodationEndDate,
      ),
      currentAccommodationTypeEntity = buildAccommodationTypeEntity(code = "A02", isCas1 = true),
      cas1Application = buildCas1ApplicationDomainData(activeApplication = application, currentOutcome = null),
      publicProtectionChecker = if (hasAnswers) {
        buildPublicProtectionCheckerAnswersDto(
          isImminentRisk = true,
          otherMeasuresReduceRisk = false,
          enhancedSupervisionNeeded = true,
        )
      } else {
        null
      },
    )

    assertThat(cas1Tree.tree().eval(cas1Tree.initialContext(data)).serviceStatus).isEqualTo(expectedCas1Status)
    assertThat(cas1Tree.treeIgnoringPpc().eval(cas1Tree.initialContext(data)).serviceStatus)
      .isEqualTo(expectedCas1StatusIgnoringPpc)
    assertThat(ruleset.getRules().single().evaluate(data).ruleStatus).isEqualTo(expectedRuleStatus)
    assertThat(eligibilityService.evaluate(ppcTree, data).serviceStatus).isEqualTo(expectedPpcStatus)
  }
}
