package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper.CaseMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate

@Service
class CaseCreationOrchestrationPersistenceService(
  private val caseOrchestrationService: CaseMutationOrchestrationService,
  private val caseSnapshotAssembler: CaseSnapshotAssembler,
  private val caseRepository: CaseRepository,
  private val caseMapper: CaseMapper,
  private val caseRefreshRequestService: CaseRefreshRequestService,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  fun saveOrchestratedCase(caseToCreate: CaseToCreate) {
    val result = caseOrchestrationService.getCurrentCaseResult(crn = caseToCreate.crn, prisonNumber = caseToCreate.prisonNumber)
    val aggregate = CaseAggregate.hydrateNew()
    caseSnapshotAssembler.upsertCase(aggregate, result.data)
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
