package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ExternalRequestForPlacementOutcome
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.commissionedrehabilitativeservices.CommissionedRehabilitativeServices
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.RoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.SexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import java.time.LocalDate

data class DomainData(
  val crn: String,
  override val tierScore: String?,
  override val dob: LocalDate?,
  val sex: SexCode?,
  override val roshLevel: RoshLevel?,
  override val currentAccommodation: AccommodationSummaryDto?,
  override val currentAccommodationTypeEntity: AccommodationTypeEntity?,
  override val nextAccommodations: List<AccommodationSummaryDto>,
  override val cas1Application: Cas1ApplicationDomainData,
  val cas2Application: Cas2ApplicationDomainData?,
  override val cas3Application: Cas3Application?,
  val dutyToRefer: DutyToReferDto?,
  val commissionedRehabilitativeServices: CommissionedRehabilitativeServices?,
  override val sexualOffenceRegistrations: SexualOffenceRegistrations?,
  val publicProtectionChecker: PublicProtectionCheckerAnswersDto?,
) : HasCurrentAccommodation,
  HasDob,
  HasNextAccommodation,
  HasCas1ApplicationDomainData,
  HasCas3Application,
  HasTierScore,
  HasRoshLevel,
  HasSexualOffenceRegistrations

data class Cas1ApplicationDomainData(
  val activeApplication: Cas1ApplicationV2?,
  val currentOutcomeApplication: Cas1ApplicationV2?,
  val currentOutcome: Cas1ExternalRequestForPlacementOutcome?,
  val historyExcludingCurrentOutcome: List<Cas1ExternalRequestForPlacementOutcome>,
) {
  fun applicationFor(serviceStatus: EligibilityTreeResultStatus): Cas1ApplicationV2? = currentOutcomeApplication
    ?.takeIf { it.status != Cas1ApplicationStatus.EXPIRED || serviceStatus in allowedExpiredServiceStatuses }
    ?: activeApplication

  private companion object {
    val allowedExpiredServiceStatuses = setOf(
      Cas1EligibilityTreeStatus.ARRIVED,
      Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_SUBMITTED,
      Cas1EligibilityTreeStatus.PLACEMENT_BOOKED,
    )
  }
}

data class Cas2ApplicationDomainData(
  val application: Cas2Application,
  val staffNameMarkedAsArrived: String?,
)
