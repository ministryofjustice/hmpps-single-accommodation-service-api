package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.RiskLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationTypeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildAccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.CAS1_UPCOMING_WEEKS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.CsvReader
import java.time.LocalDate

class EligibilityScenariosCas1Test : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var cas1Tree: Cas1EligibilityTreeProvider

  fun loadCas1EligibilityScenarios(): List<Cas1EligibilityScenario> {
    val rows = CsvReader().read("/cas1-eligibility-scenarios.csv")

    return rows.flatMapIndexed { idx, row ->
      try {
        expandCas1EligibilityScenario(row)
      } catch (e: Exception) {
        throw IllegalStateException("Row $idx failed: $row", e)
      }
    }
  }

  private fun expandCas1EligibilityScenario(row: Map<String, String>): List<Cas1EligibilityScenario> {
    val accommodationTypes = row["currentAccommodationType"].expandCurrentAccommodationType()
    val publicProtectionChecker = buildPublicProtectionChecker(row)
    val sexCodes = expandSexCode(row.getValue("sex"))
    val riskLevels = expandRiskLevel(row.getValue("RiskLevel"))
    val tierScores = expandTierScore(row.getValue("tierScore"))

    return accommodationTypes.flatMap { accommodationType ->
      sexCodes.flatMap { sexCode ->
        riskLevels.flatMap { riskLevel ->
          tierScores.map { tierScore ->
            buildCas1EligibilityScenario(
              row,
              accommodationType,
              sexCode,
              riskLevel,
              tierScore,
              publicProtectionChecker,
            )
          }
        }
      }
    }
  }

  private fun buildPublicProtectionChecker(row: Map<String, String>): PublicProtectionCheckerAnswersDto? {
    val isImminentRisk = row.getValue("isImminentRisk")?.toBooleanStrict()
    val otherMeasuresReduceRisk = row.getValue("otherMeasuresReduceRisk")?.toBooleanStrict()
    val enhancedSupervisionNeeded = row.getValue("enhancedSupervisionNeeded")?.toBooleanStrict()
    require(isImminentRisk != null || (otherMeasuresReduceRisk == null && enhancedSupervisionNeeded == null)) {
      "Follow-up PPC answers require isImminentRisk"
    }
    return isImminentRisk?.let {
      buildPublicProtectionCheckerAnswersDto(
        isImminentRisk = it,
        otherMeasuresReduceRisk = otherMeasuresReduceRisk,
        enhancedSupervisionNeeded = enhancedSupervisionNeeded,
      )
    }
  }

  private fun expandSexCode(value: String): List<SexCode?> = when (value) {
    "M" -> listOf(SexCode.M)
    "notM" -> listOf(null, SexCode.F, SexCode.N, SexCode.NS)
    else -> error("Expected M or notM for sex, got $value")
  }

  private fun expandRiskLevel(value: String): List<RiskLevel?> = when (value) {
    "true" -> RiskLevel.entries
    "false" -> listOf(null)
    else -> error("Expected true or false for RiskLevel, got $value")
  }

  private fun expandTierScore(value: String): List<String?> = when (value) {
    "aToC" -> listOf("A", "B", "C")
    "D" -> listOf("D")
    "eToG" -> listOf("E", "F", "G")
    "missingOrNotSupervised" -> listOf(null, "MISSING", "NOT_SUPERVISED")
    else -> error("Expected a tier group, got $value")
  }

  private fun buildCas1EligibilityScenario(
    row: Map<String, String>,
    accommodationType: String?,
    sexCode: SexCode?,
    riskLevel: RiskLevel?,
    tierScore: String?,
    publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
  ) = Cas1EligibilityScenario(
    testCaseId = row["testCaseId"]!!,
    description = row["description"],
    referenceDate = row["referenceDate"]!!.toLocalDate(),
    riskLevel = riskLevel,
    sex = sexCode,
    tierScore = tierScore,
    currentAccommodationType = accommodationType,
    currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
    publicProtectionChecker = publicProtectionChecker,
    expectedCas1Status = row["expectedCas1Status"]?.let(::cas1StatusOf),
    expectedCas1Url = row["expectedCas1Url"],
    expectedFailureReasons = row["expectedFailureReasons"]
      ?.takeIf { it.isNotBlank() }
      ?.split(",")
      ?.map { FailureReason.valueOf(it.trim()) }
      ?: emptyList(),
  )

  fun loadCas1ApplicationScenarios(): List<Cas1ApplicationScenario> = CsvReader()
    .read("/cas1-application-scenarios.csv")
    .mapIndexed { idx, row ->
      try {
        Cas1ApplicationScenario(
          testCaseId = row["testCaseId"]!!,
          description = row["description"],
          referenceDate = row["referenceDate"]!!.toLocalDate(),
          currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
          isEligible = row["isEligible"]!!.lowercase().toBooleanStrict(),
          cas1ActiveApplicationStatus = row["cas1ActiveApplicationStatus"]?.let { Cas1ApplicationStatus.valueOf(it) },
          isCurrentOutcomeStatusExpired = row["isCurrentOutcomeStatusExpired"]!!.lowercase().toBooleanStrict(),
          cas1RequestForPlacementStatus = row["cas1RequestForPlacementStatus"]?.let {
            Cas1RequestForPlacementStatus.valueOf(it)
          },
          cas1PlacementStatus = row["cas1PlacementStatus"]?.let { Cas1PlacementStatus.valueOf(it) },
          expectedCas1Status = row["expectedCas1Status"]?.let(::cas1StatusOf),
          expectedCas1Url = row["expectedCas1Url"],
        )
      } catch (e: Exception) {
        throw IllegalStateException("Row $idx failed: $row", e)
      }
    }

  @Test
  fun `should calculate eligibility for cas1 for all scenarios`() {
    runScenarios(loadCas1EligibilityScenarios()) { s ->

      clock.setNow(s.referenceDate)

      val currentAccommodation = s.currentAccommodationType?.let {
        buildAccommodationSummaryDto(
          type = buildAccommodationTypeDto(code = it),
          endDate = s.currentAccommodationEndDate,
        )
      }

      val currentAccommodationTypeEntity = s.currentAccommodationType?.let {
        buildAccommodationTypeEntity(
          code = it,
          isPrison = it == "HMP",
          isCas1 = it == "A02",
        )
      }

      val data = buildDomainData(
        crn = s.testCaseId,
        tierScore = s.tierScore,
        sex = s.sex,
        currentAccommodation = currentAccommodation,
        currentAccommodationTypeEntity = currentAccommodationTypeEntity,
        cas1Application = buildCas1ApplicationDomainData(
          activeApplication = null,
          currentOutcomeApplication = null,
          currentOutcome = null,
          historyExcludingCurrentOutcome = emptyList(),
        ),
        roshLevel = s.riskLevel?.let { buildRoshLevel(code = it.code) },
        publicProtectionChecker = s.publicProtectionChecker,
      )

      val result = eligibilityService.evaluate(cas1Tree, data)

      assertThat(result.serviceStatus)
        .withFailMessage(
          "${s.testCaseId} - ${s.description}, Actual Service Status: ${result.serviceStatus}, Expected Service " +
            "Status: ${s.expectedCas1Status}",
        )
        .isEqualTo(s.expectedCas1Status)

      assertThat(result.actionStartDate).isEqualTo(
        if (result.serviceStatus.isUpcoming) {
          s.currentAccommodationEndDate?.minusWeeks(CAS1_UPCOMING_WEEKS)
        } else {
          null
        },
      )
      assertThat(result.serviceStatus.service).isEqualTo(ServiceType.CAS1)
      val expectedUrl = when (s.expectedCas1Url) {
        null -> null
        "/applications/start" -> CAS1_APPLICATION_START_URL
        else -> error("Unexpected CAS1 eligibility URL: ${s.expectedCas1Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)

      assertThat(result.failureReasons)
        .withFailMessage(
          "${s.testCaseId} - ${s.description}, Actual Failure reasons: ${result.failureReasons}, Expected Failure " +
            "reasons: ${s.expectedFailureReasons}",
        )
        .containsExactlyInAnyOrderElementsOf(s.expectedFailureReasons)
    }
  }

  @Test
  @Suppress("LongMethod")
  fun `should calculate application for cas1 for all scenarios`() {
    val scenarios = loadCas1ApplicationScenarios()

    runScenarios(scenarios) { s ->
      clock.setNow(s.referenceDate)

      val activeApplication = s.cas1ActiveApplicationStatus?.let {
        buildCas1ApplicationV2(
          status = it,
          submittedApplication = buildCas1SubmittedApplication(),
        )
      }

      val currentOutcomeApplication = currentOutcomeApplication(s, activeApplication)

      val requestForPlacement = if (s.cas1RequestForPlacementStatus != null || s.cas1PlacementStatus != null) {
        buildCas1ExternalRequestForPlacementOutcomeDto(
          applicationId = requireNotNull(currentOutcomeApplication).id,
          requestForPlacement = buildCas1RequestForPlacementSummaryV2(
            status = s.cas1RequestForPlacementStatus!!,
          ),
          placement = s.cas1PlacementStatus?.let { status -> buildCas1PlacementV2(status = status) },
        )
      } else {
        null
      }

      val cas1ApplicationDomainData = buildCas1ApplicationDomainData(
        activeApplication = activeApplication,
        currentOutcomeApplication = currentOutcomeApplication,
        currentOutcome = requestForPlacement,
        historyExcludingCurrentOutcome = emptyList(),
      )

      val data = buildDomainData(
        crn = s.testCaseId,
        tierScore = if (s.isEligible) "A" else "D",
        sex = SexCode.M,
        currentAccommodation = buildAccommodationSummaryDto(
          type = buildAccommodationTypeDto(code = "A02"),
          endDate = s.currentAccommodationEndDate,
        ),
        currentAccommodationTypeEntity = buildAccommodationTypeEntity(code = "A02", isCas1 = true),
        cas1Application = cas1ApplicationDomainData,
        roshLevel = buildRoshLevel(code = RiskLevel.LOW.code),
        publicProtectionChecker = buildPublicProtectionCheckerAnswersDto(
          isImminentRisk = true,
          otherMeasuresReduceRisk = false,
          enhancedSupervisionNeeded = true,
        ),
      )

      val result = eligibilityService.evaluate(cas1Tree, data)

      assertThat(result.serviceStatus)
        .withFailMessage(
          "${s.testCaseId} - ${s.description} (outcome application expired: ${s.isCurrentOutcomeStatusExpired}), " +
            "Actual Service Status: ${result.serviceStatus}, Expected Service " +
            "Status: ${s.expectedCas1Status}",
        )
        .isEqualTo(s.expectedCas1Status)
      assertThat(result.actionStartDate).isEqualTo(
        if (result.serviceStatus.isUpcoming) {
          s.currentAccommodationEndDate?.minusWeeks(CAS1_UPCOMING_WEEKS)
        } else {
          null
        },
      )
      assertThat(result.serviceStatus.service).isEqualTo(ServiceType.CAS1)
      val expectedUrl = when (s.expectedCas1Url) {
        null -> null
        "/applications/start" -> CAS1_APPLICATION_START_URL
        "/applications/{applicationId}" -> {
          val linksToExpiredOutcome = s.expectedCas1Status in listOf(
            Cas1EligibilityTreeStatus.ARRIVED,
            Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_SUBMITTED,
            Cas1EligibilityTreeStatus.PLACEMENT_BOOKED,
          )
          currentOutcomeApplication
            ?.takeIf { !s.isCurrentOutcomeStatusExpired || linksToExpiredOutcome }
            ?.uiUrl
            ?: activeApplication?.uiUrl
        }
        else -> error("Unexpected CAS1 application URL: ${s.expectedCas1Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)
    }
  }

  private fun currentOutcomeApplication(
    scenario: Cas1ApplicationScenario,
    activeApplication: Cas1ApplicationV2?,
  ): Cas1ApplicationV2? = when {
    scenario.cas1RequestForPlacementStatus == null -> null
    scenario.isCurrentOutcomeStatusExpired -> buildCas1ApplicationV2(
      status = Cas1ApplicationStatus.EXPIRED,
      submittedApplication = buildCas1SubmittedApplication(),
    )

    else -> activeApplication?.takeUnless { it.status == Cas1ApplicationStatus.EXPIRED }
      ?: buildCas1ApplicationV2(submittedApplication = buildCas1SubmittedApplication())
  }

  data class Cas1EligibilityScenario(
    val testCaseId: String,
    val description: String?,
    val referenceDate: LocalDate,
    val riskLevel: RiskLevel?,
    val sex: SexCode?,
    val tierScore: String?,
    val currentAccommodationType: String?,
    val currentAccommodationEndDate: LocalDate?,
    val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
    val expectedCas1Status: Cas1EligibilityTreeStatus?,
    val expectedCas1Url: String?,
    val expectedFailureReasons: List<FailureReason>,
  )

  data class Cas1ApplicationScenario(
    val testCaseId: String,
    val description: String?,
    val referenceDate: LocalDate,
    val currentAccommodationEndDate: LocalDate?,
    val isEligible: Boolean,
    val cas1ActiveApplicationStatus: Cas1ApplicationStatus?,
    val isCurrentOutcomeStatusExpired: Boolean,
    val cas1RequestForPlacementStatus: Cas1RequestForPlacementStatus?,
    val cas1PlacementStatus: Cas1PlacementStatus?,
    val expectedCas1Status: Cas1EligibilityTreeStatus?,
    val expectedCas1Url: String?,
  )
}

private fun cas1StatusOf(apiStatusName: String) = Cas1EligibilityTreeStatus.valueOf(apiStatusName.removePrefix("CAS1_"))
