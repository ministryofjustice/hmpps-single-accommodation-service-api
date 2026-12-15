package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Cache
import org.hibernate.annotations.CacheConcurrencyStrategy
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressStatusCode
import java.util.UUID

/**
 * Reference data, managed via flyway scripts. Used to resolve status names for the UI
 *
 * Aligned with NDelius reference data (although names may differ). Should also align with
 * the CPR client status enum ([AddressStatusCode])
 *
 * note that FAMA only ever sets an address to the following statuses:
 *  - PR (Proposed) - managed by the Proposed Accommodation Aggregate
 *  - PR1 (Proposed for resettlement) - managed by the Proposed Accommodation Aggregate
 *  - M (Main) - on recording arrival
 *
 * There is no option on the APIs to set address statuses directly
 */
@Entity
@Table(name = "accommodation_status")
@Cache(usage = CacheConcurrencyStrategy.READ_ONLY)
data class AccommodationStatusEntity(
  @Id
  override val id: UUID,
  override val name: String,
  /**
   * Code used by NDelius
   */
  @Column(name = "status_code")
  override val code: String,
  val active: Boolean,
) : ReferenceData
