package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.PublicProtectionCheckerRepository

@Service
class PublicProtectionCheckerQueryService(
  private val publicProtectionCheckerRepository: PublicProtectionCheckerRepository,
  private val publicProtectionCheckerTransformer: PublicProtectionCheckerTransformer,
) {

  fun getAnswers(caseEntity: CaseEntity): PublicProtectionCheckerAnswersDto? {
    val ppcEntity = publicProtectionCheckerRepository.findFirstBySasCaseIdOrderByCreatedAtDesc(caseEntity.id)
    return ppcEntity?.let { publicProtectionCheckerTransformer.toPublicProtectionCheckerAnswersDto(it) }
  }
}
