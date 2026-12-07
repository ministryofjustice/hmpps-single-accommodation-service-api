package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremisesanddelius.ApprovedPremisesAndDeliusCachingService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremisesanddelius.CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.InvalidCrnsException

@Service
class CaseApplicationService(
  private val caseCreationService: CaseCreationService,
  private val caseRepository: CaseRepository,
  private val approvedPremisesAndDeliusCachingService: ApprovedPremisesAndDeliusCachingService,
) {
  private val log = LoggerFactory.getLogger(CaseApplicationService::class.java)
  private val maxAttempts = 3

  fun createCases(crnsToPrisonNumbers: List<CrnToPrisonNumber>) {
    saveCases(crnsToPrisonNumbers.toCasesToCreate()) {
      caseCreationService.saveUnpersistedCases(it)
    }
  }

  fun createBlankCases(crnsToPrisonNumbers: List<CrnToPrisonNumber>, refreshPriority: CaseRefreshPriority) {
    saveCases(crnsToPrisonNumbers.toCasesToCreate()) {
      caseCreationService.saveUnpersistedCasesAndRequestRefresh(it, refreshPriority)
    }
  }

  fun createValidatedCases(crns: List<String>) {
    val distinctCrns = crns.distinct()
    val unpersistedCrns =
      caseRepository.findUnpersistedCrns(distinctCrns.toTypedArray()).sortedBy { distinctCrns.indexOf(it) }
    val caseSummariesByCrn = validateUnpersistedCrns(unpersistedCrns)

    val casesToCreate = distinctCrns.map { crn ->
      val caseSummary = caseSummariesByCrn[crn]
      CaseToCreate(
        crn = crn,
        prisonNumber = caseSummary?.nomsId,
        firstName = caseSummary?.name?.forename,
        lastName = caseSummary?.name?.surname,
        dateOfBirth = caseSummary?.dateOfBirth,
      )
    }

    saveCases(casesToCreate) {
      caseCreationService.saveUnpersistedCasesAndRequestRefresh(it, CaseRefreshPriority.BULK)
    }
  }

  private fun saveCases(casesToCreate: List<CaseToCreate>, saveChunk: (List<CaseToCreate>) -> Unit) {
    casesToCreate.chunked(SAVE_CHUNK_SIZE).forEach {
      saveChunkWithRetry(chunk = it, saveChunk)
    }
  }

  private fun validateUnpersistedCrns(unpersistedCrns: List<String>): Map<String, CaseSummary> {
    if (unpersistedCrns.isEmpty()) return emptyMap()

    val caseSummariesByCrn = approvedPremisesAndDeliusCachingService.postCaseSummaries(unpersistedCrns).cases
      .associateBy { it.crn }

    val invalidCrns = unpersistedCrns - caseSummariesByCrn.keys
    if (invalidCrns.isNotEmpty()) throw InvalidCrnsException(invalidCrns)

    return caseSummariesByCrn
  }

  private fun saveChunkWithRetry(chunk: List<CaseToCreate>, saveChunk: (List<CaseToCreate>) -> Unit) {
    repeat(maxAttempts) { attempt ->
      try {
        saveChunk(chunk)
        return
      } catch (e: DataIntegrityViolationException) {
        if (attempt == maxAttempts - 1) throw e

        log.warn(
          "Data integrity violation creating cases (attempt {}/{}). Retrying.",
          attempt + 1,
          maxAttempts,
        )
      }
    }
  }

  private fun List<CrnToPrisonNumber>.toCasesToCreate(): List<CaseToCreate> {
    val cases = map { CaseToCreate(crn = it.crn, prisonNumber = it.prisonNumber) }
    return cases
  }

  private companion object {
    const val SAVE_CHUNK_SIZE = 25
  }
}

data class CrnToPrisonNumber(val crn: String, val prisonNumber: String?)
