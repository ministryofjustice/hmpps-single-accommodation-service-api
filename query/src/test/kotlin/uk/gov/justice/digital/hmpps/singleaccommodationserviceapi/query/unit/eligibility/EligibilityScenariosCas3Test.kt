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
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDtrSubmission
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildDutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.commissionedrehabilitativeservices.CrsReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3LatestBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCommissionedRehabilitativeServices
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.CsvReader
import java.time.LocalDate
import java.time.ZoneOffset

class EligibilityScenariosCas3Test : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var cas3Tree: Cas3EligibilityTreeProvider

  @MockitoSpyBean
  private lateinit var cas1Tree: Cas1EligibilityTreeProvider

  fun loadCas3ApplicationScenarios(): List<Cas3ApplicationScenario> {
    val rows = CsvReader().read("/cas3-application-scenarios.csv")

    return rows.flatMapIndexed { idx, row ->
      try {
        val fixtureId = row["testCaseId"]!!
        val cas1Statuses = row.getValue("cas1TreeStatus").expandCas1TreeStatuses()
        val ppcAnswers = row.publicProtectionCheckerAnswers()

        cas1Statuses.map { cas1Status ->
          Cas3ApplicationScenario(
            testCaseId = "$fixtureId-${cas1Status.name}",
            description = row["description"],
            referenceDate = row["referenceDate"]!!.toLocalDate(),
            currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
            expectedCas3Status = requireNotNull(row.getValue("expectedCas3Status")).let(::cas3StatusOf),
            expectedCas3Url = row["expectedCas3Url"]?.takeIf { it.isNotBlank() },
            isEligible = row["isEligible"]!!.lowercase().toBooleanStrict(),
            isStarted = row["isStarted"]!!.lowercase().toBooleanStrict(),
            cas3ApplicationStatus = row["cas3ApplicationStatus"]?.let { Cas3ApplicationStatus.valueOf(it) },
            cas3AssessmentStatus = row["cas3AssessmentStatus"]?.let { Cas3AssessmentStatus.valueOf(it) },
            cas3BookingStatus = row["cas3BookingStatus"]?.let { Cas3BookingStatus.valueOf(it) },
            cas1TreeStatus = cas1Status,
            publicProtectionChecker = ppcAnswers,
            expectedFailureReasons = row.expectedFailureReasons(),
          )
        }
      } catch (e: Exception) {
        throw IllegalStateException("Row $idx failed: $row", e)
      }
    }
  }

  fun loadCas3EligibilityScenarios(): Sequence<Cas3EligibilityScenario> {
    val rows = CsvReader().read("/cas3-eligibility-scenarios.csv")

    return rows.asSequence().mapIndexed { idx, row ->
      sequence {
        try {
          val accommodationTypes = row["currentAccommodationType"].expandCurrentAccommodationType()
          val sexCodes = when (val sexCode = row["sexCode"]) {
            "notM" -> listOf(SexCode.N, SexCode.F, SexCode.NS)
            null -> listOf(null)
            else -> listOf(SexCode.valueOf(sexCode))
          }
          val fixtureId = row["testCaseId"]!!
          val cas1Statuses = row.getValue("cas1TreeStatus").expandCas1TreeStatuses()
          val ppcAnswers = row.publicProtectionCheckerAnswers()
          val expectedCas3Status = requireNotNull(row.getValue("expectedCas3Status")).let(::cas3StatusOf)
          val expectedCas3Url = row["expectedCas3Url"]?.takeIf { it.isNotBlank() }
          val expectedFailureReasons = row.expectedFailureReasons()

          cas1Statuses.forEach { cas1Status ->
            accommodationTypes.forEach { accommodationType ->
              sexCodes.forEach { sexCode ->
                yield(
                  Cas3EligibilityScenario(
                    testCaseId = "$fixtureId-${cas1Status.name}",
                    description = row["description"],
                    referenceDate = row["referenceDate"]!!.toLocalDate(),
                    riskLevel = row["RiskLevel"]?.let { RiskLevel.valueOf(it) },
                    hasNextAccommodation = row["hasNextAccommodation"]!!,
                    currentAccommodationType = accommodationType,
                    currentAccommodationEndDate = row["currentAccommodationEndDate"]?.toLocalDate(),
                    dtrSubmissionDate = row["dtrSubmissionDate"]?.toLocalDate(),
                    crsStatus = row["crsStatus"]?.let { CrsReferralStatus.valueOf(it) },
                    sexCode = sexCode,
                    publicProtectionChecker = ppcAnswers,
                    expectedCas3Status = expectedCas3Status,
                    expectedCas3Url = expectedCas3Url,
                    expectedFailureReasons = expectedFailureReasons,
                    cas1TreeStatus = cas1Status,
                  ),
                )
              }
            }
          }
        } catch (e: Exception) {
          throw IllegalStateException("Row $idx failed: $row", e)
        }
      }
    }.flatten()
  }

  @Test
  fun `should calculate application for cas3 for all scenarios`() {
    val scenarios = loadCas3ApplicationScenarios()
    stubCas1Outcomes()

    runScenarios(scenarios) { s ->
      clearInvocations(cas1Tree)

      clock.setNow(s.referenceDate)

      val cas3Application = s.cas3ApplicationStatus?.let { applicationStatus ->
        buildCas3Application(
          applicationStatus = applicationStatus,
          submittedApplication = if (applicationStatus == Cas3ApplicationStatus.IN_PROGRESS) {
            null
          } else {
            buildCas3SubmittedApplication(
              assessmentStatus = s.cas3AssessmentStatus,
              assessmentRejectionReason = "Rejected".takeIf { s.cas3AssessmentStatus == Cas3AssessmentStatus.REJECTED },
              latestBooking = s.cas3BookingStatus?.let { buildCas3LatestBooking(status = it) },
            )
          },
        )
      }

      val dutyToRefer = buildDutyToReferDto(
        submission = buildDtrSubmission(submissionDate = s.referenceDate),
      )

      val currentAccommodationType = if (s.isEligible) "HMP" else "CAS3"
      val currentAccommodation = buildAccommodationSummaryDto(
        endDate = s.currentAccommodationEndDate,
        type = buildAccommodationTypeDto(code = currentAccommodationType),
      )

      val commissionedRehabilitativeServices = buildCommissionedRehabilitativeServices(
        sentAt = s.referenceDate.atStartOfDay().atOffset(ZoneOffset.UTC),
        status = if (s.isStarted) CrsReferralStatus.LIVE else CrsReferralStatus.WITHDRAWN,
      )

      val data = buildDomainData(
        crn = s.testCaseId,
        tierScore = null,
        sex = SexCode.M,
        currentAccommodation = currentAccommodation,
        nextAccommodations = emptyList(),
        cas3Application = cas3Application,
        dutyToRefer = dutyToRefer,
        commissionedRehabilitativeServices = commissionedRehabilitativeServices,
        currentAccommodationTypeEntity = currentAccommodationType.toAccommodationTypeEntity(),
        roshLevel = buildRoshLevel(code = RiskLevel.LOW.code),
        publicProtectionChecker = s.publicProtectionChecker,
      )

      val result = eligibilityService.evaluate(cas3Tree, data)

      assertScenarioStatus(result, s.expectedCas3Status, ServiceType.CAS3, s.testCaseId, s.description)
      assertScenarioActionStartDate(result, s.currentAccommodationEndDate)

      val expectedUrl = when (s.expectedCas3Url) {
        null -> null
        "/referrals/start" -> CAS3_REFERRAL_START_URL
        "/referrals/{referralId}/full" -> cas3Application?.uiUrl
        else -> error("Unexpected CAS3 application URL: ${s.expectedCas3Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)
      assertScenarioFailureReasons(result, s.expectedFailureReasons, s.testCaseId, s.description)
    }
  }

  @Test
  fun `should calculate eligibility for cas3 for all scenarios`() {
    val scenarios = loadCas3EligibilityScenarios()
    stubCas1Outcomes()

    runScenarios(scenarios) { s ->
      clearInvocations(cas1Tree)

      clock.setNow(s.referenceDate)

      val dutyToRefer = s.dtrSubmissionDate?.let {
        buildDutyToReferDto(
          submission = buildDtrSubmission(submissionDate = it),
        )
      }

      val currentAccommodation = s.currentAccommodationType?.let {
        buildAccommodationSummaryDto(
          endDate = s.currentAccommodationEndDate,
          type = buildAccommodationTypeDto(code = it),
        )
      }

      val currentAccommodationTypeEntity = s.currentAccommodationType?.toAccommodationTypeEntity()

      val commissionedRehabilitativeServices = s.crsStatus?.let {
        buildCommissionedRehabilitativeServices(
          sentAt = s.referenceDate.atStartOfDay().atOffset(ZoneOffset.UTC),
          status = it,
        )
      }

      val nextAccommodations = nextAccommodations(s.hasNextAccommodation.toBoolean())

      val data = buildDomainData(
        crn = s.testCaseId,
        tierScore = null,
        sex = s.sexCode,
        currentAccommodation = currentAccommodation,
        nextAccommodations = nextAccommodations,
        cas3Application = null,
        dutyToRefer = dutyToRefer,
        commissionedRehabilitativeServices = commissionedRehabilitativeServices,
        currentAccommodationTypeEntity = currentAccommodationTypeEntity,
        roshLevel = s.riskLevel?.let { buildRoshLevel(code = it.code) },
        publicProtectionChecker = s.publicProtectionChecker,
      )

      val result = eligibilityService.evaluate(cas3Tree, data)

      assertScenarioStatus(result, s.expectedCas3Status, ServiceType.CAS3, s.testCaseId, s.description)
      assertScenarioActionStartDate(result, s.currentAccommodationEndDate)

      val expectedUrl = when (s.expectedCas3Url) {
        null -> null
        "/referrals/start" -> CAS3_REFERRAL_START_URL
        else -> error("Unexpected CAS3 eligibility URL: ${s.expectedCas3Url}")
      }
      assertThat(result.url).isEqualTo(expectedUrl)
      assertScenarioFailureReasons(result, s.expectedFailureReasons, s.testCaseId, s.description)
    }
  }

  private fun stubCas1Outcomes() {
    stubCas1Tree(cas1Tree) { crn ->
      val status = Cas1EligibilityTreeStatus.valueOf(crn.substringAfterLast('-'))
      status to LocalDate.now(clock)
    }
  }

  data class Cas3EligibilityScenario(
    val testCaseId: String,
    val description: String?,
    val referenceDate: LocalDate,
    val riskLevel: RiskLevel?,
    val hasNextAccommodation: String,
    val currentAccommodationType: String?,
    val currentAccommodationEndDate: LocalDate?,
    val dtrSubmissionDate: LocalDate?,
    val crsStatus: CrsReferralStatus?,
    val expectedCas3Status: Cas3EligibilityTreeStatus,
    val sexCode: SexCode?,
    val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
    val expectedCas3Url: String?,
    val expectedFailureReasons: List<FailureReason>,
    val cas1TreeStatus: Cas1EligibilityTreeStatus,
  )

  data class Cas3ApplicationScenario(
    val testCaseId: String,
    val description: String?,
    val referenceDate: LocalDate,
    val currentAccommodationEndDate: LocalDate?,
    val isEligible: Boolean,
    val isStarted: Boolean,
    val cas3ApplicationStatus: Cas3ApplicationStatus?,
    val cas3AssessmentStatus: Cas3AssessmentStatus?,
    val cas3BookingStatus: Cas3BookingStatus?,
    val cas1TreeStatus: Cas1EligibilityTreeStatus,
    val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
    val expectedCas3Status: Cas3EligibilityTreeStatus,
    val expectedCas3Url: String?,
    val expectedFailureReasons: List<FailureReason>,
  )
}

private fun cas3StatusOf(apiStatusName: String) = Cas3EligibilityTreeStatus.valueOf(apiStatusName.removePrefix("CAS3_"))
