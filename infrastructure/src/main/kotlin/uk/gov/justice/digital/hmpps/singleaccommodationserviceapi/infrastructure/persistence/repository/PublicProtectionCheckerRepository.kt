package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.PublicProtectionCheckerEntity
import java.util.UUID

interface PublicProtectionCheckerRepository : JpaRepository<PublicProtectionCheckerEntity, UUID> {
  fun findAllBySasCaseId(sasCaseId: UUID): List<PublicProtectionCheckerEntity>
  fun findFirstBySasCaseIdOrderByCreatedAtDesc(sasCaseId: UUID): PublicProtectionCheckerEntity?

  @Modifying
  @Query(
    value = """
      DELETE FROM public_protection_checker
      WHERE sas_case_id IN (
        SELECT case_id FROM sas_case_identifier
        WHERE identifier_type = 'CRN' AND identifier = :crn
      )
    """,
    nativeQuery = true,
  )
  fun deleteAllByCrn(crn: String): Int
}
