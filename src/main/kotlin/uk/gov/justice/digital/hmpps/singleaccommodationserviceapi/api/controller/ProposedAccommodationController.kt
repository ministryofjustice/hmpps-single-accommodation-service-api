package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ApiResponseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AuditRecordDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.NoteCommand
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ProposedAccommodationArrivalCommand
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ProposedAccommodationDetailCommand
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ProposedAccommodationDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.exception.orThrowNotFound
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.config.SingleAccommodationServiceApiExceptionHandler.Companion.handleUpstreamFailure
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.AccommodationSyncService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseCreationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.ProposedAccommodationApplicationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.accommodation.AccommodationQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.case.CaseQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.proposedaccommodation.ProposedAccommodationQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.proposedaccommodation.ProposedAccommodationTimelineService
import java.util.UUID

@RestController
class ProposedAccommodationController(
  private val caseQueryService: CaseQueryService,
  private val caseCreationService: CaseCreationService,
  private val accommodationQueryService: AccommodationQueryService,
  private val proposedAccommodationApplicationService: ProposedAccommodationApplicationService,
  private val proposedAccommodationQueryService: ProposedAccommodationQueryService,
  private val proposedAccommodationTimelineService: ProposedAccommodationTimelineService,
  private val accommodationSyncService: AccommodationSyncService,
) {

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/cases/{crn}/proposed-accommodations")
  fun getAll(
    @PathVariable crn: String,
    @RequestParam(required = false, defaultValue = "false") excludeVerificationFailed: Boolean,
    @RequestParam(required = false, defaultValue = "false") confirmedOnly: Boolean,
  ): ResponseEntity<ApiResponseDto<List<ProposedAccommodationDto>>> {
    val persistedCase = caseQueryService.getPersistedCase(crn).orThrowNotFound("crn" to crn)

    if (!persistedCase.hasSyncedCprProposedAccommodation) {
      val cprAccommodations = accommodationQueryService.getAllAccommodations(crn)
      handleUpstreamFailure(cprAccommodations.upstreamFailures)
      accommodationSyncService.syncAccommodationFromCpr(
        crn,
        cprAccommodations.data,
      )
    }
    return ResponseEntity.ok(
      ApiResponseDto(
        data =
        proposedAccommodationQueryService.getProposedAccommodations(crn, excludeVerificationFailed, confirmedOnly),
      ),
    )
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/cases/{crn}/proposed-accommodations/{id}")
  fun getById(
    @PathVariable crn: String,
    @PathVariable id: UUID,
  ): ResponseEntity<ApiResponseDto<ProposedAccommodationDto>> {
    val accommodation = proposedAccommodationQueryService.getProposedAccommodation(crn, id)
    return ResponseEntity.ok(ApiResponseDto(data = accommodation))
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/cases/{crn}/proposed-accommodations/{id}/timeline")
  fun getTimeline(
    @PathVariable crn: String,
    @PathVariable id: UUID,
  ): ResponseEntity<ApiResponseDto<List<AuditRecordDto>>> {
    val timelineEntries = proposedAccommodationTimelineService.getProposedAccommodationTimeline(id, crn)
    return ResponseEntity.ok(ApiResponseDto(data = timelineEntries))
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @PostMapping("/cases/{crn}/proposed-accommodations")
  @ResponseStatus(HttpStatus.CREATED)
  fun create(
    @PathVariable crn: String,
    @RequestBody request: ProposedAccommodationDetailCommand,
  ): ResponseEntity<ProposedAccommodationDto> {
    val currentAccommodation = accommodationQueryService.getCurrentAccommodation(crn)
    handleUpstreamFailure(currentAccommodation.upstreamFailures)
    val createdProposedAccommodation =
      proposedAccommodationApplicationService.createProposedAccommodation(crn, currentAccommodation.data, request)
    waitForUpstreamCprUpdateToPropagate()
    return ResponseEntity(createdProposedAccommodation, HttpStatus.CREATED)
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @PostMapping("/cases/{crn}/proposed-accommodations/{id}/notes")
  @ResponseStatus(HttpStatus.CREATED)
  fun createNote(
    @PathVariable crn: String,
    @PathVariable id: UUID,
    @RequestBody request: NoteCommand,
  ): ResponseEntity<Void> {
    val currentAccommodation = accommodationQueryService.getCurrentAccommodation(crn)
    handleUpstreamFailure(currentAccommodation.upstreamFailures)
    proposedAccommodationApplicationService.createProposedAccommodationNote(id, crn, request, currentAccommodation.data)
    return ResponseEntity(HttpStatus.CREATED)
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @PutMapping("/cases/{crn}/proposed-accommodations/{id}")
  fun update(
    @PathVariable crn: String,
    @PathVariable id: UUID,
    @RequestBody request: ProposedAccommodationDetailCommand,
  ): ResponseEntity<ProposedAccommodationDto> {
    val currentAccommodation = accommodationQueryService.getCurrentAccommodation(crn)
    handleUpstreamFailure(currentAccommodation.upstreamFailures)
    val updatedProposedAccommodation =
      proposedAccommodationApplicationService.updateProposedAccommodation(id, crn, request, currentAccommodation.data)
    waitForUpstreamCprUpdateToPropagate()
    return ResponseEntity.ok(updatedProposedAccommodation)
  }

  private fun waitForUpstreamCprUpdateToPropagate() = Thread.sleep(UPSTREAM_PROPAGATION_DELAY_MS)

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @PostMapping("/cases/{crn}/proposed-accommodations/{id}/arrival")
  @ResponseStatus(HttpStatus.CREATED)
  fun createArrival(
    @PathVariable crn: String,
    @PathVariable id: UUID,
    @RequestBody request: ProposedAccommodationArrivalCommand,
  ): ResponseEntity<Void> {
    val currentAccommodation = accommodationQueryService.getCurrentAccommodation(crn)
    handleUpstreamFailure(currentAccommodation.upstreamFailures)
    proposedAccommodationApplicationService.arriveProposedAccommodation(id, crn, request, currentAccommodation.data)
    waitForUpstreamCprUpdateToPropagate()
    return ResponseEntity(HttpStatus.CREATED)
  }
}

private const val UPSTREAM_PROPAGATION_DELAY_MS = 1000L
