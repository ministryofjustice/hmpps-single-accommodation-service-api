package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.accommodation.AccommodationSummaryCalculator
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.CaseAggregate
import java.time.Clock
import java.time.LocalDate

@Service
class CaseSnapshotAssembler(
  private val accommodationSummaryCalculator: AccommodationSummaryCalculator,
  private val clock: Clock,
) {

  fun upsertCase(aggregate: CaseAggregate, caseMutationOrchestrationDto: CaseMutationOrchestrationDto): CaseAggregate {
    val cas1UpcomingRequestForPlacement = caseMutationOrchestrationDto.cas1CaseSummary?.getUpcomingRequestForPlacement(
      LocalDate.now(clock),
    )

    val accommodationSummaries = accommodationSummaryCalculator.calculateAccommodationSummaries(
      crn = caseMutationOrchestrationDto.crn,
      addresses = caseMutationOrchestrationDto.cpr?.addresses,
      prisoner = caseMutationOrchestrationDto.prisoner,
      cas1Residence = caseMutationOrchestrationDto.cas1CaseSummary?.residence,
      cas3CurrentPremises = caseMutationOrchestrationDto.cas3CurrentPremises,
      cas1UpcomingRequestForPlacement = cas1UpcomingRequestForPlacement,
      cas3Application = caseMutationOrchestrationDto.cas3Application,
    )

    return aggregate.upsertCase(
      tierScore = caseMutationOrchestrationDto.tier?.tierScore,
      firstName = caseMutationOrchestrationDto.cpr?.firstName,
      lastName = caseMutationOrchestrationDto.cpr?.lastName,
      dateOfBirth = caseMutationOrchestrationDto.cpr?.dateOfBirth,
      currentAccommodation = accommodationSummaries.currentAccommodation,
      nextAccommodation = accommodationSummaries.nextAccommodation,
      accommodationStatus = accommodationSummaries.caseAccommodationStatus,
      accommodationStatusDate = accommodationSummaries.caseAccommodationStatusDate,
      roshLevelCode = caseMutationOrchestrationDto.case?.roshLevel?.code,
      assignedToForename = caseMutationOrchestrationDto.case?.staff?.name?.forename,
      assignedToSurname = caseMutationOrchestrationDto.case?.staff?.name?.surname,
      assignedToUsername = caseMutationOrchestrationDto.case?.staff?.username,
    )
  }
}
