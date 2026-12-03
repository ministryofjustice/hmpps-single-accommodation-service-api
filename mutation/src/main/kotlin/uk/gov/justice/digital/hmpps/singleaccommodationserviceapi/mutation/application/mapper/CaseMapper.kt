package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.mapper

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseIdentifierEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.IdentifierType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate

@Component
class CaseMapper {

  private fun buildIdentifiers(crn: String, prisonNumber: String?) = buildMap {
    put(crn, IdentifierType.CRN)
    prisonNumber?.let { put(it, IdentifierType.PRISON_NUMBER) }
  }

  fun toAggregate(entity: CaseEntity): CaseAggregate = CaseAggregate.hydrate(
    id = entity.id,
    tierScore = entity.tierScore,
    hasSyncedCprProposedAccommodation = entity.hasSyncedCprProposedAccommodation,
    firstName = entity.firstName,
    lastName = entity.lastName,
    dateOfBirth = entity.dateOfBirth,
    currentAccommodation = entity.currentAccommodation,
    nextAccommodation = entity.nextAccommodation,
    accommodationStatus = entity.accommodationStatus,
    accommodationStatusDate = entity.accommodationStatusDate,
    roshLevelCode = entity.roshLevelCode,
    assignedToForename = entity.assignedToForename,
    assignedToSurname = entity.assignedToSurname,
    assignedToUsername = entity.assignedToUsername,
    lastRefreshedAt = entity.lastRefreshedAt,
  )

  fun create(snapshot: CaseAggregate.CaseSnapshot, crn: String, prisonNumber: String?): CaseEntity {
    val entity = CaseEntity(
      id = snapshot.id,
      tierScore = snapshot.tierScore,
      hasSyncedCprProposedAccommodation = snapshot.hasSyncedCprProposedAccommodation,
      firstName = snapshot.firstName,
      lastName = snapshot.lastName,
      dateOfBirth = snapshot.dateOfBirth,
      currentAccommodation = snapshot.currentAccommodation,
      nextAccommodation = snapshot.nextAccommodation,
      accommodationStatus = snapshot.accommodationStatus,
      accommodationStatusDate = snapshot.accommodationStatusDate,
      roshLevelCode = snapshot.roshLevelCode,
      assignedToForename = snapshot.assignedToForename,
      assignedToSurname = snapshot.assignedToSurname,
      assignedToUsername = snapshot.assignedToUsername,
      lastRefreshedAt = snapshot.lastRefreshedAt,
    )
    entity.addIdentifiers(buildIdentifiers(crn = crn, prisonNumber = prisonNumber))
    return entity
  }

  fun merge(
    entity: CaseEntity,
    snapshot: CaseAggregate.CaseSnapshot,
    identifiers: Map<String, IdentifierType>? = null,
  ): CaseEntity {
    entity.tierScore = snapshot.tierScore
    entity.hasSyncedCprProposedAccommodation = snapshot.hasSyncedCprProposedAccommodation
    entity.firstName = snapshot.firstName
    entity.lastName = snapshot.lastName
    entity.dateOfBirth = snapshot.dateOfBirth
    entity.currentAccommodation = snapshot.currentAccommodation
    entity.nextAccommodation = snapshot.nextAccommodation
    entity.accommodationStatus = snapshot.accommodationStatus
    entity.accommodationStatusDate = snapshot.accommodationStatusDate
    entity.roshLevelCode = snapshot.roshLevelCode
    entity.assignedToForename = snapshot.assignedToForename
    entity.assignedToSurname = snapshot.assignedToSurname
    entity.assignedToUsername = snapshot.assignedToUsername
    entity.lastRefreshedAt = snapshot.lastRefreshedAt

    identifiers?.let { entity.addIdentifiers(it) }

    return entity
  }

  fun CaseEntity.addIdentifiers(identifiers: Map<String, IdentifierType>) {
    val existingIdentifiers = this.caseIdentifiers.associate { it.identifier to it.identifierType }

    identifiers.forEach { (identifier, type) ->
      if (existingIdentifiers[identifier] != type) {
        caseIdentifiers.add(
          CaseIdentifierEntity(
            identifier = identifier,
            identifierType = type,
            caseEntity = this,
          ),
        )
      }
    }
  }
}
