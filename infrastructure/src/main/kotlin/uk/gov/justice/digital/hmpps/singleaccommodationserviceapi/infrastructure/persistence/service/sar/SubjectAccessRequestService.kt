package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.service.sar

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.module.SimpleModule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationAddressDetails
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationTypeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DtrSubmissionDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.LocalAuthorityDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.NextAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.OutcomeReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ProposedAccommodationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.TitleEnum
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.TitleEnumSerialiser
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.VerificationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.WithdrawalReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationSettledType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.DutyToReferEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.LocalAuthorityAreaEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProposedAccommodationEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.UserEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.AccommodationTypeRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.DutyToReferRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.LocalAuthorityAreaRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.ProposedAccommodationRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.UserRepository
import uk.gov.justice.hmpps.kotlin.sar.HmppsPrisonProbationSubjectAccessRequestService
import uk.gov.justice.hmpps.kotlin.sar.HmppsSubjectAccessRequestContent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
@Transactional(readOnly = true)
class SubjectAccessRequestService(
  private val caseRepository: CaseRepository,
  private val proposedAccommodationRepository: ProposedAccommodationRepository,
  private val dutyToReferRepository: DutyToReferRepository,
  private val userRepository: UserRepository,
  private val accommodationTypeRepository: AccommodationTypeRepository,
  private val localAuthorityAreaRepository: LocalAuthorityAreaRepository,
) : HmppsPrisonProbationSubjectAccessRequestService {

  companion object {
    private val enumModule: SimpleModule = SimpleModule()
      .addSerializer(TitleEnum::class.java, TitleEnumSerialiser())
    private val mapper: JsonMapper = JsonMapper.builder()
      .addModule(enumModule)
      .build()
  }

  override fun getContentFor(
    prn: String?,
    crn: String?,
    fromDate: LocalDate?,
    toDate: LocalDate?,
  ): HmppsSubjectAccessRequestContent? {
    val sarResult = getSarResult(
      crn,
      prn,
      fromDate?.atStartOfDay(ZoneId.systemDefault())?.toInstant(),
      toDate?.plusDays(1)?.atStartOfDay(ZoneId.systemDefault())?.toInstant(),
    ) ?: return null

    return HmppsSubjectAccessRequestContent(content = sarResult)
  }

  @Suppress("ReturnCount")
  fun getSarResult(
    crn: String?,
    prisonNumber: String?,
    startDate: Instant?,
    endDate: Instant?,
  ): Map<String, Any>? {
    if (crn == null && prisonNumber == null) return null

    val cases = caseRepository.findCasesForSubjectAccessRequest(crn = crn, prisonNumber = prisonNumber)
      .mapNotNull { getCaseData(it, startDate, endDate) }
    if (cases.isEmpty()) return null

    val lookups = SarLookups(
      users = userRepository.findAllById(getUserIds(cases)).associateBy { it.id },
      accTypes = accommodationTypeRepository.findAll().associateBy { it.id },
      laas = localAuthorityAreaRepository.findAll().associateBy { it.id },
    )

    val casesSarData = cases.map { mapCaseData(it, lookups) }

    // TODO group items by CRN in the response and SAR template once a prison number can map to multiple cases
    return mapOf(
      "ProposedAccommodations" to casesSarData.flatMap { it.accommodations },
      "DutyToRefer" to casesSarData.flatMap { it.dutyToRefers },
    )
  }

  private fun getCaseData(caseEntity: CaseEntity, startDate: Instant?, endDate: Instant?): CaseSarData? {
    val accommodations = proposedAccommodationRepository.findAllForSar(caseEntity.id, startDate, endDate)
    val dutyToRefers = dutyToReferRepository.findAllForSar(caseEntity.id, startDate, endDate)

    if (accommodations.isEmpty() && dutyToRefers.isEmpty()) return null

    return CaseSarData(caseEntity.latestCrn(), accommodations, dutyToRefers)
  }

  private fun getUserIds(cases: List<CaseSarData>): Set<UUID> = cases
    .flatMap { it.accommodations + it.accommodations.flatMap { pa -> pa.notes } + it.dutyToRefers }
    .flatMap { listOf(it.createdByUserId, it.lastUpdatedByUserId) }
    .toSet()

  @Suppress("LongMethod", "CyclomaticComplexMethod")
  private fun mapCaseData(caseData: CaseSarData, lookups: SarLookups): MappedCaseSarData {
    val (personCrn, accommodations, dutyToRefers) = caseData
    val (users, accTypes, laas) = lookups

    val nestedDutyToRefers = dutyToRefers.map { dtr ->
      val dtrCreatedByUser = users[dtr.createdByUserId]?.username ?: "Unknown"
      val dtrLastUpdatedByUser = users[dtr.lastUpdatedByUserId]?.username ?: "Unknown"
      val laa = laas[dtr.localAuthorityAreaId]

      val dtrDto = DutyToReferDto(
        caseId = dtr.caseId,
        crn = personCrn,
        status = DtrStatus.valueOf(dtr.status.name),
        submission = DtrSubmissionDto(
          id = dtr.id,
          localAuthority = LocalAuthorityDto(
            localAuthorityAreaId = dtr.localAuthorityAreaId,
            localAuthorityAreaName = laa?.name,
          ),
          referenceNumber = dtr.referenceNumber,
          submissionDate = dtr.submissionDate,
          createdBy = dtrCreatedByUser,
          createdAt = dtr.createdAt,
          withdrawalReason = dtr.withdrawalReason?.let { WithdrawalReason.valueOf(it.name) },
          withdrawalReasonOther = dtr.withdrawalReasonOther,
          outcomeReason = dtr.outcomeReason?.let { OutcomeReason.valueOf(it.name) },
          submissionNote = dtr.submissionNote,
          outcomeNote = dtr.outcomeNote,
        ),
      )
      val dtrMap = mapper.convertValue(dtrDto, Map::class.java).toMutableMap()
      dtrMap["lastUpdatedBy"] = dtrLastUpdatedByUser
      dtrMap["lastUpdatedAt"] = dtr.lastUpdatedAt
      dtrMap
    }

    val nestedAccommodations = accommodations.map { pa ->
      val type = accTypes[pa.accommodationTypeId]
      val createdByUser = users[pa.createdByUserId]?.username ?: "Unknown"
      val lastUpdatedByUser = users[pa.lastUpdatedByUserId]?.username ?: "Unknown"

      val paDto = ProposedAccommodationDto(
        id = pa.id,
        crn = personCrn,
        accommodationType = AccommodationTypeDto(
          code = type?.code ?: "UNKNOWN",
          description = type?.name ?: "Unknown",
        ),
        verificationStatus = pa.verificationStatus?.let { VerificationStatus.valueOf(it.name) },
        verificationReason = pa.verificationReason,
        nextAccommodationStatus = pa.nextAccommodationStatus?.let { NextAccommodationStatus.valueOf(it.name) },
        address = AccommodationAddressDetails(
          postcode = pa.postcode,
          subBuildingName = pa.subBuildingName,
          buildingName = pa.buildingName,
          buildingNumber = pa.buildingNumber,
          thoroughfareName = pa.thoroughfareName,
          dependentLocality = pa.dependentLocality,
          postTown = pa.postTown,
          county = pa.county,
          country = pa.country,
          uprn = pa.uprn,
        ),
        createdBy = createdByUser,
        createdAt = pa.createdAt,
      )

      val paMap = mapper.convertValue(paDto, Map::class.java).toMutableMap()
      paMap["name"] = pa.name
      paMap["startDate"] = pa.startDate
      paMap["endDate"] = pa.endDate
      paMap["lastUpdatedBy"] = lastUpdatedByUser
      paMap["lastUpdatedAt"] = pa.lastUpdatedAt
      paMap["settledType"] = when (type?.settledType) {
        AccommodationSettledType.SETTLED -> "Settled"
        AccommodationSettledType.TRANSIENT -> "Transient"
        null -> null
      }
      paMap["accommodation_notes"] = pa.notes.map { note ->
        mapOf(
          "note" to note.note,
          "createdAt" to note.createdAt,
          "createdBy" to (users[note.createdByUserId]?.username ?: "Unknown"),
          "lastUpdatedAt" to note.lastUpdatedAt,
          "lastUpdatedBy" to (users[note.lastUpdatedByUserId]?.username ?: "Unknown"),
        )
      }
      paMap
    }

    return MappedCaseSarData(nestedAccommodations, nestedDutyToRefers)
  }

  private data class CaseSarData(
    val crn: String,
    val accommodations: List<ProposedAccommodationEntity>,
    val dutyToRefers: List<DutyToReferEntity>,
  )

  private data class MappedCaseSarData(
    val accommodations: List<Map<Any?, Any?>>,
    val dutyToRefers: List<Map<Any?, Any?>>,
  )

  private data class SarLookups(
    val users: Map<UUID, UserEntity>,
    val accTypes: Map<UUID, AccommodationTypeEntity>,
    val laas: Map<UUID, LocalAuthorityAreaEntity>,
  )
}
