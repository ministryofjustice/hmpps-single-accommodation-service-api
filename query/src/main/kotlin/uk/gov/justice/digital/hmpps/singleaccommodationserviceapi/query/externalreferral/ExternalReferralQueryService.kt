package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.externalreferral

import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ApiResponseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AuditRecordDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AuditRecordType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FieldChange
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.exception.orThrowNotFound
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.audit.AuditService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ExternalReferralEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ExternalReferralStatus.ARCHIVED
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ExternalReferralStatus.COMPLETED
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ExternalReferralStatus.REJECTED
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.toAssignedToDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.ExternalReferralRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.UserRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.shared.ApiResponseTransformer.toApiResponseDto
import java.util.UUID
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ExternalReferralStatus as EntityExternalReferralStatus

private val HISTORY_STATUSES = listOf(REJECTED, COMPLETED, ARCHIVED)

@Service
class ExternalReferralQueryService(
  private val externalReferralRepository: ExternalReferralRepository,
  private val userRepository: UserRepository,
  private val auditService: AuditService,
) {

  fun getExternalReferral(crn: String, id: UUID): ExternalReferralDto {
    val entity = externalReferralRepository.findByIdAndCrn(id, crn).orThrowNotFound("id" to id, "crn" to crn)
    val createdByUser = userRepository.findByIdOrNull(entity.createdByUserId)

    return ExternalReferralTransformer.toExternalReferralDto(
      entity = entity,
      crn = crn,
      createdByUser = createdByUser!!,
    )
  }

  fun searchExternalReferrals(
    crn: String,
    statuses: List<ExternalReferralStatus>?,
    excludeWithdrawnReferrals: Boolean? = null,
  ): List<ExternalReferralDto> {
    val entities = externalReferralRepository.searchByCrn(
      crn = crn,
      statuses = statuses?.takeIf { it.isNotEmpty() }?.map { EntityExternalReferralStatus.valueOf(it.name) },
      excludeWithdrawnReferrals = excludeWithdrawnReferrals,
    )
    if (entities.isEmpty()) return emptyList()

    val createdByUsers = userRepository.findAllById(entities.map { it.createdByUserId }.toSet()).associateBy { it.id }

    return entities.map { entity ->
      ExternalReferralTransformer.toExternalReferralDto(
        entity = entity,
        crn = crn,
        createdByUser = createdByUsers[entity.createdByUserId]!!,
      )
    }
  }

  fun getExternalReferralHistory(caseEntity: CaseEntity, crn: String): List<ExternalReferralDto> {
    val entities =
      externalReferralRepository.findByCaseIdAndStatusInOrderByCreatedAtDesc(caseEntity.id, HISTORY_STATUSES)
        .filterNot { it.status == REJECTED && it.withdrawalReason == null }
    if (entities.isEmpty()) return emptyList()

    val users = userRepository.findAllById(entities.map { it.createdByUserId }.distinct().toSet()).associateBy { it.id }

    return entities.map { entity ->
      ExternalReferralTransformer.toExternalReferralDto(
        entity = entity,
        crn = crn,
        createdByUser = users[entity.createdByUserId]!!,
      )
    }
  }

  fun getExternalReferralTimeline(id: UUID, crn: String): ApiResponseDto<List<AuditRecordDto>> {
    val externalReferralEntity = externalReferralRepository.findByIdAndCrnWithNotes(id, crn)
      .orThrowNotFound("id" to id, "crn" to crn)

    val auditHistory = auditService.fullAuditHistory(externalReferralEntity.id, ExternalReferralEntity::class.java)

    val noteTimelineRecords =
      if (
        externalReferralEntity.notes.isNotEmpty()
      ) {
        getExternalReferralNotesTimeline(externalReferralEntity)
      } else {
        emptyList()
      }

    val timelineRecords = (auditHistory + noteTimelineRecords).sortedByDescending { it.commitDate }

    return toApiResponseDto(
      data = timelineRecords,
    )
  }

  private fun getExternalReferralNotesTimeline(externalReferralEntity: ExternalReferralEntity): List<AuditRecordDto> {
    val createdByUserIds = externalReferralEntity.notes.map { it.createdByUserId }.toSet()
    val createdByUsers = userRepository.findAllById(createdByUserIds).associateBy { it.id }
    return externalReferralEntity.notes.map {
      val createdByUser = createdByUsers[it.createdByUserId]
      AuditRecordDto(
        type = AuditRecordType.NOTE,
        author = createdByUser!!.displayName(),
        authorDetails = createdByUser.toAssignedToDto(),
        commitDate = it.createdAt,
        changes = listOf(
          FieldChange(
            field = "note",
            value = it.note,
          ),
        ),
      )
    }
  }
}
