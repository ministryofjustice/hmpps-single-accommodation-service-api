package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.PublicProtectionCheckerEntity

@Service
class PublicProtectionCheckerTransformer {
  fun toPublicProtectionCheckerAnswersDto(
    entity: PublicProtectionCheckerEntity,
  ) = PublicProtectionCheckerAnswersDto(
    supervisionRequired = entity.supervisionRequired,
    controlMeasuresSuitable = entity.controlMeasuresSuitable,
    practicalSupportSufficient = entity.practicalSupportSufficient,
  )
}
