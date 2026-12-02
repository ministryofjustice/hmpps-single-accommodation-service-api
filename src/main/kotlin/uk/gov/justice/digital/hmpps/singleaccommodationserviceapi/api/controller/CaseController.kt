package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import jakarta.validation.ValidationException
import jakarta.validation.constraints.Pattern
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ApiResponseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.Cas2ArrivalDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PeopleType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.RiskLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.UserService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CaseApplicationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.CrnToPrisonNumber
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.EligibilityMutationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.application.service.UserCaseListApplicationService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.case.CaseQueryService

@Validated
@RestController
class CaseController(
  private val caseQueryService: CaseQueryService,
  private val caseApplicationService: CaseApplicationService,
  private val userService: UserService,
  private val eligibilityMutationService: EligibilityMutationService,
  private val userCaseListApplicationService: UserCaseListApplicationService,
) {

  @Operation(
    summary = "Get list of cases for the current user or selected team",
    description = """Returns the case list for the authenticated user. By default, returns cases allocated to the 
      current user. Supplying the teamCode parameter returns cases allocated to all users in that team.
      Supplying the assignedToUsername parameter returns cases allocated to that staff member.
      Supplying the peopleType parameter returns cases filtered by the selected tab (support needed or housing secured).
      Results can be further filtered by risk level and a free-text search term.""",
  )
  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/case-list")
  fun getCases(
    @Parameter(description = "Filter results to only cases with this risk level.")
    @RequestParam(required = false) riskLevel: RiskLevel?,
    @Parameter(description = "Free-text search term to filter cases by name or CRN.")
    @RequestParam(required = false) searchTerm: String?,
    @Parameter(description = "Team code to retrieve cases for all users in a team rather than the current user.")
    @RequestParam(required = false) teamCode: String?,
    @Parameter(description = "People type to filter based on tabs")
    @RequestParam(required = false) peopleType: PeopleType?,
    @Parameter(
      description = "Username of a staff member to retrieve their cases rather than the current user. " +
        "Cannot be combined with teamCode.",
    )
    @RequestParam(required = false) assignedToUsername: String?,
  ): ResponseEntity<ApiResponseDto<List<CaseDto>>> {
    val normalizedTeamCode = teamCode?.trim()?.takeIf { it.isNotEmpty() }
    val normalizedAssignedToUsername = assignedToUsername?.trim()?.takeIf { it.isNotEmpty() }
    if (normalizedTeamCode != null && normalizedAssignedToUsername != null) {
      throw ValidationException("teamCode and assignedToUsername cannot both be provided")
    }

    val casesWithUserAccess = caseQueryService.getCaseList(normalizedTeamCode, normalizedAssignedToUsername)
    caseApplicationService.createCases(
      casesWithUserAccess.data.map { CrnToPrisonNumber(it.case.crn, it.case.nomsNumber) },
    )

    val caseDtos = caseQueryService.getCaseDtos(
      casesWithUserAccess.data,
      searchTerm,
      riskLevel,
      normalizedTeamCode,
      peopleType,
      normalizedAssignedToUsername ?: userService.getUsername().value,
    )

    return ResponseEntity.ok(ApiResponseDto(data = caseDtos, upstreamFailures = casesWithUserAccess.upstreamFailures))
  }

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/cases/{crn}")
  fun getCase(@PathVariable crn: String): ResponseEntity<ApiResponseDto<CaseDto>> = ResponseEntity.ok(
    caseQueryService.getCase(crn),
  )

  @PreAuthorize("hasAnyRole('SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @GetMapping("/search/{crn}")
  fun searchCaseByCrn(
    @Pattern(regexp = "(?i)^[A-Z][0-9]{6}$", message = "CRN must be in format A123456")
    @PathVariable crn: String,
  ): ResponseEntity<ApiResponseDto<CaseDto?>> {
    val normalisedCrn = crn.uppercase()
    val caseResponse = caseQueryService.getCaseFromDelius(normalisedCrn)

    val caseWithUserAccess = caseResponse.data ?: return ResponseEntity.notFound().build()

    val case = caseWithUserAccess.case
    caseApplicationService.createCases(listOf(CrnToPrisonNumber(case.crn, case.nomsNumber)))
    userCaseListApplicationService.addOrUpdateCaseToSearchHistory(userService.authorizeAndRetrieveUser().id, case.crn)

    val caseDto = caseQueryService.getCaseDtos(
      listOf(caseWithUserAccess),
      searchTerm = null,
      riskLevel = null,
      teamCode = null,
      peopleType = null,
      username = null,
    ).first()
    return ResponseEntity.ok(ApiResponseDto(data = caseDto, upstreamFailures = caseResponse.upstreamFailures))
  }

  @PreAuthorize("hasRole('ROLE_SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER')")
  @PostMapping("/cases/{crn}/applications/{applicationId}/arrival")
  @ResponseStatus(HttpStatus.CREATED)
  fun postCas2Arrival(
    @PathVariable crn: String,
    @PathVariable applicationId: String,
    @RequestBody cas2ArrivalDto: Cas2ArrivalDto,
  ): ResponseEntity<Void> {
    eligibilityMutationService.markCas2Arrival(crn, applicationId, cas2ArrivalDto, userService.getUsername().toString())
    return ResponseEntity(HttpStatus.CREATED)
  }
}
