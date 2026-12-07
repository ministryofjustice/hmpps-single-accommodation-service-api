package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import jakarta.persistence.EntityManager
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

@Service
class CaseCreationService(
  private val caseOrchestrationService: CaseMutationOrchestrationService,
  private val caseSnapshotAssembler: CaseSnapshotAssembler,
  private val caseRepository: CaseRepository,
  private val caseMapper: CaseMapper,
  private val entityManager: EntityManager,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  private val clock: Clock,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  fun saveUnpersistedCasesAndRequestRefresh(casesToCreate: List<CaseToCreate>, refreshPriority: CaseRefreshPriority) {
    val createdCaseIds = findCasesToCreate(casesToCreate).map {
      val entity = caseMapper.create(
        snapshot = CaseAggregate.hydrateNew(
          firstName = it.firstName,
          lastName = it.lastName,
          dateOfBirth = it.dateOfBirth,
        ).snapshot(),
        crn = it.crn,
        prisonNumber = it.prisonNumber,
      )
      entityManager.persist(entity)
      entity.id
    }

    // requests in the same transaction so any committed row always has a refresh request
    when (refreshPriority) {
      CaseRefreshPriority.LIVE -> createdCaseIds.forEach { caseRefreshRequestService.requestLiveRefresh(it) }
      CaseRefreshPriority.BULK -> caseRefreshRequestService.requestBulkRefresh(createdCaseIds)
    }
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  fun saveUnpersistedCases(casesToCheck: List<CaseToCreate>) {
    val casesToCreate = findCasesToCreate(casesToCheck)
    if (casesToCreate.isEmpty()) return

    val caseResults = caseOrchestrationService.getCurrentCaseResults(casesToCreate)

    casesToCreate.forEach { caseToCreate ->
      val result = caseResults.getValue(caseToCreate.crn)
      val aggregate = CaseAggregate.hydrateNew()
      caseSnapshotAssembler.upsertCase(aggregate, result.data)
      if (result.upstreamFailures.isEmpty()) {
        aggregate.markCaseAsRefreshed(Instant.now(clock))
      }
      val entity = caseMapper.create(
        snapshot = aggregate.snapshot(),
        crn = caseToCreate.crn,
        prisonNumber = caseToCreate.prisonNumber,
      )
      caseRepository.save(entity)
      if (result.upstreamFailures.isNotEmpty()) {
        log.warn("Upstream failures for CRN: [{}] {}", caseToCreate.crn, result.upstreamFailures)
        caseRefreshRequestService.requestLiveRefresh(entity.id)
      }
    }
  }

  private fun findCasesToCreate(casesToCreate: List<CaseToCreate>): List<CaseToCreate> {
    val unpersistedCrns = caseRepository
      .findUnpersistedCrns(casesToCreate.map { it.crn }.toTypedArray())
      .toSet()

    return casesToCreate
      .filter { it.crn in unpersistedCrns }
      .distinctBy { it.crn }
  }
}

data class CaseToCreate(
  val crn: String,
  val prisonNumber: String?,
  val firstName: String? = null,
  val lastName: String? = null,
  val dateOfBirth: LocalDate? = null,
)
