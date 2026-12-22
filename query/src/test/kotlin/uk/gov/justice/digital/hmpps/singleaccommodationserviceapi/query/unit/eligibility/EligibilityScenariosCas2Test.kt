package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.clearInvocations
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.RiskLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationTypeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildAccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2MarkedAsArrived
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2SubmittedApplicationSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildSexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.CsvReader
import java.time.LocalDate
import java.time.ZoneOffset

class EligibilityScenariosCas2Test : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var cas2Tree: Cas2EligibilityTreeProvider

  @MockitoSpyBean
  private lateinit var cas1Tree: Cas1EligibilityTreeProvider

  fun loadCas2EligibilityScenarios(): List<Cas2EligibilityScenario> {
    val rows = CsvReader().read("/cas2-eligibility-scenarios.csv")

    return rows.flatMapIndexed { idx, row ->

      val accommodationTypes = row["currentAccommodationType"].expandCurrentAccommodationType()
      val tierScores = row["tierScore"].expandTierScore()

      try {
        val fixtureId = requireNotNull(row.getValue("testCaseId"))
        val cas1Statuses = requireNotNull(row.getValue("cas1TreeStatus")).expandCas1TreeStatuses()
        val ppcAnswers = row.publicProtectionCheckerAnswers()
        val expectedFailureReasons = row.expectedFailureReasons()

        cas1Statuses.flatMapIndexed { index, cas1Status ->
          val caseId = "$fixtureId-${index + 1}"

          accommodationTypes.flatMap { accommodationType ->
            tierScores.map { tierScore ->
              Cas2EligibilityScenario(
                testCaseId = caseId,
                description = row["description"],
                referenceDate = row["referenceDate"]!!.toLocalDate(),
                riskLevel = row["RiskLevel"]?.let { RiskLevel.valueOf(it) },
                hasNextAccommodation = row["hasNextAccommodation"]!!,
                currentAccommodationType = accommodationType,
                currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
                tierScore = tierScore,
                expectedCas2Status = requireNotNull(row.getValue("expectedCas2Status")).let(::cas2StatusOf),
                expectedCas2Url = row["expectedCas2Url"]?.takeIf { it.isNotBlank() },
                u18 = row["u18"]?.toBoolean(),
                hasSexualOffenceRegistrations = row["hasSexualOffenceRegistrations"]!!.lowercase().toBooleanStrict(),
                expectedFailureReasons = expectedFailureReasons,
                cas1TreeStatus = cas1Status,
                publicProtectionChecker = ppcAnswers,
              )
            }
          }
        }
      } catch (e: Exception) {
        throw IllegalStateException("Row $idx failed: $row", e)
      }
    }
  }

  fun loadCas2ApplicationScenarios(): List<Cas2ApplicationScenario> {
    val rows = CsvReader().read("/cas2-application-scenarios.csv")

    return rows.flatMapIndexed { idx, row ->
      try {
        val applicationStatuses = row["cas2ApplicationStatus"].expandCas2ApplicationStatus()
        val cas1Statuses = requireNotNull(row.getValue("cas1TreeStatus")).expandCas1TreeStatuses()
        val ppcAnswers = row.publicProtectionCheckerAnswers()
        val fixtureId = requireNotNull(row.getValue("testCaseId"))

        applicationStatuses.flatMap { applicationStatus ->
          cas1Statuses.map { cas1Status -> applicationStatus to cas1Status }
        }.mapIndexed { index, (applicationStatus, cas1Status) ->
          Cas2ApplicationScenario(
            testCaseId = "$fixtureId-${index + 1}",
            description = row["description"],
            referenceDate = row["referenceDate"]!!.toLocalDate(),
            currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
            isEligible = row["isEligible"]!!.lowercase().toBooleanStrict(),
            submittedAt = row["submittedAt"]?.toLocalDate(),
            cas2ApplicationStatus = applicationStatus,
            cas1TreeStatus = cas1Status,
            publicProtectionChecker = ppcAnswers,
            expectedCas2Status = requireNotNull(row.getValue("expectedCas2Status")).let(::cas2StatusOf),
            expectedCas2Url = row["expectedCas2Url"]?.takeIf { it.isNotBlank() },
            markedAsArrived = row["markedAsArrived"]!!.toBoolean(),
            expectedFailureReasons = row.expectedFailureReasons(),
          )
        }
      } catch (e: Exception) {
        throw IllegalStateException("Row $idx failed: $row", e)
      }
    }
  }

  private fun String?.expandCas2ApplicationStatus() = when (this) {
    "any" -> Cas2AssessmentStatus.entries.toList()
    null -> listOf(null)
    else -> listOf(Cas2AssessmentStatus.forValue(this))
  }

  private fun String?.expandTierScore() = when (this) {
    "B-C" -> listOf("B", "C")
    "NOT-B-OR-C" -> listOf("A", "D", "E", "F", "G", "MISSING", "NOT_SUPERVISED")
    else -> listOf(this)
  }

  @Test
  fun `should calculate eligibility for cas2 for all scenarios`() {
    val scenarios = loadCas2EligibilityScenarios()
    stubCas1EligibilityOutcomes(scenarios)

    runScenarios(scenarios) { s ->
      clearInvocations(cas1Tree)

      clock.setNow(s.referenceDate)

      val currentAccommodation = s.currentAccommodationType?.let {
        buildAccommodationSummaryDto(
          endDate = s.currentAccommodationEndDate,
          type = buildAccommodationTypeDto(
            code = s.currentAccommodationType,
          ),
        )
      }

      val nextAccommodations = nextAccommodations(s.hasNextAccommodation.toBoolean())

      val aged18 = LocalDate.now(clock).minusYears(18)
      val under18 = LocalDate.now(clock).minusYears(18).plusDays(1)

      val data = buildDomainData(
        crn = s.testCaseId,
        currentAccommodation = currentAccommodation,
        nextAccommodations = nextAccommodations,
        cas2Application = null,
        currentAccommodationTypeEntity = s.currentAccommodationType?.toAccommodationTypeEntity(),
        dob = if (s.u18 == null) {
          null
        } else if (s.u18) {
          under18
        } else {
          aged18
        },
        tierScore = s.tierScore,
        sexualOffenceRegistrations = if (s.hasSexualOffenceRegistrations) {
          buildSexualOffenceRegistrations(crn = s.testCaseId)
        } else {
          null
        },
        roshLevel = s.riskLevel?.let { buildRoshLevel(code = it.code) },
        publicProtectionChecker = s.publicProtectionChecker,
      )

      val result = eligibilityService.evaluate(cas2Tree, data)

      assertScenarioStatus(result, s.expectedCas2Status, ServiceType.CAS2, s.testCaseId, s.description)
      assertScenarioActionStartDate(result, s.currentAccommodationEndDate)
      val expectedUrl = when (s.expectedCas2Url) {
        null -> null
        "/applications/start" -> "CAS2_APPLICATION_START_URL${s.testCaseId}"
        else -> error("Unexpected CAS2 eligibility URL: ${s.expectedCas2Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)

      assertScenarioFailureReasons(result, s.expectedFailureReasons, s.testCaseId, s.description)
    }
  }

  @Test
  fun `should calculate application for cas2 for all scenarios`() {
    val scenarios = loadCas2ApplicationScenarios()
    stubCas1ApplicationOutcomes(scenarios)
    runScenarios(scenarios) { s ->
      clearInvocations(cas1Tree)

      clock.setNow(s.referenceDate)

      val cas2Application = buildCas2Application(
        submittedApplication = if (s.submittedAt != null) {
          buildCas2SubmittedApplicationSummary(
            latestAssessmentStatus = s.cas2ApplicationStatus,
            markedArrived = if (s.markedAsArrived) {
              buildCas2MarkedAsArrived(
                dateTime = s.submittedAt.atStartOfDay().toInstant(ZoneOffset.UTC),
                arrivedByUsername = "testTester@gov.uk",
              )
            } else {
              null
            },
            submittedAt = s.submittedAt.atStartOfDay().atOffset(ZoneOffset.UTC),
            cancelledReason = if (s.cas2ApplicationStatus == Cas2AssessmentStatus.CANCELLED) {
              "cancelled reason"
            } else {
              null
            },
            offerDeclinedReason = if (s.cas2ApplicationStatus == Cas2AssessmentStatus.OFFER_DECLINED) {
              "offerDeclined reason"
            } else {
              null
            },
          )
        } else {
          null
        },
      )

      val data = buildDomainData(
        crn = s.testCaseId,
        currentAccommodation = buildAccommodationSummaryDto(
          endDate = s.currentAccommodationEndDate,
          type = buildAccommodationTypeDto(
            code = "A02",
          ),
        ),
        nextAccommodations = emptyList(),
        cas2Application = buildCas2ApplicationDomainData(
          application = cas2Application,
          staffNameMarkedAsArrived = if (s.markedAsArrived) {
            "Test Tester"
          } else {
            null
          },
        ),
        currentAccommodationTypeEntity = buildAccommodationTypeEntity(
          code = "A02",
          isCas1 = true,
          isCas2 = !s.isEligible,
        ),
        dob = LocalDate.now(clock).minusYears(18),
        tierScore = "B",
        sexualOffenceRegistrations = null,
        roshLevel = buildRoshLevel(code = RiskLevel.HIGH.code),
        publicProtectionChecker = s.publicProtectionChecker,
      )

      val result = eligibilityService.evaluate(cas2Tree, data)

      assertScenarioStatus(result, s.expectedCas2Status, ServiceType.CAS2, s.testCaseId, s.description)
      assertScenarioActionStartDate(result, s.currentAccommodationEndDate)
      val expectedUrl = when (s.expectedCas2Url) {
        null -> null
        "/applications/start" -> "CAS2_APPLICATION_START_URL${s.testCaseId}"
        "/applications/{applicationId}" -> cas2Application.uiUrl
        else -> error("Unexpected CAS2 application URL: ${s.expectedCas2Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)
      assertScenarioFailureReasons(result, s.expectedFailureReasons, s.testCaseId, s.description)
    }
  }

  private fun stubCas1ApplicationOutcomes(scenarios: List<Cas2ApplicationScenario>) {
    val scenariosById = scenarios.associateBy { it.testCaseId }
    check(scenariosById.size == scenarios.size) { "Expanded CAS2 application scenario IDs must be unique" }
    stubCas1Tree(cas1Tree) { crn ->
      val scenario = scenariosById.getValue(crn)
      scenario.cas1TreeStatus to scenario.referenceDate
    }
  }

  private fun stubCas1EligibilityOutcomes(scenarios: List<Cas2EligibilityScenario>) {
    val scenariosByCrn = scenarios
      .groupBy { it.testCaseId }
      .mapValues { (crn, matchingScenarios) ->
        val outcomes = matchingScenarios.map { it.cas1TreeStatus to it.referenceDate }.distinct()
        check(outcomes.size == 1) { "Expanded CAS2 eligibility scenarios for $crn must have one CAS1 outcome" }
        matchingScenarios.first()
      }

    stubCas1Tree(cas1Tree) { crn ->
      val scenario = scenariosByCrn.getValue(crn)
      scenario.cas1TreeStatus to scenario.referenceDate
    }
  }

  data class Cas2EligibilityScenario(
    val testCaseId: String,
    val description: String?,
    val hasNextAccommodation: String,
    val tierScore: String?,
    val referenceDate: LocalDate,
    val riskLevel: RiskLevel?,
    val currentAccommodationType: String?,
    val currentAccommodationEndDate: LocalDate?,
    val u18: Boolean?,
    val hasSexualOffenceRegistrations: Boolean,
    val expectedFailureReasons: List<FailureReason>,
    val cas1TreeStatus: Cas1EligibilityTreeStatus,
    val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
    val expectedCas2Status: Cas2EligibilityTreeStatus,
    val expectedCas2Url: String?,
  )

  data class Cas2ApplicationScenario(
    val testCaseId: String,
    val description: String?,
    val referenceDate: LocalDate,
    val currentAccommodationEndDate: LocalDate?,
    val isEligible: Boolean,
    val submittedAt: LocalDate?,
    val cas2ApplicationStatus: Cas2AssessmentStatus?,
    val cas1TreeStatus: Cas1EligibilityTreeStatus,
    val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
    val expectedCas2Status: Cas2EligibilityTreeStatus,
    val expectedCas2Url: String?,
    val markedAsArrived: Boolean,
    val expectedFailureReasons: List<FailureReason>,
  )
}

private fun cas2StatusOf(apiStatusName: String) = Cas2EligibilityTreeStatus.valueOf(apiStatusName.removePrefix("CAS2_"))
