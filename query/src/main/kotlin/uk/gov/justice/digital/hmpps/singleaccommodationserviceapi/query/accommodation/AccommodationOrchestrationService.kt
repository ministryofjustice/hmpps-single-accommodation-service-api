package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodation

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.AggregatorService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.OrchestrationResultDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.getFailures
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.getResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_CASE_SUMMARY
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_PREMISES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CORE_PERSON_RECORD_BY_CRN
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_PRISONER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.ApprovedPremisesCachingService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingPremises
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.CorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.CorePersonRecordCachingService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.Prisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.PrisonerSearchCachingService

@Service
class AccommodationOrchestrationService(
  private val aggregatorService: AggregatorService,
  private val corePersonRecordCachingService: CorePersonRecordCachingService,
  private val approvedPremisesCachingService: ApprovedPremisesCachingService,
  private val prisonerSearchCachingService: PrisonerSearchCachingService,
) {
  fun getCprAndPrisonOrchestration(
    crn: String,
    prisonNumber: String?,
  ): OrchestrationResultDto<AccommodationOrchestrationDto> {
    val calls = buildMap {
      put(GET_CORE_PERSON_RECORD_BY_CRN) { corePersonRecordCachingService.getCorePersonRecordByCrn(crn) }
      prisonNumber?.let { num -> put(GET_PRISONER) { prisonerSearchCachingService.getPrisoner(num) } }
    }
    val results = aggregatorService.orchestrateAsyncCalls(
      standardCallsNoIteration = calls,
    ).standardCallsNoIterationResults!!

    val prisoner = results.getResult<Prisoner>(GET_PRISONER)
    val cpr = results.getResult<CorePersonRecord>(GET_CORE_PERSON_RECORD_BY_CRN)

    return OrchestrationResultDto(
      data = AccommodationOrchestrationDto(
        cpr = cpr,
        cas3Application = null,
        prisoner = prisoner,
        cas3CurrentPremises = null,
        cas1CaseSummary = null,
      ),
      upstreamFailures = results.getFailures(),
    )
  }

  fun getAccommodationOrchestration(crn: String): OrchestrationResultDto<AccommodationOrchestrationDto> {
    val results = aggregatorService.orchestrateAsyncCalls(
      standardCallsNoIteration = buildMap {
        put(GET_CORE_PERSON_RECORD_BY_CRN) { corePersonRecordCachingService.getCorePersonRecordByCrn(crn) }
      },
    ).standardCallsNoIterationResults!!

    val cpr = results.getResult<CorePersonRecord>(GET_CORE_PERSON_RECORD_BY_CRN)

    return OrchestrationResultDto(
      data = AccommodationOrchestrationDto(
        cpr = cpr,
        cas3Application = null,
        prisoner = null,
        cas3CurrentPremises = null,
        cas1CaseSummary = null,
      ),
      upstreamFailures = results.getFailures(),
    )
  }

  fun getAccommodationOrchestration(
    crn: String,
    prisonNumber: String?,
  ): OrchestrationResultDto<AccommodationOrchestrationDto> {
    val calls = buildMap {
      put(GET_CORE_PERSON_RECORD_BY_CRN) { corePersonRecordCachingService.getCorePersonRecordByCrn(crn) }
      put(GET_CAS_1_CASE_SUMMARY) { approvedPremisesCachingService.getCas1CaseSummary(crn) }
      put(GET_CAS_3_CURRENT_PREMISES) { approvedPremisesCachingService.getCas3CurrentPremises(crn) }
      prisonNumber?.let { num -> put(GET_PRISONER) { prisonerSearchCachingService.getPrisoner(num) } }
    }
    val results = aggregatorService.orchestrateAsyncCalls(
      standardCallsNoIteration = calls,
    ).standardCallsNoIterationResults!!

    val prisoner = results.getResult<Prisoner>(GET_PRISONER)
    val cpr = results.getResult<CorePersonRecord>(GET_CORE_PERSON_RECORD_BY_CRN)
    val cas1CaseSummary = results.getResult<Cas1CaseSummary>(GET_CAS_1_CASE_SUMMARY)
    val cas3CurrentPremises = results.getResult<Cas3BookingPremises>(GET_CAS_3_CURRENT_PREMISES)

    return OrchestrationResultDto(
      data = AccommodationOrchestrationDto(
        cpr = cpr,
        cas1CaseSummary = cas1CaseSummary,
        cas3Application = null,
        prisoner = prisoner,
        cas3CurrentPremises = cas3CurrentPremises,
      ),
      upstreamFailures = results.getFailures(),
    )
  }

  fun getNextAccommodationOrchestration(
    crn: String,
    prisonNumber: String?,
  ): OrchestrationResultDto<AccommodationOrchestrationDto> {
    val calls = buildMap {
      put(GET_CORE_PERSON_RECORD_BY_CRN) { corePersonRecordCachingService.getCorePersonRecordByCrn(crn) }
      put(GET_CAS_3_CURRENT_PREMISES) { approvedPremisesCachingService.getCas3CurrentPremises(crn) }
      put(GET_CAS_1_CASE_SUMMARY) { approvedPremisesCachingService.getCas1CaseSummary(crn) }
      put(GET_CAS_3_CURRENT_APPLICATION) { approvedPremisesCachingService.getCas3CurrentApplication(crn) }
      prisonNumber?.let { num -> put(GET_PRISONER) { prisonerSearchCachingService.getPrisoner(num) } }
    }
    val results = aggregatorService.orchestrateAsyncCalls(
      standardCallsNoIteration = calls,
    ).standardCallsNoIterationResults!!

    val prisoner = results.getResult<Prisoner>(GET_PRISONER)
    val cpr = results.getResult<CorePersonRecord>(GET_CORE_PERSON_RECORD_BY_CRN)
    val cas1CaseSummary = results.getResult<Cas1CaseSummary>(GET_CAS_1_CASE_SUMMARY)
    val cas3Application = results.getResult<Cas3Application>(GET_CAS_3_CURRENT_APPLICATION)
    val cas3CurrentPremises = results.getResult<Cas3BookingPremises>(GET_CAS_3_CURRENT_PREMISES)

    return OrchestrationResultDto(
      data = AccommodationOrchestrationDto(
        cpr = cpr,
        cas1CaseSummary = cas1CaseSummary,
        cas3Application = cas3Application,
        prisoner = prisoner,
        cas3CurrentPremises = cas3CurrentPremises,
      ),
      upstreamFailures = results.getFailures(),
    )
  }
}
