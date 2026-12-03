package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.CsvReader

class EligibilityScenariosPpcTest : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var ppcTree: PpcEligibilityTreeProvider

  private fun loadPpcScenarios(): List<PpcScenario> {
    val rows = CsvReader().read("/ppc-eligibility-scenarios.csv")
    return rows.map { row ->
      PpcScenario(
        testCaseId = row.getValue("testCaseId"),
        description = row.getValue("description"),
        isImminentRisk = row.getValue("isImminentRisk")?.toBooleanStrict(),
        otherMeasuresReduceRisk = row.getValue("otherMeasuresReduceRisk")?.toBooleanStrict(),
        enhancedSupervisionNeeded = row.getValue("enhancedSupervisionNeeded")?.toBooleanStrict(),
        expectedPpcStatus = PpcEligibilityTreeStatus.valueOf(row.getValue("expectedPpcStatus").removePrefix("PPC_")),
      )
    }
  }

  @Test
  fun `should calculate PPC eligibility for all scenarios`() {
    val scenarios = loadPpcScenarios()

    runScenarios(scenarios) { scenario ->
      val publicProtectionChecker =
        scenario.isImminentRisk?.let {
          buildPublicProtectionCheckerAnswersDto(
            isImminentRisk = it,
            otherMeasuresReduceRisk = scenario.otherMeasuresReduceRisk,
            enhancedSupervisionNeeded = scenario.enhancedSupervisionNeeded,
          )
        }
      val data = buildDomainData(crn = scenario.testCaseId, publicProtectionChecker = publicProtectionChecker)
      val result = eligibilityService.evaluate(ppcTree, data)

      assertThat(result.serviceStatus).isEqualTo(scenario.expectedPpcStatus)
      assertThat(result.serviceStatus.service).isEqualTo(ServiceType.PPC)
      assertThat(result.actionStartDate).isNull()
      assertThat(result.url).isNull()
      assertThat(result.failureReasons).isEmpty()
    }
  }

  private data class PpcScenario(
    val testCaseId: String,
    val description: String?,
    val isImminentRisk: Boolean?,
    val otherMeasuresReduceRisk: Boolean?,
    val enhancedSupervisionNeeded: Boolean?,
    val expectedPpcStatus: PpcEligibilityTreeStatus,
  )
}
