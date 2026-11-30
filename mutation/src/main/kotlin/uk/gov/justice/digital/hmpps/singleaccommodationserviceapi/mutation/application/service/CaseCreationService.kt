package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import jakarta.persistence.EntityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate
import java.time.LocalDate

@Service
class CaseCreationService(
  private val caseCreationOrchestrationPersistenceService: CaseCreationOrchestrationPersistenceService,
  private val caseRepository: CaseRepository,
  private val caseMapper: CaseMapper,
  private val entityManager: EntityManager,
  private val caseRefreshRequestService: CaseRefreshRequestService,
  @param:Value($$"${case-creation.save-parallelism:8}") private val saveParallelism: Int,
  @param:Value($$"${spring.datasource.hikari.maximumPoolSize:20}") private val maximumPoolSize: Int = 20,
  @param:Value($$"${case-creation.reserved-db-connections:4}") private val reservedDbConnections: Int = 4,
) {
  private val log = LoggerFactory.getLogger(javaClass)
  private val maxSafeSaveParallelism = (maximumPoolSize - reservedDbConnections).coerceAtLeast(1)
  private val saveConcurrency = saveParallelism.coerceIn(1, maxSafeSaveParallelism)
  private val saveSemaphore = Semaphore(saveConcurrency)

  init {
    if (saveConcurrency != saveParallelism) {
      log.warn(
        "Case save parallelism [{}] exceeds safe DB concurrency limit [{}] (poolSize={}, reserved={}); capping to [{}]",
        saveParallelism,
        maxSafeSaveParallelism,
        maximumPoolSize,
        reservedDbConnections,
        saveConcurrency,
      )
    }
  }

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

  fun saveUnpersistedCases(casesToCheck: List<CaseToCreate>) {
    val casesToCreate = findCasesToCreate(casesToCheck)
    if (casesToCreate.isEmpty()) return

    runBlocking {
      coroutineScope {
        casesToCreate.map { caseToCreate ->
          async(Dispatchers.IO) {
            saveSemaphore.withPermit {
              caseCreationOrchestrationPersistenceService.saveOrchestratedCase(caseToCreate)
            }
          }
        }.awaitAll()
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
