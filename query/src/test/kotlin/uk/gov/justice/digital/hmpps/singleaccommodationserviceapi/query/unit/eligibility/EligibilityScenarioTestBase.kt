package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import io.mockk.every
import io.mockk.excludeRecords
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.AssertionsForClassTypes.fail
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.doReturn
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.junit.jupiter.SpringExtension
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.accommodation.AccommodationSummaryCalculator
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.ApprovedPremisesCachingService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildAccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.AccommodationTypeRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.PublicProtectionCheckerRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.UserService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.sentry.SentryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.config.RulesConfig
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.dutytorefer.DutyToReferQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.EligibilityService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.DeeplinkResolver
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainDataFactory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainDataFactory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.EligibilityOrchestrationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerTransformer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.utils.MutableClock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

const val CAS1_APPLICATION_START_URL = "CAS1_APPLICATION_START_URL"
private const val CAS2_APPLICATION_START_URL = "CAS2_APPLICATION_START_URL#crn"
const val CAS3_REFERRAL_START_URL = "CAS3_REFERRAL_START_URL"
const val CRS_UI_URL = "CRS_UI_URL"

private const val UPCOMING_DAYS = 15L

@ExtendWith(SpringExtension::class)
@ContextConfiguration(classes = [EligibilityScenarioTestBase.TestConfig::class])
@TestPropertySource(properties = ["service.commissioned-rehabilitative-services-ui.base-url=$CRS_UI_URL"])
abstract class EligibilityScenarioTestBase {

  @Configuration
  @ComponentScan(basePackageClasses = [DecisionTreeBuilder::class, DeeplinkResolver::class])
  @Import(
    RulesConfig::class,
    EligibilityService::class,
    DomainDataFactory::class,
    Cas1ApplicationDomainDataFactory::class,
  )
  class TestConfig {
    @Bean
    fun clock(): MutableClock = MutableClock()

    @Bean
    fun sentryService(): SentryService = mockk(relaxed = true)

    @Bean
    fun approvedPremisesCachingService(): ApprovedPremisesCachingService = mockk {
      every { getCas1UrlTemplates() } returns Cas1UrlTemplates(CAS1_APPLICATION_START_URL)
      every { getCas2UrlTemplates() } returns Cas2UrlTemplates(CAS2_APPLICATION_START_URL)
      every { getCas3UrlTemplates() } returns Cas3UrlTemplates(CAS3_REFERRAL_START_URL)
    }

    @Bean
    fun accommodationSummaryCalculator(): AccommodationSummaryCalculator = mockk()

    @Bean
    fun accommodationTypeRepository(): AccommodationTypeRepository = mockk()

    @Bean
    fun caseRepository(): CaseRepository = mockk()

    @Bean
    fun dutyToReferQueryService(): DutyToReferQueryService = mockk()

    @Bean
    fun publicProtectionCheckerRepository(): PublicProtectionCheckerRepository = mockk()

    @Bean
    fun publicProtectionCheckerQueryService(): PublicProtectionCheckerQueryService = mockk()

    @Bean
    fun publicProtectionCheckerTransformer(): PublicProtectionCheckerTransformer = PublicProtectionCheckerTransformer()

    @Bean
    fun userService(): UserService = mockk(relaxed = true)

    @Bean
    fun eligibilityOrchestrationService(): EligibilityOrchestrationService = mockk()
  }

  @Autowired
  protected lateinit var clock: MutableClock

  @Autowired
  protected lateinit var eligibilityService: EligibilityService

  @BeforeEach
  fun resetState() {
    clock.reset()
  }

  private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

  protected fun String.toLocalDate(): LocalDate = LocalDate.parse(this, dateFormatter)

  protected fun Map<String, String?>.publicProtectionCheckerAnswers(): PublicProtectionCheckerAnswersDto? {
    val imminentRisk = this["isImminentRisk"].toNullableStrictBoolean()
    val otherMeasuresReduceRisk = this["otherMeasuresReduceRisk"].toNullableStrictBoolean()
    val enhancedSupervisionNeeded = this["enhancedSupervisionNeeded"].toNullableStrictBoolean()
    if (imminentRisk == null) {
      check(otherMeasuresReduceRisk == null && enhancedSupervisionNeeded == null) {
        "PPC follow-up answers cannot be present without an imminent-risk answer"
      }
      return null
    }

    return buildPublicProtectionCheckerAnswersDto(
      isImminentRisk = imminentRisk,
      otherMeasuresReduceRisk = otherMeasuresReduceRisk,
      enhancedSupervisionNeeded = enhancedSupervisionNeeded,
    )
  }

  protected fun Map<String, String?>.expectedFailureReasons(): List<FailureReason> = this["expectedFailureReasons"]
    ?.takeIf { it.isNotBlank() }
    ?.split(",")
    ?.map { FailureReason.valueOf(it.trim()) }
    ?: emptyList()

  protected fun String.toAccommodationTypeEntity() = buildAccommodationTypeEntity(
    code = this,
    isPrison = this == "HMP",
    isCas1 = this == "A02",
    isCas2 = this == "A10" || this == "A11",
    isCas3 = this == "A17" || this == "CAS3",
  )

