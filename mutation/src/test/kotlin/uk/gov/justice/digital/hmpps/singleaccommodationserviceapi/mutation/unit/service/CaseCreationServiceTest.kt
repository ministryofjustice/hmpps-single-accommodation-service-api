package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.service

import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.dao.DataIntegrityViolationException
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseCreationOrchestrationPersistenceService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseCreationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseRefreshRequestService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseToCreate
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@ExtendWith(MockKExtension::class)
class CaseCreationServiceTest {

  @Nested
  inner class SaveUnpersistedCases {

    @MockK
    lateinit var caseRepository: CaseRepository

    @MockK
    lateinit var entityManager: EntityManager

    @MockK
    lateinit var caseCreationOrchestrationPersistenceService: CaseCreationOrchestrationPersistenceService

    @MockK(relaxed = true)
    lateinit var caseRefreshRequestService: CaseRefreshRequestService

    private val caseMapper = CaseMapper()

    private lateinit var caseCreationService: CaseCreationService

    @BeforeEach
    fun setUp() {
      caseCreationService = CaseCreationService(
        caseCreationOrchestrationPersistenceService = caseCreationOrchestrationPersistenceService,
        caseRepository = caseRepository,
        caseMapper = caseMapper,
        entityManager = entityManager,
        caseRefreshRequestService = caseRefreshRequestService,
        saveParallelism = 8,
      )
    }

    @Nested
    inner class SaveUnpersistedCasesAndRequestRefresh {
      @Test
      fun `persists only unpersisted Crns`() {
        val first = CaseToCreate(crn = UUID.randomUUID().toString(), prisonNumber = UUID.randomUUID().toString())
        val second = CaseToCreate(crn = UUID.randomUUID().toString(), prisonNumber = UUID.randomUUID().toString())
        val third = CaseToCreate(crn = UUID.randomUUID().toString(), prisonNumber = UUID.randomUUID().toString())
        val casesToCreate = listOf(first, second, third)
        val entities = mutableListOf<CaseEntity>()

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(first.crn, third.crn)
        every { entityManager.persist(capture(entities)) } just runs

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(casesToCreate, refreshPriority = CaseRefreshPriority.BULK)

        assertThat(entities).hasSize(2)
        assertThat(entities.map { it.latestCrn() }).containsExactly(first.crn, third.crn)
      }

      @Test
      fun `does not save when no cases to persist`() {
        val casesToCreate = List(3) {
          CaseToCreate(
            crn = UUID.randomUUID().toString(),
            prisonNumber = UUID.randomUUID().toString(),
          )
        }

        every { caseRepository.findUnpersistedCrns(any()) } returns emptyList()

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(casesToCreate, refreshPriority = CaseRefreshPriority.BULK)

        verify(exactly = 1) { caseRepository.findUnpersistedCrns(any()) }
        verify(exactly = 0) { entityManager.persist(any()) }
      }

      @Test
      fun `persists the enriched data when the case has been validated`() {
        val caseToCreate = CaseToCreate(
          crn = "A111111",
          prisonNumber = "A1234BC",
          firstName = "Joe",
          lastName = "Bloggs",
          dateOfBirth = LocalDate.of(2000, 12, 3),
        )
        val entities = mutableListOf<CaseEntity>()

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(caseToCreate.crn)
        every { entityManager.persist(capture(entities)) } just runs

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(listOf(caseToCreate), refreshPriority = CaseRefreshPriority.BULK)

        val entity = entities.single()
        assertThat(entity.firstName).isEqualTo("Joe")
        assertThat(entity.lastName).isEqualTo("Bloggs")
        assertThat(entity.dateOfBirth).isEqualTo(LocalDate.of(2000, 12, 3))
        assertThat(entity.latestCrn()).isEqualTo("A111111")
        assertThat(entity.latestPrisonNumber()).isEqualTo("A1234BC")
      }

      @Test
      fun `persists a blank row when the case has not been enriched`() {
        val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
        val entities = mutableListOf<CaseEntity>()

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(caseToCreate.crn)
        every { entityManager.persist(capture(entities)) } just runs

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(listOf(caseToCreate), refreshPriority = CaseRefreshPriority.BULK)

        val entity = entities.single()
        assertThat(entity.firstName).isNull()
        assertThat(entity.lastName).isNull()
        assertThat(entity.dateOfBirth).isNull()
        assertThat(entity.latestCrn()).isEqualTo("A111111")
        assertThat(entity.latestPrisonNumber()).isEqualTo("A1234BC")
      }

      @Test
      fun `requests a bulk refresh for only the rows it creates when the priority is bulk`() {
        val first = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
        val second = CaseToCreate(crn = "B222222", prisonNumber = "B1234BC")
        val entities = mutableListOf<CaseEntity>()

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(second.crn)
        every { entityManager.persist(capture(entities)) } just runs

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(listOf(first, second), refreshPriority = CaseRefreshPriority.BULK)

        verifyOrder {
          entityManager.persist(any())
          caseRefreshRequestService.requestBulkRefresh(listOf(entities.single().id))
        }
      }

      @Test
      fun `requests a live refresh for each row it creates when the priority is live`() {
        val first = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
        val second = CaseToCreate(crn = "B222222", prisonNumber = "B1234BC")
        val entities = mutableListOf<CaseEntity>()

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(first.crn, second.crn)
        every { entityManager.persist(capture(entities)) } just runs

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(listOf(first, second), refreshPriority = CaseRefreshPriority.LIVE)

        entities.forEach { verify(exactly = 1) { caseRefreshRequestService.requestLiveRefresh(it.id) } }
        verify(exactly = 2) { caseRefreshRequestService.requestLiveRefresh(any()) }
        verify(exactly = 0) { caseRefreshRequestService.requestBulkRefresh(any()) }
      }

      @Test
      fun `requests a refresh for no cases when every case is already persisted`() {
        val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")

        every { caseRepository.findUnpersistedCrns(any()) } returns emptyList()

        caseCreationService.saveUnpersistedCasesAndRequestRefresh(listOf(caseToCreate), refreshPriority = CaseRefreshPriority.BULK)

        verify(exactly = 0) { entityManager.persist(any()) }
        verify(exactly = 1) { caseRefreshRequestService.requestBulkRefresh(emptyList()) }
      }
    }

    @Nested
    inner class SaveUnpersistedCases {
      @Test
      fun `persists only unpersisted Crns and populates all data on the record`() {
        val first = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
        val second = CaseToCreate(crn = "B222222", prisonNumber = "B1234BC")
        val third = CaseToCreate(crn = "C333333", prisonNumber = "C1234BC")

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(first.crn, third.crn)
        every { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(any()) } just runs

        caseCreationService.saveUnpersistedCases(listOf(first, second, third))

        verify(exactly = 1) { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(match { it.crn == first.crn }) }
        verify(exactly = 1) { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(match { it.crn == third.crn }) }
        verify(exactly = 0) { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(match { it.crn == second.crn }) }
      }

      @Test
      fun `does not save when no cases to persist`() {
        val casesToCreate = List(3) {
          CaseToCreate(
            crn = UUID.randomUUID().toString(),
            prisonNumber = UUID.randomUUID().toString(),
          )
        }

        every { caseRepository.findUnpersistedCrns(any()) } returns emptyList()

        caseCreationService.saveUnpersistedCases(casesToCreate)

        verify(exactly = 1) { caseRepository.findUnpersistedCrns(any()) }
        verify(exactly = 0) { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(any()) }
      }

      @Test
      fun `shares save concurrency limit across concurrent invocations`() {
        caseCreationService = CaseCreationService(
          caseCreationOrchestrationPersistenceService = caseCreationOrchestrationPersistenceService,
          caseRepository = caseRepository,
          caseMapper = caseMapper,
          entityManager = entityManager,
          caseRefreshRequestService = caseRefreshRequestService,
          saveParallelism = 2,
        )

        val firstInvocationCases = listOf(
          CaseToCreate(crn = "A111111", prisonNumber = "A1234BC"),
          CaseToCreate(crn = "B222222", prisonNumber = "B1234BC"),
        )
        val secondInvocationCases = listOf(
          CaseToCreate(crn = "C333333", prisonNumber = "C1234BC"),
          CaseToCreate(crn = "D444444", prisonNumber = "D1234BC"),
        )
        val twoSavesStarted = CountDownLatch(2)
        val releaseSaves = CountDownLatch(1)
        val activeSaves = AtomicInteger(0)
        val maxActiveSaves = AtomicInteger(0)

        every { caseRepository.findUnpersistedCrns(any()) } answers { firstArg<Array<String>>().toList() }
        every { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(any()) } answers {
          val active = activeSaves.incrementAndGet()
          maxActiveSaves.updateAndGet { current -> maxOf(current, active) }
          twoSavesStarted.countDown()
          releaseSaves.await(2, TimeUnit.SECONDS)
          activeSaves.decrementAndGet()
        }

        val executor = Executors.newFixedThreadPool(2)
        try {
          val firstRun = executor.submit<Unit> { caseCreationService.saveUnpersistedCases(firstInvocationCases) }
          val secondRun = executor.submit<Unit> { caseCreationService.saveUnpersistedCases(secondInvocationCases) }

          assertThat(twoSavesStarted.await(1, TimeUnit.SECONDS)).isTrue()
          Thread.sleep(100)
          assertThat(maxActiveSaves.get()).isEqualTo(2)

          releaseSaves.countDown()
          firstRun.get(2, TimeUnit.SECONDS)
          secondRun.get(2, TimeUnit.SECONDS)
        } finally {
          executor.shutdownNow()
        }

        verify(exactly = 4) { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(any()) }
      }

      @Test
      fun `propagates save failures so caller retry logic can handle them`() {
        val caseToCreate = CaseToCreate(crn = "A111111", prisonNumber = "A1234BC")
        val exception = DataIntegrityViolationException("duplicate")

        every { caseRepository.findUnpersistedCrns(any()) } returns listOf(caseToCreate.crn)
        every { caseCreationOrchestrationPersistenceService.saveOrchestratedCase(caseToCreate) } throws exception

        assertThatThrownBy { caseCreationService.saveUnpersistedCases(listOf(caseToCreate)) }
          .isInstanceOf(DataIntegrityViolationException::class.java)
          .hasMessageContaining("duplicate")
      }
    }
  }
}
