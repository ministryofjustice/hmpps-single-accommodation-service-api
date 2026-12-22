package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.convention.TestBean
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.CsvReader
import java.time.LocalDate

class EligibilityScenariosPpcTest : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var ppcTree: PpcEligibilityTreeProvider

  @TestBean(enforceOverride = true)
  private lateinit var cas1Tree: Cas1EligibilityTreeProvider

  companion object {
    @JvmStatic
    fun cas1Tree(): Cas1EligibilityTreeProvider = mockk()
  }

  private fun loadPpcScenarios(): List<PpcScenario> {
    val rows = CsvReader().read("/ppc-eligibility-scenarios.csv")
    return rows.map { row ->
      PpcScenario(
        testCaseId = row.getValue("testCaseId"),
        description = row.getValue("description"),
        cas1TreeStatus = Cas1EligibilityTreeStatus.valueOf(row.getValue("cas1TreeStatus").removePrefix("CAS1_")),
        isImminentRisk = row.getValue("isImminentRisk")?.toBooleanStrict(),
        otherMeasuresReduceRisk = row.getValue("otherMeasuresReduceRisk")?.toBooleanStrict(),
        enhancedSupervisionNeeded = row.getValue("enhancedSupervisionNeeded")?.toBooleanStrict(),
        expectedPpcStatus = PpcEligibilityTreeStatus.valueOf(row.getValue("expectedPpcStatus").removePrefix("PPC_")),
        expectedFailureReasons = row.expectedFailureReasons(),
      )
    }
  }

  @Test
  fun `should calculate PPC eligibility for all scenarios`() {
    val scenarios = loadPpcScenarios()
    ensureScenariosExistForEveryCas1StatusAndAnswerCombination(scenarios)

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
      val cas1Context = EvaluationContext<DomainData, Cas1EligibilityTreeStatus>(data = data, currentResult = null)
      clearMocks(cas1Tree)
      every { cas1Tree.initialContext(data) } returns cas1Context
      val node = mockk<DecisionNode<DomainData, Cas1EligibilityTreeStatus>>()
      every { node.eval(any()) } returns EligibilityTreeResult(
        serviceStatus = scenario.cas1TreeStatus,
        actionStartDate = if (scenario.cas1TreeStatus.isUpcoming) LocalDate.of(2026, 1, 1) else null,
      )
      every { cas1Tree.treeIgnoringPpc() } returns node
      val result = eligibilityService.evaluate(ppcTree, data)

      assertThat(result.serviceStatus).isEqualTo(scenario.expectedPpcStatus)
      assertThat(result.serviceStatus.service).isEqualTo(ServiceType.PPC)
      assertThat(result.actionStartDate).isNull()
      assertThat(result.url).isNull()
      assertScenarioFailureReasons(result, scenario.expectedFailureReasons, scenario.testCaseId, scenario.description)
      verify(exactly = if (publicProtectionChecker == null) 1 else 0) { cas1Tree.treeIgnoringPpc() }
    }
  }

  private fun ensureScenariosExistForEveryCas1StatusAndAnswerCombination(scenarios: List<PpcScenario>) {
    val answerCombinations = setOf(
      Triple(null, null, null),
      Triple(false, null, null),
      Triple(true, true, null),
      Triple(true, false, true),
      Triple(true, false, false),
    )
    val actualCombinations = scenarios.map {
      it.cas1TreeStatus to Triple(it.isImminentRisk, it.otherMeasuresReduceRisk, it.enhancedSupervisionNeeded)
    }
    val expectedCombinations = Cas1EligibilityTreeStatus.entries.flatMap { status ->
      answerCombinations.map { status to it }
    }
    assertThat(actualCombinations).containsExactlyInAnyOrderElementsOf(expectedCombinations)
  }

  private data class PpcScenario(
    val testCaseId: String,
    val description: String?,
    val cas1TreeStatus: Cas1EligibilityTreeStatus,
    val isImminentRisk: Boolean?,
    val otherMeasuresReduceRisk: Boolean?,
    val enhancedSupervisionNeeded: Boolean?,
    val expectedPpcStatus: PpcEligibilityTreeStatus,
    val expectedFailureReasons: List<FailureReason>,
  )
}
