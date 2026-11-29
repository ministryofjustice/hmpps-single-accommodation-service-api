package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.service

import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.http.HttpStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.ErrorDetail
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.FailureType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.OrchestrationResultDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.aggregator.UpstreamFailure
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_TIER_V3
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseCreationOrchestrationPersistenceService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseMutationOrchestrationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseMutationOrchestrationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshRequestService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseSnapshotAssembler
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseToCreate

@ExtendWith(MockKExtension::class)
class CaseCreationOrchestrationPersistenceServiceTest {

  @MockK
  lateinit var caseOrchestrationService: CaseMutationOrchestrationService

  @MockK(relaxed = true)
  lateinit var caseSnapshotAssembler: CaseSnapshotAssembler

  @MockK
  lateinit var caseRepository: CaseRepository

  @MockK(relaxed = true)
  lateinit var caseRefreshRequestService: CaseRefreshRequestService

  private val caseMapper = CaseMapper()
  private lateinit var service: CaseCreationOrchestrationPersistenceService

  private val tierFailure = UpstreamFailure(
    callKey = GET_TIER_V3,
    type = FailureType.UPSTREAM_HTTP_ERROR,
    errorDetail = ErrorDetail(httpStatus = HttpStatus.INTERNAL_SERVER_ERROR, message = "Internal Server Error"),
  )

  @BeforeEach
  fun setUp() {
    service = CaseCreationOrchestrationPersistenceService(
      caseOrchestrationService = caseOrchestrationService,
      caseSnapshotAssembler = caseSnapshotAssembler,
      caseRepository = caseRepository,
      caseMapper = caseMapper,
      caseRefreshRequestService = caseRefreshRequestService,
    )
  }

  @Test
  fun `persists the orchestrated case`() {
    val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
    val saved = mutableListOf<CaseEntity>()

    stubOrchestrationResult(caseToCreate.crn)
    every { caseRepository.save(capture(saved)) } answers { firstArg() }

    service.saveOrchestratedCase(caseToCreate)

    val savedEntity = saved.single()
    assertThat(savedEntity.latestCrn()).isEqualTo(caseToCreate.crn)
    assertThat(savedEntity.latestPrisonNumber()).isEqualTo(caseToCreate.prisonNumber)
    verify(exactly = 1) { caseSnapshotAssembler.upsertCase(any(), any()) }
  }

  @Test
  fun `requests a live refresh when orchestration has upstream failures`() {
    val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
    val saved = mutableListOf<CaseEntity>()

    stubOrchestrationResult(caseToCreate.crn, upstreamFailures = listOf(tierFailure))
    every { caseRepository.save(capture(saved)) } answers { firstArg() }

    service.saveOrchestratedCase(caseToCreate)

    val savedEntity = saved.single()
    verify(exactly = 1) { caseRefreshRequestService.requestLiveRefresh(savedEntity.id) }
  }

  @Test
  fun `does not request a live refresh when orchestration has no upstream failures`() {
    val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")

    stubOrchestrationResult(caseToCreate.crn)
    every { caseRepository.save(any()) } answers { firstArg() }

    service.saveOrchestratedCase(caseToCreate)

    verify(exactly = 0) { caseRefreshRequestService.requestLiveRefresh(any()) }
  }

  @Test
  fun `saves before requesting a live refresh`() {
    val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
    val saved = mutableListOf<CaseEntity>()

    stubOrchestrationResult(caseToCreate.crn, upstreamFailures = listOf(tierFailure))
    every { caseRepository.save(capture(saved)) } answers { firstArg() }
    every { caseRefreshRequestService.requestLiveRefresh(any()) } just runs

    service.saveOrchestratedCase(caseToCreate)

    verifyOrder {
      caseRepository.save(any())
      caseRefreshRequestService.requestLiveRefresh(saved.single().id)
    }
  }

  private fun stubOrchestrationResult(crn: String, upstreamFailures: List<UpstreamFailure> = emptyList()) {
    every { caseOrchestrationService.getCurrentCaseResult(crn = crn, prisonNumber = any()) } returns
      OrchestrationResultDto(
        data = CaseMutationOrchestrationDto(
          crn = crn,
          cpr = null,
          tier = null,
          prisoner = null,
          cas1Residence = null,
          cas3CurrentPremises = null,
          cas1Application = null,
          cas3Application = null,
          case = null,
        ),
        upstreamFailures = upstreamFailures,
      )
  }
}