  protected fun nextAccommodations(hasNextAccommodation: Boolean) = if (hasNextAccommodation) {
    listOf(buildAccommodationSummaryDto())
  } else {
    emptyList()
  }

  protected fun <S : EligibilityTreeResultStatus> assertScenarioStatus(
    result: EligibilityTreeResult<S>,
    expectedStatus: S,
    serviceType: ServiceType,
    testCaseId: String,
    description: String?,
  ) {
    assertThat(result.serviceStatus)
      .withFailMessage(
        "$testCaseId - $description, Actual Service Status: ${result.serviceStatus}, Expected Service Status: " +
          expectedStatus,
      )
      .isEqualTo(expectedStatus)
    assertThat(result.serviceStatus.service).isEqualTo(serviceType)
  }

  protected fun assertScenarioActionStartDate(
    result: EligibilityTreeResult<*>,
    currentAccommodationEndDate: LocalDate?,
  ) {
    assertThat(result.actionStartDate).isEqualTo(
      if (result.serviceStatus.isUpcoming) {
        currentAccommodationEndDate?.minusDays(UPCOMING_DAYS)
      } else {
        null
      },
    )
  }

  protected fun assertScenarioFailureReasons(
    result: EligibilityTreeResult<*>,
    expectedFailureReasons: List<FailureReason>,
    testCaseId: String,
    description: String?,
  ) {
    assertThat(result.failureReasons)
      .withFailMessage(
        "$testCaseId - $description, Actual Failure reasons: ${result.failureReasons}, Expected Failure reasons: " +
          expectedFailureReasons,
      )
      .containsExactlyInAnyOrderElementsOf(expectedFailureReasons)
  }

  protected fun stubCas1Tree(
    cas1Tree: Cas1EligibilityTreeProvider,
    outcomeForCrn: (String) -> Pair<Cas1EligibilityTreeStatus, LocalDate>,
  ) {
    val node = mockk<DecisionNode<DomainData, Cas1EligibilityTreeStatus>>()
    every { node.eval(any()) } answers {
      val context = firstArg<EvaluationContext<Cas1EligibilityTreeStatus, DomainData>>()
      val (status, referenceDate) = outcomeForCrn(context.data.crn)
      EligibilityTreeResult(
        serviceStatus = status,
        actionStartDate = referenceDate.takeIf { status.isUpcoming },
      )
    }
    excludeRecords { node.eval(any()) }
    doReturn(node).`when`(cas1Tree).treeIgnoringPpc()
  }

  protected fun String.expandCas1TreeStatuses(): List<Cas1EligibilityTreeStatus> {
    val ppcFreeStatuses = Cas1EligibilityTreeStatus.entries - Cas1EligibilityTreeStatus.HIDE
    val startableStatuses = listOf(
      Cas1EligibilityTreeStatus.UPCOMING,
      Cas1EligibilityTreeStatus.NOT_STARTED,
      Cas1EligibilityTreeStatus.APPLICATION_REJECTED,
    )
    return when (this) {
      "upcomingOrStartable" -> startableStatuses
      "notUpcomingOrStartable" -> ppcFreeStatuses - startableStatuses.toSet()
      "anyExceptHide" -> ppcFreeStatuses
      else -> listOf(Cas1EligibilityTreeStatus.valueOf(removePrefix("CAS1_")))
    }
  }

  protected fun String?.expandCurrentAccommodationType(): List<String?> = when (this) {
    "A10-A11" -> listOf("A10", "A11")
    "notPrisonCas1OrCas2" -> "notPrisonOrCas1".expandCurrentAccommodationType()
      .filterNot { it == "A10" || it == "A11" }

    "notPrisonOrCas1" -> listOf(
      "A16",
      "A10",
      "A11",
      "A17",
      "A07B",
      "A07A",
      "A14",
      "A13",
      "A08A",
      "A08C",
      "A08",
      "A01A",
      "A15",
      "A12",
      "A01C",
      "A01D",
      "A04",
      "A03",
    )

    else -> listOf(this)
  }

  protected fun <T> runScenarios(
    scenarios: Iterable<T>,
    run: (T) -> Unit,
  ) {
    val failures = mutableListOf<String>()

    scenarios.forEach { scenario ->
      try {
        run(scenario)
      } catch (ex: AssertionError) {
        failures += """
        Scenario failed:
        scenario: $scenario
        error: ${ex.message}
        """.trimIndent()
      } catch (ex: Exception) {
        failures += """
        Scenario errored:
        scenario: $scenario
        error: ${ex::class.simpleName}: ${ex.message}
        """.trimIndent()
      }
    }

    if (failures.isNotEmpty()) {
      fail(
        """
      Scenario failures: ${failures.size}

      ${failures.joinToString("\n\n")}
        """.trimIndent(),
      )
    }
  }

  protected fun <T> runScenarios(
    scenarios: Sequence<T>,
    run: (T) -> Unit,
  ) = runScenarios(scenarios.asIterable(), run)
}

private fun String?.toNullableStrictBoolean(): Boolean? = this
  ?.takeIf { it.isNotBlank() }
  ?.toBooleanStrict()
