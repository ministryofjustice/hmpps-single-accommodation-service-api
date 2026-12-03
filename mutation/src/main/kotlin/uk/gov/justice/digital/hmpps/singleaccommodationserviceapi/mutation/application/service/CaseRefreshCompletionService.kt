package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.AggregatorService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.OrchestrationResultDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.getFailures
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.getResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CASE_IF_EXISTS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_RESIDENCE
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_PREMISES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CORE_PERSON_RECORD_BY_CRN
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_PRISONER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_TIER_V3
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.ApprovedPremisesClient
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingPremises
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.CorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.CorePersonRecordClient
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.Prisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.PrisonerSearchClient
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.Case
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.SasAndDeliusClient
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.tier.Tier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.tier.TierClient
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRefreshRequestRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import java.time.Clock
import java.time.Instant

@Service
class CaseRefreshCompletionService(
  private val caseRepository: CaseRepository,
  private val caseRefreshRequestRepository: CaseRefreshRequestRepository,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  private val lifecycle: CaseRefreshRequestLifecycleService,
  private val caseSnapshotAssembler: CaseSnapshotAssembler,
  private val caseMapper: CaseMapper,
  private val clock: Clock,
) {

  @Transactional
  fun completeRefresh(
    claim: CaseRefreshRequestService.Claim,
    projection: CaseMutationOrchestrationDto,
  ): Result = when (val request = caseRefreshRequestService.findOwnedRequest(claim)) {
    null -> Result.IGNORED_STALE_CLAIM

    else -> when (val caseEntity = caseRepository.findByIdOrNull(claim.caseId)) {
      // archived cases are hidden from this lookup, so a concurrent deletion lands here
      null -> {
        caseRefreshRequestRepository.delete(request)
        Result.IGNORED_CASE_NOT_FOUND
      }

      else -> {
        val aggregate = caseMapper.toAggregate(entity = caseEntity)
        caseSnapshotAssembler.upsertCase(aggregate, projection)
        aggregate.markCaseAsRefreshed(Instant.now(clock))
        caseRepository.save(caseMapper.merge(caseEntity, aggregate.snapshot()))

        if (request.generation == claim.generation) {
          caseRefreshRequestRepository.delete(request)
        } else {
          lifecycle.releaseAfterSuccess(request)
        }
        Result.APPLIED
      }
    }
  }

  enum class Result {
    APPLIED,
    IGNORED_STALE_CLAIM,
    IGNORED_CASE_NOT_FOUND,
  }
}

@Service
class CaseMutationOrchestrationService(
  private val aggregatorService: AggregatorService,
  private val tierClient: TierClient,
  private val corePersonRecordClient: CorePersonRecordClient,
  private val approvedPremisesClient: ApprovedPremisesClient,
  private val prisonerSearchClient: PrisonerSearchClient,
  private val sasAndDeliusClient: SasAndDeliusClient,
) {

  fun getCurrentCaseResult(
    crn: String,
    prisonNumber: String? = null,
  ): OrchestrationResultDto<CaseMutationOrchestrationDto> = toResult(
    crn = crn,
    results = orchestrate(caseCalls(crn, prisonNumber)),
  )

  fun getCurrentCaseResults(
    cases: List<CaseToCreate>,
  ): Map<String, OrchestrationResultDto<CaseMutationOrchestrationDto>> {
    val calls = cases
      .flatMap { case ->
        caseCalls(case.crn, case.prisonNumber).map { (key, call) ->
          "$key-${case.crn}" to call
        }
      }.toMap()
    val results = orchestrate(calls)

    return cases.associate { case ->
      val crn = case.crn
      val suffix = "-$crn"
      val caseResults = results
        .filterKeys { it.endsWith(suffix) }
        .mapKeys { it.key.removeSuffix(suffix) }
      crn to toResult(crn = crn, results = caseResults)
    }
  }

  private fun caseCalls(
    crn: String,
    prisonNumber: String? = null,
  ): Map<String, () -> Any?> = buildMap {
    put(GET_TIER_V3) { tierClient.getTierV3(crn) }
    put(GET_CORE_PERSON_RECORD_BY_CRN) { corePersonRecordClient.getByCrn(crn) }
    put(GET_CAS_1_RESIDENCE) { approvedPremisesClient.getCas1Residence(crn) }
    put(GET_CAS_3_CURRENT_PREMISES) { approvedPremisesClient.getCas3CurrentPremises(crn) }
    put(GET_CAS_1_CURRENT_APPLICATION) { approvedPremisesClient.getCurrentCas1ApplicationInternal(crn) }
    put(GET_CAS_3_CURRENT_APPLICATION) { approvedPremisesClient.getCas3CurrentApplicationInternal(crn) }
    put(GET_CASE_IF_EXISTS) { sasAndDeliusClient.getCase(crn) }
    prisonNumber?.let { put(GET_PRISONER) { prisonerSearchClient.getPrisoner(it) } }
  }

  private fun toResult(
    crn: String,
    results: Map<String, Any>,
  ): OrchestrationResultDto<CaseMutationOrchestrationDto> = OrchestrationResultDto(
    data = CaseMutationOrchestrationDto(
      crn = crn,
      cpr = results.getResult<CorePersonRecord>(GET_CORE_PERSON_RECORD_BY_CRN),
      tier = results.getResult<Tier>(GET_TIER_V3),
      cas1Residence = results.getResult<Cas1PlacementV2>(GET_CAS_1_RESIDENCE),
      cas3CurrentPremises = results.getResult<Cas3BookingPremises>(GET_CAS_3_CURRENT_PREMISES),
      cas1Application = results.getResult<Cas1ApplicationV2>(GET_CAS_1_CURRENT_APPLICATION),
      cas3Application = results.getResult<Cas3Application>(GET_CAS_3_CURRENT_APPLICATION),
      prisoner = results.getResult<Prisoner>(GET_PRISONER),
      case = results.getResult<Case>(GET_CASE_IF_EXISTS),
    ),
    upstreamFailures = results.getFailures(),
  )

  private fun orchestrate(calls: Map<String, () -> Any?>): Map<String, Any> = aggregatorService.orchestrateAsyncCalls(
    standardCallsNoIteration = calls,
  ).standardCallsNoIterationResults!!
}
