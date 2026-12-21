package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ApiResponseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.EligibilityV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_CASE_SUMMARY
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_2_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_PREMISES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.PublicProtectionCheckerEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.DeeplinkResolver
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.CrsEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PaEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.toPaEligibilityInput
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainDataFactory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.EligibilityOrchestrationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.toFailedEligibilityDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.output.EligibilityTransformer.toServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerTransformer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.shared.ApiResponseTransformer.toApiResponseDto

@Service
class EligibilityService(
  private val domainDataFactory: DomainDataFactory,
  private val caseRepository: CaseRepository,
  private val eligibilityOrchestrationService: EligibilityOrchestrationService,
  private val deeplinkResolver: DeeplinkResolver,
  private val cas1Tree: Cas1EligibilityTreeProvider,
  private val cas2Tree: Cas2EligibilityTreeProvider,
  private val cas3Tree: Cas3EligibilityTreeProvider,
  private val dtrTree: DtrEligibilityTreeProvider,
  private val crsTree: CrsEligibilityTreeProvider,
  private val paTree: PaEligibilityTreeProvider,
  private val ppcTree: PpcEligibilityTreeProvider,
  private val publicProtectionCheckerTransformer: PublicProtectionCheckerTransformer,
) {
  private val log = LoggerFactory.getLogger(this::class.java)

  fun getEligibilityV2(crn: String): ApiResponseDto<EligibilityV2Dto> {
    log.debug("Calculating eligibility for CRN: {} using external APIs", crn)

    val caseEntity = caseRepository.findByCrn(crn)
    val prisonNumber = caseEntity?.latestPrisonNumber()

    val eligibilityOrchestrationDto = eligibilityOrchestrationService.getData(crn, prisonNumber)

    val casCallKeysWith404Failures = setOf(
      GET_CAS_1_CASE_SUMMARY,
      GET_CAS_2_CURRENT_APPLICATION,
      GET_CAS_3_CURRENT_APPLICATION,
      GET_CAS_3_CURRENT_PREMISES,
    )

    val failuresRelevantToRulesEngine = eligibilityOrchestrationDto.upstreamFailures
      .filter { it.errorDetail.httpStatus != HttpStatus.NOT_FOUND || it.callKey in casCallKeysWith404Failures }
    if (failuresRelevantToRulesEngine.isNotEmpty()) {
      log.error("Eligibility upstream failures for CRN {}: {}", crn, failuresRelevantToRulesEngine)

      val failedEligibilityDto = toFailedEligibilityDto(crn)

      return toApiResponseDto(data = failedEligibilityDto, upstreamFailures = failuresRelevantToRulesEngine)
    }

    val data = domainDataFactory.buildDomainData(crn, eligibilityOrchestrationDto.data, caseEntity)
    val eligibility = getEligibility(data)

    return toApiResponseDto(data = eligibility)
  }

  fun getEligibility(data: DomainData): EligibilityV2Dto {
    log.debug(
      "Eligibility input data: crn={}, tierScore={}, sex={}, currentAccommodationEndDate={}, " +
        "currentAccommodationStatus={}, currentAccommodationType={}, nextAccommodationsSize={}",
      data.crn,
      data.tierScore,
      data.sex,
      data.currentAccommodation?.endDate,
      data.currentAccommodation?.status?.description,
      data.currentAccommodation?.type?.description,
      data.nextAccommodations.size,
    )

    val cas1 = evaluate("CAS1", data, cas1Tree)
    val cas2 = evaluate("CAS2", data, cas2Tree)
    val cas3 = evaluate("CAS3", data, cas3Tree)
    val crs = evaluate("CRS", data, crsTree)
    val dtr = evaluate("DTR", data, dtrTree)
    val pa = evaluate("PA", data, paTree, data.toPaEligibilityInput())
    val ppc = evaluate("PPC", data, ppcTree)

    return EligibilityTransformer.toEligibilityDto(
      crn = data.crn,
      cas1 = cas1,
      cas2 = cas2,
      cas3 = cas3,
      dtr = dtr,
      crs = crs,
      pa = pa,
      ppc = ppc,
      data = data,
    ).also { log.debug("Eligibility result for CRN {}: {}", data.crn, it) }
  }

  fun getEligibility(crn: String, publicProtectionChecker: PublicProtectionCheckerEntity): ServiceResultV2 {
    val data = DomainData(
      crn = crn,
      tierScore = null,
      dob = null,
      sex = null,
      roshLevel = null,
      currentAccommodation = null,
      currentAccommodationTypeEntity = null,
      nextAccommodations = emptyList(),
      cas1Application = Cas1ApplicationDomainData(
        activeApplication = null,
        currentOutcomeApplication = null,
        currentOutcome = null,
        historyExcludingCurrentOutcome = emptyList(),
      ),
      cas2Application = null,
      cas3Application = null,
      dutyToRefer = null,
      commissionedRehabilitativeServices = null,
      sexualOffenceRegistrations = null,
      publicProtectionChecker = publicProtectionCheckerTransformer.toPublicProtectionCheckerAnswersDto(
        publicProtectionChecker,
      ),
    )
    return toServiceResultV2(evaluate("PPC", data, ppcTree))
  }

  internal fun <S : EligibilityTreeResultStatus> evaluate(
    provider: EligibilityTreeProvider<DomainData, S>,
    data: DomainData,
  ): EligibilityTreeResult<S> = evaluate(provider, data, data)

  internal fun <I, S : EligibilityTreeResultStatus> evaluate(
    provider: EligibilityTreeProvider<I, S>,
    data: DomainData,
    input: I,
  ): EligibilityTreeResult<S> {
    val result = provider.tree().eval(provider.initialContext(input))
    return deeplinkResolver.resolve(result, data)
  }

  private fun <S : EligibilityTreeResultStatus> evaluate(
    line: String,
    data: DomainData,
    provider: EligibilityTreeProvider<DomainData, S>,
  ): EligibilityTreeResult<S> = evaluate(line, data, provider, data)

  private fun <I, S : EligibilityTreeResultStatus> evaluate(
    line: String,
    data: DomainData,
    provider: EligibilityTreeProvider<I, S>,
    input: I,
  ): EligibilityTreeResult<S> {
    log.debug("Calculating {} eligibility for CRN: {}}", line, data.crn)
    return evaluate(provider, data, input).also {
      log.debug(
        "$line Service Result for CRN ${data.crn}: serviceStatus={}",
        it.serviceStatus,
      )
    }
  }
}
