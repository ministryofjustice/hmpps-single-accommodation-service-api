package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.accommodation

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummariesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.accommodation.AccommodationTransformer.toAccommodationSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ExternalRequestForPlacementOutcome
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingPremises
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddress
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressStatusCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressUsageCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.InOutStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.Prisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationSettledType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.AccommodationTypeRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.ProposedAccommodationRepository
import java.time.LocalDate
import java.util.UUID

@Suppress("TooManyFunctions") // cohesive set of small calculation helpers
@Service
class AccommodationSummaryCalculator(
  private val accommodationTypeRepository: AccommodationTypeRepository,
  private val proposedAccommodationRepository: ProposedAccommodationRepository,
) {
  private val proposedAccommodationStatuses = setOf(AddressStatusCode.PR.name, AddressStatusCode.PR1.name)

  private val transientNotHomelessAccommodationTypeCodes: Set<String> by lazy {
    accommodationTypeRepository.findAllBySettledTypeAndActiveIsTrue(
      AccommodationSettledType.TRANSIENT,
    ).filter { !it.isHomeless }.map { it.code }.toSet()
  }
  private val settledAccommodationTypeCodes: Set<String> by lazy {
    accommodationTypeRepository.findAllBySettledTypeAndActiveIsTrue(
      AccommodationSettledType.SETTLED,
    ).map { it.code }.toSet()
  }
  private val homelessAccommodationTypeCodes: Set<String> by lazy {
    accommodationTypeRepository.findAllByIsHomelessIsTrueAndActiveIsTrue().map { it.code }.toSet()
  }

  fun calculateAccommodationSummaries(
    crn: String,
    addresses: List<CanonicalAddress>?,
    prisoner: Prisoner?,
    cas1Residence: Cas1PlacementV2?,
    cas3CurrentPremises: Cas3BookingPremises?,
    cas1UpcomingRequestForPlacement: Cas1ExternalRequestForPlacementOutcome?,
    cas3Application: Cas3Application?,
  ): AccommodationSummariesDto {
    val currentAccommodation = calculateCurrentAccommodation(
      crn = crn,
      addresses = addresses,
      prisoner = prisoner,
      cas1Residence = cas1Residence,
      cas3CurrentPremises = cas3CurrentPremises,
    )

    val nextAccommodation = calculateNextAccommodation(
      crn = crn,
      addresses = addresses,
      cas1UpcomingRequestForPlacement = cas1UpcomingRequestForPlacement,
      cas3Application = cas3Application,
      currentAccommodation = currentAccommodation,
    )
    val caseAccommodationStatus = calculateCaseAccommodationStatus(currentAccommodation, nextAccommodation)
    val caseAccommodationStatusDate =
      calculateCaseAccommodationStatusDate(caseAccommodationStatus, currentAccommodation, nextAccommodation, addresses)

    return AccommodationSummariesDto(
      caseAccommodationStatus = caseAccommodationStatus,
      caseAccommodationStatusDate = caseAccommodationStatusDate,
      currentAccommodation = currentAccommodation,
      nextAccommodation = nextAccommodation,
    )
  }

  fun calculateCurrentAccommodation(
    crn: String,
    addresses: List<CanonicalAddress>?,
    prisoner: Prisoner?,
    cas1Residence: Cas1PlacementV2?,
    cas3CurrentPremises: Cas3BookingPremises?,
  ): AccommodationSummaryDto? = if (prisoner?.inOutStatus == InOutStatus.IN) {
    toAccommodationSummary(crn, prisoner, includePrisonNameInAddress = true)
  } else {
    addresses
      ?.firstOrNull { it.status.code == AddressStatusCode.M.name }?.let { mainAddress ->
        when {
          isAddressWithUsageCode(mainAddress, AddressUsageCode.A02) &&
            postcodesMatch(cas1Residence?.premises?.postcode, mainAddress.postcode) ->
            toAccommodationSummary(
              crn,
              startDate = cas1Residence?.canonicalArrivalDate,
              endDate = cas1Residence?.canonicalDepartureDate,
              address = mainAddress,
            )

          isAddressWithUsageCode(mainAddress, AddressUsageCode.A17) &&
            postcodesMatch(cas3CurrentPremises?.postcode, mainAddress.postcode) ->
            toAccommodationSummary(
              crn,
              startDate = cas3CurrentPremises?.startDate,
              endDate = cas3CurrentPremises?.endDate,
              address = mainAddress,
            )

          else ->
            toAccommodationSummary(
              crn,
              address = mainAddress,
            )
        }
      }
  }

  /**
   * If there is an UPCOMING CAS1 address (i.e. not arrived), return it.
   *
   * Otherwise, if there is a CONFIRMED CAS3 address (i.e. not arrived), return it.
   *
   * Otherwise, return any Proposed (PR) or Proposed for Resettlement Address (PR1) from CPR where a postcode is
   * defined and there is no end date. If there are multiple such addresses, one is picked indeterminately
   *
   * This approach is required because PR/PR1 addresses do not have dates. From prison a CRN would goto a CAS1 or a
   * CAS3. From CAS1 they would goto CAS3 or other accommodation type (i.e. PR/PR1 in CPR).
   *
   * this documentation is duplicated on the `/cases/{crn}/accommodations/next` API
   */
  fun calculateNextAccommodation(
    crn: String,
    addresses: List<CanonicalAddress>?,
    cas1UpcomingRequestForPlacement: Cas1ExternalRequestForPlacementOutcome?,
    cas3Application: Cas3Application?,
    currentAccommodation: AccommodationSummaryDto?,
  ) = calculateNextAccommodations(
    crn,
    addresses,
    cas1UpcomingRequestForPlacement,
    cas3Application,
    currentAccommodation,
  ).firstOrNull()

  fun calculateNextAccommodations(
    crn: String,
    addresses: List<CanonicalAddress>?,
    cas1UpcomingRequestForPlacement: Cas1ExternalRequestForPlacementOutcome?,
    cas3Application: Cas3Application?,
    currentAccommodation: AccommodationSummaryDto?,
  ): List<AccommodationSummaryDto> {
    val cas1NextAccommodation = cas1UpcomingRequestForPlacement?.placement
      ?.takeIf { it.status == Cas1PlacementStatus.UPCOMING }
      ?.let { toAccommodationSummary(crn, placement = it, currentAccommodation) }

    return calculateNextAccommodations(crn, addresses, cas1NextAccommodation, cas3Application, currentAccommodation)
  }

  private fun calculateNextAccommodations(
    crn: String,
    addresses: List<CanonicalAddress>?,
    cas1NextAccommodation: AccommodationSummaryDto?,
    cas3Application: Cas3Application?,
    currentAccommodation: AccommodationSummaryDto?,
  ): List<AccommodationSummaryDto> {
    val cas3LatestBooking = cas3Application?.submittedApplication?.latestBooking
    val cas3NextAccommodation = cas3LatestBooking?.takeIf { it.status == Cas3BookingStatus.CONFIRMED }
      ?.premises?.let {
        toAccommodationSummary(crn, premises = it, currentAccommodation)
      }

    val nextApprovedPremisesAccommodations = listOfNotNull(cas1NextAccommodation, cas3NextAccommodation)

    val nextCprProposedAccommodations = calculateNextCprProposedAccommodations(crn, addresses)

    return (nextApprovedPremisesAccommodations + nextCprProposedAccommodations)
  }

  private fun calculateNextCprProposedAccommodations(
    crn: String,
    addresses: List<CanonicalAddress>?,
  ): List<AccommodationSummaryDto> = addresses
    .orEmpty()
    .filter { it.status.code in proposedAccommodationStatuses }
    .filter { !it.postcode.isNullOrBlank() }
    .filter { it.endDate == null }
    .map { address ->
      val proposedAccommodationId = address.cprAddressId
        .let { proposedAccommodationRepository.findByCprAddressId(UUID.fromString(it)) }
        ?.id
      toAccommodationSummary(
        crn,
        address = address,
        maskDates = true,
        proposedAccommodationId = proposedAccommodationId,
      )
    }

  fun calculateCaseAccommodationStatus(
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
  ): CaseAccommodationStatus? = when {
    isNoFixedAbode(currentAccommodation, nextAccommodation) -> CaseAccommodationStatus.NO_FIXED_ABODE
    isSettled(currentAccommodation, nextAccommodation) -> CaseAccommodationStatus.SETTLED
    isTransient(currentAccommodation, nextAccommodation) -> CaseAccommodationStatus.TRANSIENT
    isRiskOfNoFixedAbode(currentAccommodation, nextAccommodation) -> CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE
    else -> null
  }

  fun calculateCaseAccommodationStatusDate(
    caseAccommodationStatus: CaseAccommodationStatus?,
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
    addresses: List<CanonicalAddress>?,
  ): LocalDate? = when (caseAccommodationStatus) {
    CaseAccommodationStatus.NO_FIXED_ABODE ->
      currentAccommodation?.startDate ?: addresses
        ?.mapNotNull { it.endDate?.let(LocalDate::parse) }
        ?.maxOrNull()

    CaseAccommodationStatus.SETTLED ->
      nextAccommodation?.startDate
        ?: if (isSettledType(currentAccommodation)) currentAccommodation?.startDate else null

    CaseAccommodationStatus.TRANSIENT if isTransientNotHomelessType(currentAccommodation) ->
      currentAccommodation?.startDate

    CaseAccommodationStatus.TRANSIENT if !isTransientNotHomelessType(currentAccommodation) ->
      nextAccommodation?.startDate

    CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE -> currentAccommodation?.endDate
    else -> null
  }

  private fun postcodesMatch(postcode1: String?, postcode2: String?) = postcode1?.filterNot(Char::isWhitespace).equals(
    postcode2?.filterNot(Char::isWhitespace),
    ignoreCase = true,
  )

  private fun isAddressWithUsageCode(
    address: CanonicalAddress,
    usageCode: AddressUsageCode,
  ): Boolean = address.usages.find { it.usageCode.code == usageCode.name && it.isActive } != null

  private fun isNoFixedAbode(
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
  ) = isMissingOrHomeless(currentAccommodation) && isMissingHomelessOrUnknown(nextAccommodation)

  private fun isSettled(
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
  ) = isSettledType(nextAccommodation) ||
    (isSettledType(currentAccommodation) && !currentAccommodation.hasEndDate() && nextAccommodation == null)

  private fun isTransient(
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
  ) = isTransientNotHomelessType(nextAccommodation) ||
    (
      isTransientNotHomelessType(currentAccommodation) &&
        !currentAccommodation.hasEndDate() &&
        nextAccommodation == null
      )

  private fun isRiskOfNoFixedAbode(
    currentAccommodation: AccommodationSummaryDto?,
    nextAccommodation: AccommodationSummaryDto?,
  ) = currentAccommodation.hasEndDate() ||
    !isSettledType(currentAccommodation) ||
    (isHomelessType(nextAccommodation) || isUnknownType(nextAccommodation))

  private fun AccommodationSummaryDto?.hasEndDate(): Boolean = this?.endDate != null
  private fun isMissingOrHomeless(dto: AccommodationSummaryDto?): Boolean = dto == null || isHomelessType(dto)
  private fun isMissingHomelessOrUnknown(dto: AccommodationSummaryDto?): Boolean = dto == null ||
    isHomelessType(dto) ||
    isUnknownType(dto)

  private fun isUnknownType(dto: AccommodationSummaryDto?): Boolean = dto != null &&
    !isHomelessType(dto) &&
    !isSettledType(dto) &&
    !isTransientNotHomelessType(dto)

  private fun isSettledType(dto: AccommodationSummaryDto?) = dto?.type?.code in settledAccommodationTypeCodes
  private fun isHomelessType(dto: AccommodationSummaryDto?) = dto?.type?.code in homelessAccommodationTypeCodes
  private fun isTransientNotHomelessType(
    dto: AccommodationSummaryDto?,
  ) = dto?.type?.code in transientNotHomelessAccommodationTypeCodes
}
