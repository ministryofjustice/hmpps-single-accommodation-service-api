package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case

import com.github.tomakehurst.wiremock.client.WireMock
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.assertions.assertThatJson
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.UserAccess
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationStatusDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummariesDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildAccommodationTypeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.config.MutableTestClock
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2Arrival
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.InOutStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.Case
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.Name
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalPremisesV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseTeam
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildIdentifiers
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildName
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildOfficer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPrisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildSexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildTier
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildUserCaseListEntryEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withPrisonNumber
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseListType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshRequestStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.UserEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.CaseRefreshRequestRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.UserCaseListEntryRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.USERNAME_OF_LOGGED_IN_DELIUS_USER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case.response.expectedGetCaseListResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case.response.expectedGetCaseResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case.response.expectedGetCaseResponseSearch
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.expectApiResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.ApprovedPremisesStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.CorePersonRecordStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.HmppsAuthStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.PrisonerSearchStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.ProbationAccessControlStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.SasAndDeliusStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.TierStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.WireMockManager.Companion.sasWiremock
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.DUTY_TO_REFER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.SAS_CASE
import java.time.Instant
import java.time.LocalDate

@Suppress("LargeClass")
class CaseControllerIT : IntegrationTestBase() {
  private val log = LoggerFactory.getLogger(javaClass)

  @Value("\${case-list.page-size:1}")
  private lateinit var pageSize: String

  private val crns = (1..20).map { "FAKECRN$it" }
  private val nomsNumbers = (1..20).map { "PRI$it" }

  lateinit var deliusUser: UserEntity

  @Autowired
  private lateinit var caseRefreshRequestRepository: CaseRefreshRequestRepository

  @Autowired
  private lateinit var userCaseListEntryRepository: UserCaseListEntryRepository

  @Autowired
  private lateinit var clock: MutableTestClock

  @BeforeEach
  fun setup() {
    databaseUtils.truncate(DUTY_TO_REFER, SAS_CASE)

    deliusUser = createTestDataSetupUserAndDeliusUser().second
    HmppsAuthStubs.stubGrantToken()

    stubInitialCorePersonRecords()
    ApprovedPremisesStubs.getCas1UrlTemplatesOKResponse()
    ApprovedPremisesStubs.getCas3UrlTemplatesOKResponse()
    val tier = buildTier()
    TierStubs.getTierOKResponse(crns[0], tier)
    TierStubs.getTierOKResponse(crns[1], tier)
  }

  @Test
  fun `does not add identifiers from CorePersonRecord`() {
    // case 1 identifiers
    val knownCrnForCase1 = "knownCrnForCase1"

    // case 2 identifiers
    val knownCrnForCase2 = "knownCrnForCase2"
    val knownPrisonNumberCase2 = "knownPrisonNumberForCase2"

    // case 3 identifiers
    val unknownCaseCrn = "unknownCRN"
    val unknownCasePrisonNumber = "unknownPrisonNumber"

    // case 4 identifiers
    val unkownCrnCase4 = "crnToAddForCase4"
    val unkownPrisonNumberCase4 = "prisonNumberToAddForCase4"

    // case 5 identifiers
    val unknownCrnCase2 = "crnToAddForCase5"
    val unknownPrisonNumberCase2 = "prisonNumberToAddForCase5"

    // save some known about cases
    val case1 = buildCaseEntity {
      withCrn(knownCrnForCase1)
    }
    val case2 = buildCaseEntity {
      withCrn(knownCrnForCase2)
      withPrisonNumber(knownPrisonNumberCase2)
    }

    caseRepository.saveAllAndFlush(listOf(case1, case2))

    val staff = buildOfficer(username = deliusUser.username)

    // build a case-list for the 3 unknown cases
    val cases = listOf(
      buildCase(crn = unkownCrnCase4, nomsNumber = unkownPrisonNumberCase4, staff = staff),
      buildCase(crn = unknownCrnCase2, nomsNumber = unknownPrisonNumberCase2, staff = staff),
      buildCase(crn = unknownCaseCrn, nomsNumber = unknownCasePrisonNumber, staff = staff),
    )

    // the case list returned should not match any persisted CRNs
    assertThat(
      caseRepository.findByIdentifiers(
        crns = cases.map { it.crn },
        prisonNumbers = cases.map { it.nomsNumber!! },
      ),
    ).isNull()

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = cases,
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = cases.map { it.crn },
    )

    // SAS knows about 2 cases
    assertThat(caseRepository.findAll()).hasSize(2)

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(3)

    // the 3 unknown ones should be added
    assertThat(caseRepository.findAll()).hasSize(5)

    assertCaseIdentifiers(
      crn = unkownCrnCase4,
      expectedIdentifiers = listOf(unkownCrnCase4, unkownPrisonNumberCase4),
    )

    assertCaseIdentifiers(
      crn = unknownCrnCase2,
      expectedIdentifiers = listOf(unknownCrnCase2, unknownPrisonNumberCase2),
    )

    assertCaseIdentifiers(
      crn = unknownCaseCrn,
      expectedIdentifiers = listOf(unknownCaseCrn, unknownCasePrisonNumber),
    )
  }

  private fun assertCaseIdentifiers(
    crn: String,
    expectedIdentifiers: List<String?>,
  ) {
    val case = caseRepository.findByCrn(crn)!!

    assertThat(case.latestCrn()).isEqualTo(crn)

    assertThat(case.caseIdentifiers)
      .extracting<String> { it.identifier }
      .hasSize(expectedIdentifiers.size)
      .containsExactlyInAnyOrderElementsOf(expectedIdentifiers)
  }

  @Test
  fun `should update existing, create new and return expected case list`() {
    // there are 20 crns created and stubbed for the case list.
    val cases = stubCaseList()

    // forename/surname/dateOfBirth are rendered from the DB CaseEntity, so pre-seed all
    seedAllCaseEntities(cases)
    stubAdditionalCorePersonRecords()

    assertThat(caseRepository.findAll().size).isEqualTo(cases.size)

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(20)
      .json(expectedGetCaseListResponse())

    assertThat(caseRepository.findAll().size).isEqualTo(20)

    // verify we call case-list endpoint 20 times (once per CRN)
    sasWiremock.verify(
      20,
      getRequestedFor(WireMock.urlPathMatching("/case-list/$USERNAME_OF_LOGGED_IN_DELIUS_USER")),
    )
  }

  @Test
  @Suppress("LongMethod")
  fun `should sort case list by accommodation status`() {
    val staff = buildOfficer(username = deliusUser.username)
    val settledCase = buildCase(
      crn = "X12345",
      nomsNumber = "PRI1",
      staff = staff,
      name = buildName("Alpha", "Able"),
    )
    val transientCase = buildCase(
      crn = "X12346",
      nomsNumber = "PRI2",
      staff = staff,
      name = buildName("Bravo", "Baker"),
    )
    val riskCase = buildCase(
      crn = "X12347",
      nomsNumber = "PRI3",
      staff = staff,
      name = buildName("Charlie", "Clark"),
    )
    val noFixedAbodeCase = buildCase(
      crn = "X12348",
      nomsNumber = "PRI4",
      staff = staff,
      name = buildName("Delta", "Dover"),
    )
    val cases = listOf(settledCase, transientCase, riskCase, noFixedAbodeCase)

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = cases,
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = cases.map { it.crn },
    )

    caseRepository.saveAllAndFlush(
      listOf(
        buildCaseEntity {
          withCrn(settledCase.crn)
          accommodationStatus = CaseAccommodationStatus.SETTLED
        },
        buildCaseEntity {
          withCrn(transientCase.crn)
          accommodationStatus = CaseAccommodationStatus.TRANSIENT
        },
        buildCaseEntity {
          withCrn(riskCase.crn)
          accommodationStatus = CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE
        },
        buildCaseEntity {
          withCrn(noFixedAbodeCase.crn)
          accommodationStatus = CaseAccommodationStatus.NO_FIXED_ABODE
        },
      ),
    )

    val response = getCaseListResponse().data

    assertThat(response.map { it.crn to it.accommodationSummaries?.caseAccommodationStatus })
      .containsExactly(
        riskCase.crn to CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE,
        noFixedAbodeCase.crn to CaseAccommodationStatus.NO_FIXED_ABODE,
        transientCase.crn to CaseAccommodationStatus.TRANSIENT,
        settledCase.crn to CaseAccommodationStatus.SETTLED,
      )
  }

  @Test
  fun `should flag only the cases in the user's custom list in the case list`() {
    val staff = buildOfficer(username = deliusUser.username)
    val inCustomList = buildCase(crn = "X12345", nomsNumber = "PRI1", staff = staff, name = buildName("Alpha", "Able"))
    val inSearchHistoryOnly = buildCase(
      crn = "X12346",
      nomsNumber = "PRI2",
      staff = staff,
      name = buildName("Bravo", "Baker"),
    )
    val inNoList = buildCase(crn = "X12347", nomsNumber = "PRI3", staff = staff, name = buildName("Charlie", "Clark"))
    val cases = listOf(inCustomList, inSearchHistoryOnly, inNoList)
    stubCaseListForCrns(cases)
    caseRepository.saveAllAndFlush(cases.map { case -> buildCaseEntity { withCrn(case.crn) } })
    addToUserList(inCustomList.crn, CaseListType.CUSTOM)
    addToUserList(inSearchHistoryOnly.crn, CaseListType.SEARCH_HISTORY)

    val response = getCaseListResponse().data

    assertThat(response.filter { it.inUsersCustomList }.map { it.crn }).containsExactly(inCustomList.crn)
  }

  @Test
  fun `should hydrate a newly created case with real upstream data`() {
    val crn = "X12345"
    val nomsNumber = "12345"
    val deliusName = buildName("NewForename", "NewSurname")
    val case = stubNewCase(crn = crn, nomsNumber = nomsNumber, deliusName = deliusName)

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = listOf(case),
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(USERNAME_OF_LOGGED_IN_DELIUS_USER, accessibleCrns = listOf(crn))

    assertThat(caseRepository.findByCrn(crn)).isNull()

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(1)

    val createdCase = caseRepository.findByCrn(crn)!!
    assertThat(createdCase.tierScore).isEqualTo("B")
    assertThat(createdCase.firstName).isEqualTo(deliusName.forename)
    assertThat(createdCase.lastName).isEqualTo(deliusName.surname)
    assertThat(createdCase.roshLevelCode).isEqualTo(case.roshLevel?.code)
    assertThat(createdCase.assignedToUsername).isEqualTo(deliusUser.username)

    val currentAccommodation = createdCase.currentAccommodation!!
    assertThat(currentAccommodation.type?.code).isEqualTo("HMP")
    assertThat(currentAccommodation.status?.code).isEqualTo("C")
    assertThat(currentAccommodation.status?.description).isEqualTo("Custody")
    assertThat(currentAccommodation.address.buildingName).isEqualTo("HMP Test Prison")

    val nextAccommodation = createdCase.nextAccommodation!!
    assertThat(nextAccommodation.type?.code).isEqualTo("A02")
    assertThat(nextAccommodation.type?.description).isEqualTo("Approved Premises")
    assertThat(nextAccommodation.status?.code).isEqualTo("PR1")
    assertThat(nextAccommodation.status?.description).isEqualTo("Proposed for Resettlement")
    assertThat(nextAccommodation.address.postcode).isEqualTo("AP1 1AP")
    assertThat(nextAccommodation.address.thoroughfareName).isEqualTo("AP House")
    assertThat(nextAccommodation.address.dependentLocality).isEqualTo("AP Area")
    assertThat(nextAccommodation.address.postTown).isEqualTo("AP Town")

    assertThat(createdCase.accommodationStatus).isEqualTo(CaseAccommodationStatus.TRANSIENT)
    assertThat(caseRefreshRequestRepository.findAll()).isEmpty()
  }

  @Nested
  inner class UpstreamFailuresWhenCreatingCases {
    private val crn = "X543211"
    private val nomsNumber = "543211"

    @BeforeEach
    fun setup() {
      val case = stubNewCase(crn = crn, nomsNumber = nomsNumber, deliusName = buildName("NewForename", "NewSurname"))
      SasAndDeliusStubs.stubCaseList(
        deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
        cases = listOf(case),
        pageSize = pageSize.toInt(),
      )
      ProbationAccessControlStubs.postUserAccessForCrns(USERNAME_OF_LOGGED_IN_DELIUS_USER, accessibleCrns = listOf(crn))
      SasAndDeliusStubs.stubGetCase(crn = crn, response = case)
    }

    @Test
    fun `should create a partial case and request a refresh on case-list when the tier API returns a server error`() {
      TierStubs.getTierServerErrorResponse(crn)

      getCaseListResponse()

      assertPartialCaseWithLiveRefreshRequest()
    }

    @Test
    fun `should create a partial case and request a refresh on case-list when the tier API returns not found`() {
      TierStubs.getTierNotFoundResponse(crn)

      getCaseListResponse()

      assertPartialCaseWithLiveRefreshRequest()
    }

    @Test
    fun `should create a populated case without a refresh request on case-list when CAS1 and CAS3 return not found`() {
      ApprovedPremisesStubs.getCas1CurrentApplicationNoContentResponse(crn)
      ApprovedPremisesStubs.getCas3CurrentApplicationNoContentResponse(crn)

      getCaseListResponse()

      val createdCase = caseRepository.findByCrn(crn)!!
      assertThat(createdCase.tierScore).isEqualTo("B")
      assertThat(createdCase.firstName).isEqualTo("NewForename")
      assertThat(caseRefreshRequestRepository.findAll()).isEmpty()
    }

    @Test
    fun `should create a partial case and request a refresh on search when the tier API returns a server error`() {
      TierStubs.getTierServerErrorResponse(crn)

      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchangeSuccessfully()

      assertPartialCaseWithLiveRefreshRequest()
    }

    @Test
    fun `should persist each new case against the correct CRN when tier fails for one of two new cases`() {
      val otherCrn = "X543212"
      val otherNomsNumber = "543212"
      val failingCase = stubNewCase(
        crn = crn,
        nomsNumber = nomsNumber,
        deliusName = buildName(
          "FailingForename",
          "FailingSurname",
        ),
      )
      val otherCase = stubNewCase(
        crn = otherCrn,
        nomsNumber = otherNomsNumber,
        deliusName = buildName("OtherForename", "OtherSurname"),
      )

      SasAndDeliusStubs.stubCaseList(
        deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
        cases = listOf(failingCase, otherCase),
        pageSize = pageSize.toInt(),
      )
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(crn, otherCrn),
      )
      TierStubs.getTierServerErrorResponse(crn)

      getCaseListResponse()

      val failedCaseEntity = caseRepository.findByCrn(crn)!!
      assertThat(failedCaseEntity.tierScore).isNull()
      assertThat(failedCaseEntity.firstName).isEqualTo("FailingForename")
      assertThat(failedCaseEntity.lastName).isEqualTo("FailingSurname")

      val successfulCaseEntity = caseRepository.findByCrn(otherCrn)!!
      assertThat(successfulCaseEntity.tierScore).isEqualTo("B")
      assertThat(successfulCaseEntity.firstName).isEqualTo("OtherForename")
      assertThat(successfulCaseEntity.lastName).isEqualTo("OtherSurname")

      val refreshRequests = caseRefreshRequestRepository.findAll()
      assertThat(refreshRequests).hasSize(1)
      assertThat(refreshRequests.single().caseId).isEqualTo(failedCaseEntity.id)
      assertThat(refreshRequests.single().priority).isEqualTo(CaseRefreshPriority.LIVE)
      assertThat(refreshRequests.single().status).isEqualTo(CaseRefreshRequestStatus.PENDING)
    }

    private fun assertPartialCaseWithLiveRefreshRequest() {
      val createdCase = caseRepository.findByCrn(crn)!!
      assertThat(createdCase.tierScore).isNull()
      assertThat(createdCase.firstName).isEqualTo("NewForename")
      assertThat(createdCase.lastName).isEqualTo("NewSurname")
      assertThat(createdCase.currentAccommodation).isNotNull
      assertThat(createdCase.nextAccommodation).isNotNull

      val refreshRequest = caseRefreshRequestRepository.findAll().single()
      assertThat(refreshRequest.caseId).isEqualTo(createdCase.id)
      assertThat(refreshRequest.priority).isEqualTo(CaseRefreshPriority.LIVE)
      assertThat(refreshRequest.status).isEqualTo(CaseRefreshRequestStatus.PENDING)
    }
  }

  @Test
  fun `should source forename, surname, dateOfBirth, tierScore and accommodationSummaries from CaseEntity`() {
    val crn = "crnWithDivergentDbAndDeliusData"
    val staff = buildOfficer(username = deliusUser.username)

    // the Delius/SAS stub returns one set of name/dateOfBirth values...
    val deliusName = buildName("DeliusForename", "DeliusSurname")
    val case = buildCase(
      crn = crn,
      staff = staff,
      name = deliusName,
      dateOfBirth = LocalDate.of(1975, 6, 15),
    )
    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = listOf(case),
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(USERNAME_OF_LOGGED_IN_DELIUS_USER, accessibleCrns = listOf(crn))

    // different data in DB to verify that the API returns the DB data when v2 is enabled
    val preSeededCaseEntity = buildCaseEntity(
      firstName = "DbForename",
      lastName = "DbSurname",
      dateOfBirth = LocalDate.of(1990, 1, 1),
      tierScore = "D2",
    ) {
      withCrn(crn)
      currentAccommodation = buildAccommodationSummaryDto(
        crn = crn,
        status = buildAccommodationStatusDto(code = "C", description = "Custody"),
        type = buildAccommodationTypeDto(code = "HMP", description = "Prison"),
      )
      nextAccommodation = buildAccommodationSummaryDto(
        crn = crn,
        status = buildAccommodationStatusDto(code = "PR", description = "Proposed"),
        type = buildAccommodationTypeDto(code = "A07A", description = "Friends/Family (transient)"),
      )
      accommodationStatus = CaseAccommodationStatus.RISK_OF_NO_FIXED_ABODE
    }
    caseRepository.saveAndFlush(preSeededCaseEntity)

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data[0].forename").isEqualTo(preSeededCaseEntity.firstName)
      .jsonPath("$.data[0].surname").isEqualTo(preSeededCaseEntity.lastName)
      .jsonPath("$.data[0].dateOfBirth").isEqualTo("1990-01-01")
      .jsonPath("$.data[0].tierScore").isEqualTo(preSeededCaseEntity.tierScore)
      .jsonPath("$.data[0].accommodationSummaries.caseAccommodationStatus").isEqualTo("RISK_OF_NO_FIXED_ABODE")
      .jsonPath("$.data[0].accommodationSummaries.currentAccommodation.status.code").isEqualTo("C")
      .jsonPath("$.data[0].accommodationSummaries.currentAccommodation.status.description").isEqualTo("Custody")
      .jsonPath("$.data[0].accommodationSummaries.currentAccommodation.type.code").isEqualTo("HMP")
      .jsonPath("$.data[0].accommodationSummaries.nextAccommodation.status.code").isEqualTo("PR")
      .jsonPath("$.data[0].accommodationSummaries.nextAccommodation.status.description").isEqualTo("Proposed")
      .jsonPath("$.data[0].accommodationSummaries.nextAccommodation.type.code").isEqualTo("A07A")
      .jsonPath("$.data[0].accommodationSummaries.nextAccommodation.type.description").isEqualTo(
        "Friends/Family (transient)",
      )
  }

  @Test
  fun `should source prisonNumber, riskLevel and assignedTo from CaseEntity`() {
    val crn = "X12345"
    val staff = buildOfficer(name = buildName("DeliusForename", "DeliusSurname"), username = deliusUser.username)
    val case = buildCase(
      crn = crn,
      nomsNumber = "PRI1",
      staff = staff,
      roshLevel = buildRoshLevel("RLRH", "Low"),
    )
    stubCaseListForCrns(listOf(case))
    caseRepository.saveAndFlush(
      buildCaseEntity(
        roshLevelCode = "RHRH",
        assignedToForename = "DbForename",
        assignedToSurname = "DbSurname",
        assignedToUsername = deliusUser.username,
      ) {
        withCrn(crn)
        withPrisonNumber("PRI2")
      },
    )

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(1)
      .jsonPath("$.data[0].prisonNumber").isEqualTo("PRI2")
      .jsonPath("$.data[0].riskLevel").isEqualTo("HIGH")
      .jsonPath("$.data[0].assignedTo.forename").isEqualTo("DbForename")
  }

  @Test
  fun `should fall back to delius for assignedTo when the row has none yet`() {
    val crn = "X12345"
    stubCaseListForCrns(
      listOf(
        buildCase(
          crn = crn,
          staff = buildOfficer(name = buildName("DeliusForename", "DeliusSurname"), username = deliusUser.username),
        ),
      ),
    )
    caseRepository.saveAndFlush(buildCaseEntity { withCrn(crn) })

    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(1)
      .jsonPath("$.data[0].crn").isEqualTo(crn)
      .jsonPath("$.data[0].assignedTo.forename").isEqualTo("DeliusForename")
      .jsonPath("$.data[0].assignedTo.username").isEqualTo(deliusUser.username)
  }

  @Test
  fun `should not fail the case list when delius returns a case that is archived in the DB`() {
    val archivedCrn = "X12345"
    val activeCrn = "X12346"
    val staff = buildOfficer(username = deliusUser.username)
    stubCaseListForCrns(
      listOf(
        buildCase(crn = archivedCrn, nomsNumber = "PRI1", staff = staff),
        buildCase(crn = activeCrn, nomsNumber = "PRI2", staff = staff),
      ),
    )
    caseRepository.saveAllAndFlush(
      listOf(
        buildCaseEntity(archived = true) { withCrn(archivedCrn) },
        buildCaseEntity { withCrn(activeCrn) },
      ),
    )

    val response = getCaseListResponse().data

    assertThat(response.map { it.crn }).containsExactlyInAnyOrder(archivedCrn, activeCrn)
    assertThat(response.single { it.crn == archivedCrn }.forename).isNull()
  }

  @Test
  fun `should save all cases in the case list response`() {
    val team = buildCaseTeam("TestTeam")
    val staff = buildOfficer(username = deliusUser.username)
    val assignedCase = buildCase(crn = "crn1", staff = staff, team = team)

    val otherStaff = buildOfficer(username = "otherStaff", code = "otherStaff")
    val teamCase = buildCase(crn = "crn2", nomsNumber = "noms2", staff = otherStaff, team = team)

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = deliusUser.username,
      cases = listOf(assignedCase, teamCase),
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(
      deliusUser.username,
      accessibleCrns = listOf(assignedCase.crn, teamCase.crn),
    )

    assertThat(caseRepository.findAll()).hasSize(0)

    // request with no parameters defaults to only the cases assigned to the user, so should only return `assignedCase`
    webTestClient.get().uri { it.path("/case-list").build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(1)
      .jsonPath("$.data[0].assignedTo.username").isEqualTo("DELIUS_USER")

    assertThat(caseRepository.findAll()).hasSize(2)

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = deliusUser.username,
      teamCode = team.code,
      cases = listOf(teamCase),
      pageSize = pageSize.toInt(),
    )

    webTestClient.get().uri { it.path("/case-list").queryParam("teamCode", team.code).build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody()
      .jsonPath("$.data.length()").isEqualTo(1)
      .jsonPath("$.data[0].assignedTo.username").isEqualTo("otherStaff")

    assertThat(caseRepository.findAll()).hasSize(2)
  }

  @Test
  fun `should filter cases based on provided search parameters`() {
    val caseList = stubCaseList()
    seedAllCaseEntities(caseList)
    stubAdditionalCorePersonRecords()

    val failures = mutableListOf<String>()

    caseListFilters().forEach { filter ->
      val response = webTestClient.get().uri {
        it.path("/case-list")
          .queryParam(filter.queryParameter, filter.value).build()
      }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectApiResponse<List<CaseDto>>()
        .data
      try {
        assertAll(
          { assertThat(response.size).isEqualTo(filter.expectedResultSize) },
          { filter.assertions.forEach { assertion -> assertion(response) } },
        )
      } catch (e: AssertionError) {
        log.error(e.stackTraceToString())
        failures += "Expected: ${filter.expectedResultSize} but was: ${response.size} \n$filter"
      }
    }
    assertThat(failures)
      .withFailMessage("Incorrect result for:\n%s", failures.joinToString("\n"))
      .isEmpty()
  }

  @Nested
  inner class LimitedAccess {
    private val accessibleCrn = "X12345"
    private val restrictedCrn = "X12346"

    @BeforeEach
    fun setup() {
      val staff = buildOfficer(username = deliusUser.username)
      SasAndDeliusStubs.stubCaseList(
        deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
        cases = listOf(
          buildCase(crn = accessibleCrn, nomsNumber = "PRI1", staff = staff),
          buildCase(
            crn = restrictedCrn,
            nomsNumber = "PRI2",
            staff = staff,
            name = buildName("RestrictedForename", "RestrictedSurname"),
          ),
        ),
        pageSize = pageSize.toInt(),
      )
    }

    @Test
    fun `should check access for every crn in the case list with probation access control`() {
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(accessibleCrn),
        restrictedCrns = listOf(restrictedCrn),
      )

      val response = getCaseListResponse().data

      assertThat(response.single { it.crn == accessibleCrn }.userAccess).isEqualTo(UserAccess.FULL)
      assertThat(response.single { it.crn == restrictedCrn }.userAccess).isEqualTo(UserAccess.LIMITED)
      sasWiremock.verify(
        1,
        WireMock.postRequestedFor(WireMock.urlPathEqualTo("/user/$USERNAME_OF_LOGGED_IN_DELIUS_USER/access"))
          .withRequestBody(WireMock.equalToJson(jsonMapper.writeValueAsString(listOf(accessibleCrn, restrictedCrn)))),
      )
    }

    @Test
    fun `should not match a restricted case by name when searching`() {
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(accessibleCrn),
        restrictedCrns = listOf(restrictedCrn),
      )

      webTestClient.get()
        .uri { it.path("/case-list").queryParam("searchTerm", "RestrictedForename RestrictedSurname").build() }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .jsonPath("$.data.length()").isEqualTo(0)
    }

    @Test
    fun `returns ServerError when probation access control returns ServerError`() {
      ProbationAccessControlStubs.postUserAccessServerError(USERNAME_OF_LOGGED_IN_DELIUS_USER)

      webTestClient.get().uri("/case-list")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }
  }

  @Nested
  inner class AssignedToUsername {
    private val assignedToUsername = "otherStaff"
    private val accessibleCrn = "X12345"
    private val restrictedCrn = "X12346"

    @BeforeEach
    fun setup() {
      val staff = buildOfficer(username = assignedToUsername, code = "otherStaff")
      SasAndDeliusStubs.stubCaseList(
        deliusUsername = assignedToUsername,
        cases = listOf(
          buildCase(crn = accessibleCrn, nomsNumber = "PRI1", staff = staff),
          buildCase(
            crn = restrictedCrn,
            nomsNumber = "PRI2",
            staff = staff,
            name = buildName("RestrictedForename", "RestrictedSurname"),
          ),
        ),
        pageSize = pageSize.toInt(),
      )
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(accessibleCrn),
        restrictedCrns = listOf(restrictedCrn),
      )
    }

    @Test
    fun `should return the cases assigned to the given username with access checked against the current user`() {
      val response = getAssignedToCaseList().data

      assertThat(response.map { it.crn }).containsExactlyInAnyOrder(accessibleCrn, restrictedCrn)
      assertThat(response.single { it.crn == accessibleCrn }.assignedTo?.username).isEqualTo(assignedToUsername)
      assertThat(response.single { it.crn == accessibleCrn }.userAccess).isEqualTo(UserAccess.FULL)
      assertThat(response.single { it.crn == restrictedCrn }.userAccess).isEqualTo(UserAccess.LIMITED)
      sasWiremock.verify(0, getRequestedFor(WireMock.urlPathEqualTo("/case-list/$USERNAME_OF_LOGGED_IN_DELIUS_USER")))
      sasWiremock.verify(
        1,
        WireMock.postRequestedFor(WireMock.urlPathEqualTo("/user/$USERNAME_OF_LOGGED_IN_DELIUS_USER/access"))
          .withRequestBody(WireMock.equalToJson(jsonMapper.writeValueAsString(listOf(accessibleCrn, restrictedCrn)))),
      )
      sasWiremock.verify(0, WireMock.postRequestedFor(WireMock.urlPathEqualTo("/user/$assignedToUsername/access")))
      assertThat(caseRepository.findAll()).hasSize(2)
    }

    @Test
    fun `should ignore a blank teamCode when assignedToUsername is provided`() {
      webTestClient.get().uri {
        it.path("/case-list")
          .queryParam("assignedToUsername", assignedToUsername)
          .queryParam("teamCode", " ")
          .build()
      }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .jsonPath("$.data.length()").isEqualTo(2)
    }

    @Test
    fun `should return the current user's cases when assignedToUsername is blank`() {
      val currentUserCrn = "X12347"
      SasAndDeliusStubs.stubCaseList(
        deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
        cases = listOf(
          buildCase(crn = currentUserCrn, nomsNumber = "PRI3", staff = buildOfficer(username = deliusUser.username)),
        ),
        pageSize = pageSize.toInt(),
      )
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(currentUserCrn),
      )

      webTestClient.get().uri { it.path("/case-list").queryParam("assignedToUsername", " ").build() }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .jsonPath("$.data.length()").isEqualTo(1)
        .jsonPath("$.data[0].crn").isEqualTo(currentUserCrn)

      sasWiremock.verify(0, getRequestedFor(WireMock.urlPathEqualTo("/case-list/$assignedToUsername")))
    }

    @Test
    fun `should apply the other filters to the cases assigned to the given username`() {
      webTestClient.get().uri {
        it.path("/case-list")
          .queryParam("assignedToUsername", assignedToUsername)
          .queryParam("searchTerm", accessibleCrn)
          .build()
      }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .jsonPath("$.data.length()").isEqualTo(1)
        .jsonPath("$.data[0].crn").isEqualTo(accessibleCrn)
    }

    @Test
    fun `should return the case list with an upstream failure when delius returns NotFound for the username`() {
      val unknownUsername = "unknownStaff"
      SasAndDeliusStubs.stubCaseListNotFoundFailure(unknownUsername)

      webTestClient.get().uri { it.path("/case-list").queryParam("assignedToUsername", unknownUsername).build() }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .jsonPath("$.data.length()").isEqualTo(0)
        .jsonPath("$.upstreamFailures.length()").isEqualTo(1)
        .jsonPath("$.upstreamFailures[0].endpoint").isEqualTo("getCaseListByUsername${unknownUsername}0")
    }

    @Test
    fun `returns BadRequest when teamCode and assignedToUsername are both provided`() {
      webTestClient.get().uri {
        it.path("/case-list")
          .queryParam("assignedToUsername", assignedToUsername)
          .queryParam("teamCode", "ABC123")
          .build()
      }
        .withDeliusUserJwt()
        .exchange()
        .expectStatus().isBadRequest
        .expectBody()
        .jsonPath("$.userMessage").isEqualTo(
          "Validation failure: teamCode and assignedToUsername cannot both be provided",
        )
    }

    private fun getAssignedToCaseList() = webTestClient.get()
      .uri { it.path("/case-list").queryParam("assignedToUsername", assignedToUsername).build() }
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectApiResponse<List<CaseDto>>()
  }

  @Nested
  inner class SearchByCrn {
    @AfterEach
    fun teardown() {
      clock.reset()
    }

    @Test
    fun `should return a CaseDto for a case that exists`() {
      val crn = "a123456"
      val normalisedCrn = crn.uppercase()
      val case = buildCase(crn = normalisedCrn, nomsNumber = nomsNumbers[5])
      SasAndDeliusStubs.stubGetCase(crn = case.crn, response = case)
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(normalisedCrn),
      )
      seedAllCaseEntities(listOf(case), "A1")

      assertThat(caseRepository.findAll().size).isEqualTo(1)
      webTestClient.get().uri { it.path("/search/$crn").build() }
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody()
        .json(expectedGetCaseResponseSearch())

      assertThat(caseRepository.findAll().size).isEqualTo(1)

      sasWiremock.verify(
        1,
        getRequestedFor(WireMock.urlPathMatching("/case/$normalisedCrn")),
      )
    }

    @Test
    fun `should flag the found case as in the user's custom list when it is`() {
      val crn = "G123456"
      stubSearchableCase(crn)
      addToUserList(crn, CaseListType.CUSTOM)

      assertThat(searchByCrnResponse(crn).data.inUsersCustomList).isTrue()
    }

    @Test
    fun `should not flag the found case as in the user's custom list when it is only in the search history`() {
      val crn = "H123456"
      stubSearchableCase(crn)
      addToUserList(crn, CaseListType.SEARCH_HISTORY)

      assertThat(searchByCrnResponse(crn).data.inUsersCustomList).isFalse()
    }

    @Test
    fun `should add the found case to the user's search history`() {
      val crn = "F123456"
      val now = Instant.parse("2026-11-09T10:00:00Z")
      clock.freezeAt(now)
      stubSearchableCase(crn)

      searchByCrn(crn)

      val entry = userCaseListEntryRepository
        .findAllBySasUserIdAndListType(deliusUser.id, CaseListType.SEARCH_HISTORY)
        .single()
      assertThat(entry.sasCaseId).isEqualTo(caseRepository.findByCrn(crn)!!.id)
      assertThat(entry.createdAt).isEqualTo(now)
      assertThat(entry.lastUpdatedAt).isEqualTo(now)
      assertThat(userCaseListEntryRepository.findAllBySasUserIdAndListType(deliusUser.id, CaseListType.CUSTOM))
        .isEmpty()
    }

    @Test
    fun `should update last updated at when a case already in the search history is searched again`() {
      val crn = "G123456"
      val firstSearchAt = Instant.parse("2026-11-09T10:00:00Z")
      val secondSearchAt = firstSearchAt.plusSeconds(3600)
      stubSearchableCase(crn)

      clock.freezeAt(firstSearchAt)
      searchByCrn(crn)
      clock.freezeAt(secondSearchAt)
      searchByCrn(crn)

      val entry = userCaseListEntryRepository
        .findAllBySasUserIdAndListType(deliusUser.id, CaseListType.SEARCH_HISTORY)
        .single()
      assertThat(entry.createdAt).isEqualTo(firstSearchAt)
      assertThat(entry.lastUpdatedAt).isEqualTo(secondSearchAt)
    }

    @Test
    fun `should only keep the 10 most recently searched cases in the search history`() {
      val now = Instant.parse("2026-11-09T10:00:00Z")
      val existingCases = seedSearchHistory(cases = List(10) { buildCaseEntity() }, now = now)
      val oldestCase = existingCases.last()

      val crn = "H123456"
      clock.freezeAt(now)
      stubSearchableCase(crn)
      searchByCrn(crn)

      val searchHistoryCaseIds = searchHistoryCaseIds()
      assertThat(searchHistoryCaseIds).hasSize(10)
      assertThat(searchHistoryCaseIds).contains(caseRepository.findByCrn(crn)!!.id)
      assertThat(searchHistoryCaseIds).doesNotContain(oldestCase.id)
    }

    @Test
    fun `should not remove any entries when adding a case brings the search history up to the limit`() {
      val now = Instant.parse("2026-11-09T10:00:00Z")
      val existingCases = seedSearchHistory(cases = List(9) { buildCaseEntity() }, now = now)

      val crn = "K123456"
      clock.freezeAt(now)
      stubSearchableCase(crn)
      searchByCrn(crn)

      assertThat(searchHistoryCaseIds()).containsExactlyInAnyOrderElementsOf(
        existingCases.map { it.id } + caseRepository.findByCrn(crn)!!.id,
      )
    }

    @Test
    fun `should not remove entries and make the case most recent when re-searching in a full search history`() {
      val now = Instant.parse("2026-11-09T10:00:00Z")
      val oldestCrn = "L123456"
      val existingCases = seedSearchHistory(
        cases = List(9) { buildCaseEntity() } + buildCaseEntity { withCrn(oldestCrn) },
        now = now,
      )
      val oldestCase = existingCases.last()

      clock.freezeAt(now)
      stubSearchableCase(oldestCrn)
      searchByCrn(oldestCrn)

      assertThat(searchHistoryCaseIds()).containsExactlyInAnyOrderElementsOf(existingCases.map { it.id })
      val mostRecentEntry = userCaseListEntryRepository
        .findAllBySasUserIdAndListType(deliusUser.id, CaseListType.SEARCH_HISTORY)
        .maxBy { it.lastUpdatedAt }
      assertThat(mostRecentEntry.sasCaseId).isEqualTo(oldestCase.id)
      assertThat(mostRecentEntry.lastUpdatedAt).isEqualTo(now)
    }

    @Test
    fun `should not add to the search history when delius returns NotFound error`() {
      val crn = "J123456"
      SasAndDeliusStubs.stubGetCaseNotFoundFailure(crn)

      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .isNotFound

      assertThat(userCaseListEntryRepository.findAll()).isEmpty()
    }

    private fun stubSearchableCase(crn: String) {
      SasAndDeliusStubs.stubGetCase(crn = crn, response = buildCase(crn = crn))
      ProbationAccessControlStubs.postUserAccessForCrns(USERNAME_OF_LOGGED_IN_DELIUS_USER, accessibleCrns = listOf(crn))
    }

    private fun searchByCrnResponse(crn: String) = webTestClient.get().uri("/search/$crn")
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectApiResponse<CaseDto>()

    private fun searchByCrn(crn: String) {
      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchangeSuccessfully()
    }

    private fun seedSearchHistory(cases: List<CaseEntity>, now: Instant): List<CaseEntity> {
      caseRepository.saveAllAndFlush(cases)
      userCaseListEntryRepository.saveAllAndFlush(
        cases.mapIndexed { index, case ->
          buildUserCaseListEntryEntity(
            sasUserId = deliusUser.id,
            sasCaseId = case.id,
            listType = CaseListType.SEARCH_HISTORY,
            createdAt = now.minusSeconds(3600L * (index + 1)),
          )
        },
      )
      return cases
    }

    private fun searchHistoryCaseIds() = userCaseListEntryRepository
      .findAllBySasUserIdAndListType(deliusUser.id, CaseListType.SEARCH_HISTORY)
      .map { it.sasCaseId }

    @ParameterizedTest
    @ValueSource(strings = ["123456", "AB12345", "A12345", "A1234567", "A12B456"])
    fun `returns BadRequest when crn format is invalid`(crn: String) {
      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus().isBadRequest
        .expectBody()
        .jsonPath("$.userMessage").isEqualTo("Validation failure: searchCaseByCrn.crn: CRN must be in format A123456")
        .jsonPath("$.developerMessage").isEqualTo("searchCaseByCrn.crn: CRN must be in format A123456")
    }

    @Test
    fun `returns NotFound error when delius returns NotFound error`() {
      val crn = "B123456"
      SasAndDeliusStubs.stubGetCaseNotFoundFailure(crn)
      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .isNotFound
    }

    @Test
    fun `returns ServerError when delius returns ServerError`() {
      val crn = "C123456"
      SasAndDeliusStubs.stubGetCaseFailure(crn)
      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }

    @Test
    fun `should return a limited case when probation access control excludes the user`() {
      val crn = "D123456"
      val case = buildCase(crn = crn)
      SasAndDeliusStubs.stubGetCase(crn = crn, response = case)
      ProbationAccessControlStubs.postUserAccessForCrns(USERNAME_OF_LOGGED_IN_DELIUS_USER, excludedCrns = listOf(crn))

      val response = webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectApiResponse<CaseDto>()

      assertThat(response.data).isEqualTo(
        CaseDto(crn = crn, userAccess = UserAccess.LIMITED, limitedAccess = true, inUsersCustomList = false),
      )
    }

    @Test
    fun `returns ServerError when probation access control returns ServerError`() {
      val crn = "E123456"
      val case = buildCase(crn = crn)
      SasAndDeliusStubs.stubGetCase(crn = crn, response = case)
      ProbationAccessControlStubs.postUserAccessServerError(USERNAME_OF_LOGGED_IN_DELIUS_USER)

      webTestClient.get().uri("/search/$crn")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }
  }

  @Test
  fun `returns NotFound error when delius returns NotFound error`() {
    val crn = crns[0]
    SasAndDeliusStubs.stubGetCaseNotFoundFailure(crn)
    webTestClient.get().uri("/cases/$crn")
      .withDeliusUserJwt()
      .exchange()
      .expectStatus()
      .isNotFound
  }

  private fun caseListFilters() = listOf(
    CaseListFilter("searchTerm", "AAAAA", 0),
    CaseListFilter("searchTerm", "FAKECRN1", 1, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "FIR", 17, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "first", 17, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "FiRsT M", 0, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "FiRsT M Last", 0, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "fOrst Last", 0),
    CaseListFilter("searchTerm", "last first", 17, listOf(containsNoLimitedCases())),
    CaseListFilter("searchTerm", "Zack", 1, listOf(containsNoLimitedCases())),
    CaseListFilter("riskLevel", "VERY_HIGH", 17, listOf(containsNoLimitedCases())),
    CaseListFilter("riskLevel", "MEDIUM", 1, listOf(containsNoLimitedCases())),
    CaseListFilter("riskLevel", "LOW", 0),
    CaseListFilter("riskLevel", "", 20, listOf(containsAllCaseTypes())),
    CaseListFilter("teamCode", "", 20, listOf(containsAllCaseTypes())),
    CaseListFilter("teamCode", "ABC123", 20, listOf(containsAllCaseTypes())),
    CaseListFilter("teamCode", "OTHERTEAM", 0),
    CaseListFilter("peopleType", "HOUSED", 18),
    CaseListFilter("peopleType", "NFA_RISK", 2),
  )

  private fun containsNoLimitedCases(): (List<CaseDto>) -> Unit = { response ->
    assertThat(response.map { it.userAccess })
      .doesNotContain(UserAccess.LIMITED)
  }

  private fun containsAllCaseTypes(): (List<CaseDto>) -> Unit = { response ->
    assertThat(response.map { it.userAccess })
      .contains(UserAccess.FULL, UserAccess.LIMITED)
  }

  private data class CaseListFilter(
    val queryParameter: String,
    val value: String,
    val expectedResultSize: Int,
    val assertions: List<(List<CaseDto>) -> Unit> = emptyList(),
  )

  private fun addToUserList(crn: String, listType: CaseListType) {
    val caseEntity = caseRepository.findByCrn(crn) ?: caseRepository.saveAndFlush(buildCaseEntity { withCrn(crn) })
    userCaseListEntryRepository.saveAndFlush(
      buildUserCaseListEntryEntity(sasUserId = deliusUser.id, sasCaseId = caseEntity.id, listType = listType),
    )
  }

  private fun getCaseDto(crn: String) = webTestClient.get().uri("/cases/$crn")
    .withDeliusUserJwt()
    .exchangeSuccessfully()
    .expectApiResponse<CaseDto>()

  private fun getCaseResponse(crn: String) = webTestClient.get().uri("/cases/$crn")
    .withDeliusUserJwt()
    .exchangeSuccessfully()
    .expectBody<String>()

  private fun getCaseListResponse() = webTestClient.get().uri { it.path("/case-list").build() }
    .withDeliusUserJwt()
    .exchangeSuccessfully()
    .expectApiResponse<List<CaseDto>>()

  @Test
  fun `should get case`() {
    val case = stubGetCase()
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = listOf(case.crn),
    )

    getCaseResponse(case.crn).value {
      assertThatJson(it!!).matchesExpectedJson(expectedGetCaseResponse())
    }
  }

  @Test
  fun `should flag a case as in the user's custom list when it is`() {
    val case = stubGetCase()
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = listOf(case.crn),
    )
    addToUserList(case.crn, CaseListType.CUSTOM)

    assertThat(getCaseDto(case.crn).data.inUsersCustomList).isTrue()
  }

  @Test
  fun `should not flag a case as in the user's custom list when it is only in the search history`() {
    val case = stubGetCase()
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = listOf(case.crn),
    )
    addToUserList(case.crn, CaseListType.SEARCH_HISTORY)

    assertThat(getCaseDto(case.crn).data.inUsersCustomList).isFalse()
  }

  @Nested
  inner class GetCaseLimitedAccess {
    @Test
    fun `should return a limited case when probation access control restricts the user`() {
      val case = stubGetCase()
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        restrictedCrns = listOf(case.crn),
      )

      val response = webTestClient.get().uri("/cases/${case.crn}")
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectApiResponse<CaseDto>()

      assertThat(response.data).isEqualTo(
        CaseDto(crn = case.crn, userAccess = UserAccess.LIMITED, limitedAccess = true, inUsersCustomList = false),
      )
      sasWiremock.verify(
        1,
        WireMock.postRequestedFor(WireMock.urlPathEqualTo("/user/$USERNAME_OF_LOGGED_IN_DELIUS_USER/access"))
          .withRequestBody(WireMock.equalToJson(jsonMapper.writeValueAsString(listOf(case.crn)))),
      )
    }

    @Test
    fun `should return a full case with limitedAccess when the user can see a restricted case`() {
      val case = stubGetCase(limitedAccess = true)
      ProbationAccessControlStubs.postUserAccessForCrns(
        USERNAME_OF_LOGGED_IN_DELIUS_USER,
        accessibleCrns = listOf(case.crn),
      )

      val response = webTestClient.get().uri("/cases/${case.crn}")
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectApiResponse<CaseDto>()

      assertThat(response.data.userAccess).isEqualTo(UserAccess.FULL)
      assertThat(response.data.limitedAccess).isTrue()
    }

    @Test
    fun `returns ServerError when probation access control returns ServerError`() {
      val case = stubGetCase()
      ProbationAccessControlStubs.postUserAccessServerError(USERNAME_OF_LOGGED_IN_DELIUS_USER)

      webTestClient.get().uri("/cases/${case.crn}")
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }
  }

  private fun stubGetCase(limitedAccess: Boolean = false): Case {
    val case = buildCase(crn = crns[0], nomsNumber = nomsNumbers[0], limitedAccess = limitedAccess)
    SasAndDeliusStubs.stubGetCase(crn = case.crn, response = case)
    SasAndDeliusStubs.stubGetSexualOffenceRegistrations(
      case.crn,
      buildSexualOffenceRegistrations(case.crn),
    )
    return case
  }

  @Test
  fun `returns ServerError when delius returns ServerError`() {
    val crn = crns[0]
    SasAndDeliusStubs.stubGetCaseFailure(crn)
    webTestClient.get().uri("/cases/$crn")
      .withDeliusUserJwt()
      .exchange()
      .expectStatus()
      .is5xxServerError
  }

  @Test
  fun `returns ServerError when CPR returns ServerError`() {
    val crn = "12345"
    val case = buildCase(crn = crn)
    SasAndDeliusStubs.stubGetCase(crn, response = case)
    CorePersonRecordStubs.getCorePersonRecordServerErrorResponse(crn)
    webTestClient.get().uri("/cases/$crn")
      .withDeliusUserJwt()
      .exchange()
      .expectStatus()
      .is5xxServerError
  }

  @Test
  fun `returns NotFound error when CPR returns NotFound error`() {
    val crn = "12345"
    val case = buildCase(crn = crn)
    SasAndDeliusStubs.stubGetCase(crn, response = case)
    CorePersonRecordStubs.getCorePersonRecordNotFoundResponse(crn)
    webTestClient.get().uri("/cases/$crn")
      .withDeliusUserJwt()
      .exchange()
      .expectStatus()
      .isNotFound
  }

  @Nested
  inner class PostCas2Arrival {
    private val crn = "A123456"
    private val applicationId = "application-id"
    private val arrival = Cas2Arrival(
      markedAsArrivedDateTime = Instant.parse("2026-10-13T12:00:00Z"),
      arrivedByUsername = "DELIUS_USER",
    )

    @Test
    fun `returns 201 created if crn has applications with the application id`() {
      ApprovedPremisesStubs.postCas2ArrivalOKResponse(crn, applicationId)

      webTestClient.post().uri("/cases/$crn/applications/$applicationId/arrival")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(arrival)
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .isCreated

      sasWiremock.verify(
        1,
        WireMock.postRequestedFor(
          WireMock.urlPathEqualTo("/cas2/external/cases/$crn/applications/$applicationId/arrival"),
        )
          .withRequestBody(WireMock.equalToJson(jsonMapper.writeValueAsString(arrival))),
      )
    }

    @Test
    fun `returns ServerError when CAS API returns ServerError`() {
      ApprovedPremisesStubs.postCas2ArrivalServerErrorResponse(crn, applicationId)

      webTestClient.post().uri("/cases/$crn/applications/$applicationId/arrival")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(arrival)
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }

    @Test
    fun `returns ServerError when CAS API returns NotFound`() {
      ApprovedPremisesStubs.postCas2ArrivalNotFoundResponse(crn, applicationId)

      webTestClient.post().uri("/cases/$crn/applications/$applicationId/arrival")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(arrival)
        .withDeliusUserJwt()
        .exchange()
        .expectStatus()
        .is5xxServerError
    }
  }

  private fun stubInitialCorePersonRecords() {
    stubCorePersonRecord(
      crns[0],
      nomsNumbers[0],
      firstName = "First",
      lastName = "Last",
    )
    stubCorePersonRecord(
      crn = crns[1],
      prisonNumber = nomsNumbers[1],
      firstName = "Zack",
      lastName = "Smith",
    )
  }

  private fun stubCaseList(): List<Case> {
    val staff = buildOfficer(username = deliusUser.username)
    val cases = crns.mapIndexed { i, crn ->
      buildCase(
        staff = staff,
        crn = crn,
        nomsNumber = nomsNumbers[i],
        gender = when (i) {
          3, 6 -> "Female"
          4, 7 -> "Non-Specified"
          5, 8 -> "Not Known / Not Recorded"
          else -> "Male"
        },
        name = if (i == 1) buildName("Zack", "Aardvark") else buildName(),
        roshLevel = if (i == 1) {
          buildRoshLevel("RMRH", "Medium")
        } else {
          buildRoshLevel()
        },
        limitedAccess = when (i) {
          crns.size - 1, crns.size - 2 -> true
          else -> false
        },
      )
    }

    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = cases,
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = crns.dropLast(2),
      excludedCrns = listOf(crns[crns.size - 2]),
      restrictedCrns = listOf(crns.last()),
    )

    return cases
  }

  // tierScore values for the 10 crns pre-seeded in the SAS database ahead of the case-list
  // request; all other crns default to a null tierScore (created fresh with no tier data).
  private val tierScoresByCrn: Map<String, String?> = mapOf(
    crns[5] to "A1",
    crns[6] to "A1S",
    crns[7] to "C1",
    crns[8] to "B3",
    crns[9] to "B3",
    crns[10] to "B3",
    crns[11] to "B3",
    crns[12] to "B3",
    crns[13] to null,
    crns[14] to "D3",
  )

  // forename/surname/dateOfBirth are rendered from the CaseEntity in
  // the DB rather than the Delius/SAS stub, so pre-seed every crn with matching data to avoid
  // depending on the async CaseRefreshWorker to backfill newly created cases.
  private fun seedAllCaseEntities(cases: List<Case>, tierScore: String? = null) {
    val entities = cases.map { case ->
      buildCaseEntity(
        tierScore = tierScore ?: tierScoresByCrn[case.crn],
        firstName = case.name.forename,
        lastName = case.name.surname,
        dateOfBirth = case.dateOfBirth,
        roshLevelCode = case.roshLevel?.code,
        assignedToForename = case.staff.name.forename,
        assignedToSurname = case.staff.name.surname,
        assignedToUsername = case.staff.username,
        accommodationSummariesDto = buildAccommodationSummariesDto(),
      ) {
        withCrn(case.crn)
        case.nomsNumber?.let { withPrisonNumber(it) }
      }
    }

    caseRepository.saveAll(entities)
  }

  private fun stubCaseListForCrns(cases: List<Case>) {
    SasAndDeliusStubs.stubCaseList(
      deliusUsername = USERNAME_OF_LOGGED_IN_DELIUS_USER,
      cases = cases,
      pageSize = pageSize.toInt(),
    )
    ProbationAccessControlStubs.postUserAccessForCrns(
      USERNAME_OF_LOGGED_IN_DELIUS_USER,
      accessibleCrns = cases.map { it.crn },
    )
  }

  private fun stubAdditionalCorePersonRecords() {
    (2..4).forEach { stubCorePersonRecord(crns[it], nomsNumbers[it]) }

    CorePersonRecordStubs.getCorePersonRecordNotFoundResponse(crns[15])
    CorePersonRecordStubs.getCorePersonRecordServerErrorResponse(crns[16])

    (17..19).forEach {
      stubCorePersonRecord(
        crn = crns[it],
        prisonNumber = nomsNumbers[it],
        additionalCrns = listOf("ADDITIONAL$it"),
      )
    }
  }

  private fun stubNewCase(crn: String, nomsNumber: String, deliusName: Name): Case {
    val staff = buildOfficer(username = deliusUser.username)
    val dateOfBirth = LocalDate.of(1980, 3, 20)
    val case = buildCase(
      crn = crn,
      nomsNumber = nomsNumber,
      staff = staff,
      name = deliusName,
      dateOfBirth = dateOfBirth,
    )

    SasAndDeliusStubs.stubGetCase(crn = crn, response = case)
    stubCorePersonRecord(
      crn = crn,
      prisonNumber = nomsNumber,
      firstName = deliusName.forename,
      lastName = deliusName.surname,
    )
    TierStubs.getTierOKResponse(crn, buildTier(tierScore = "B"))
    PrisonerSearchStubs.getPrisonerOKResponse(
      prisonNumber = nomsNumber,
      response = buildPrisoner(
        prisonNumber = nomsNumber,
        inOutStatus = InOutStatus.IN,
        prisonName = "HMP Test Prison",
        releaseDate = LocalDate.of(2027, 1, 1),
      ),
    )
    val cas1Application = buildCas1ApplicationV2()
    val cas1UpcomingRequestForPlacement = buildCas1ExternalRequestForPlacementOutcomeDto(
      applicationId = cas1Application.id,
      placement = buildCas1PlacementV2(
        status = Cas1PlacementStatus.UPCOMING,
        canonicalArrivalDate = LocalDate.of(2026, 6, 1),
        premises = buildCas1ExternalPremisesV2Dto(
          postcode = "AP1 1AP",
          addressLine1 = "AP House",
          addressLine2 = "AP Area",
          town = "AP Town",
        ),
      ),
    )
    ApprovedPremisesStubs.getCas1CaseSummaryOKResponse(
      crn = crn,
      response = buildCas1CaseSummary(
        applications = listOf(cas1Application),
        requestForPlacements = listOf(cas1UpcomingRequestForPlacement),
      ),
    )

    return case
  }

  private fun stubCorePersonRecord(
    crn: String,
    prisonNumber: String,
    firstName: String? = null,
    lastName: String? = null,
    additionalCrns: List<String> = emptyList(),
    additionalPrisonNumbers: List<String> = emptyList(),
  ) {
    val crns = (listOf(crn) + additionalCrns).distinct()
    val prisonNumbers = (listOf(prisonNumber) + additionalPrisonNumbers).distinct()
    val record = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = crns, prisonNumbers = prisonNumbers),
      firstName = firstName,
      lastName = lastName,
    )

    CorePersonRecordStubs.getCorePersonRecordOKResponse(crn, record)
  }
}
