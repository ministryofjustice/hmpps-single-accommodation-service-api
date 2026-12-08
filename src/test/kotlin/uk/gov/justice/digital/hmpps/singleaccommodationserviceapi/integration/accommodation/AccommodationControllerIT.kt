package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.reactive.server.expectBody
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.assertions.assertThatJson
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressUsage
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressUsageCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressStatusCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressUsageCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.prisonersearch.InOutStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCanonicalAddress
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1CaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalPremisesV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3LatestBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3PremisesSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildIdentifiers
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPrisoner
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildProposedAccommodationEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withPrisonNumber
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationSettledType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.NextAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProposedAccommodationEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.VerificationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.AccommodationStatusRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.AccommodationTypeRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.ProposedAccommodationRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.EXPECTED_NO_FIXED_ABODE_RESPONSE
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedAccommodationStatusResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetAccommodationByIdResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetCurrentAccommodationCas1CurrentPremisesResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetCurrentAccommodationCas3CurrentPremisesResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetCurrentAccommodationPrisonResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetCurrentAccommodationResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetCurrentAccommodationWithAllUpstreamFailureResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetNextAccommodationProposedAccommodationResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetNextAccommodationWithUpstreamFailureResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedGetNextAccommodationsResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.accommodation.json.expectedRiskOfNoFixedAbodeResponse
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.ApprovedPremisesStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.CorePersonRecordStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.HmppsAuthStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.PrisonerSearchStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

@Suppress("LargeClass")
class AccommodationControllerIT : IntegrationTestBase() {
  @Autowired
  private lateinit var accommodationTypeRepository: AccommodationTypeRepository

  @Autowired
  private lateinit var accommodationStatusRepository: AccommodationStatusRepository

  @Autowired
  private lateinit var proposedAccommodationRepository: ProposedAccommodationRepository

  private val cprAddressId = UUID.randomUUID()
  private lateinit var crn: String
  private lateinit var prisonNumber: String

  private lateinit var caseEntity: CaseEntity

  @BeforeEach
  fun setup() {
    databaseUtils.truncate(DatabaseUtils.SasTables.PROPOSED_ACCOMMODATION)
    crn = UUID.randomUUID().toString()
    prisonNumber = "PR1"
    caseEntity = caseRepository.save(
      buildCaseEntity {
        withCrn(crn)
        withPrisonNumber(prisonNumber)
      },
    )
    createTestDataSetupUserAndDeliusUser()
    HmppsAuthStubs.stubGrantToken()
  }

  @Nested
  inner class AccommodationsSummary {

    val currentAddress = buildCanonicalAddress(
      cprAddressId = UUID.randomUUID(),
      typeVerified = true,
      noFixedAbode = false,
      postcode = "SW1A 1AA",
      thoroughfareName = "Some Street",
      postTown = "London",
      startDate = LocalDate.of(2026, 1, 11),
      endDate = null,
      status = CanonicalAddressStatus(
        code = AddressStatusCode.M.name,
        description = AddressStatusCode.M.description,
      ),
      usages = listOf(
        CanonicalAddressUsage(
          usageCode = CanonicalAddressUsageCode(
            code = AddressUsageCode.A07B.name,
            description = AddressUsageCode.A07B.description,
          ),
          isActive = true,
        ),
      ),
    )

    fun nextAddress(accommodationType: AccommodationTypeEntity, noFixedAbode: Boolean = false) = buildCanonicalAddress(
      cprAddressId = UUID.randomUUID(),
      noFixedAbode = noFixedAbode,
      startDate = LocalDate.of(2025, 10, 17),
      status = CanonicalAddressStatus(
        code = AddressStatusCode.PR.name,
        description = AddressStatusCode.PR.description,
      ),
      usages = listOf(
        CanonicalAddressUsage(
          usageCode = CanonicalAddressUsageCode(
            code = accommodationType.code,
            description = accommodationType.name,
          ),
          isActive = true,
        ),
      ),
    )

    @Test
    fun `should return NO_FIXED_ABODE caseAccommodationStatus`() {
      val corePersonRecord = buildCorePersonRecord(addresses = emptyList())

      CorePersonRecordStubs.getCorePersonRecordOKResponse(crn, corePersonRecord)
      webTestClient.get().uri("/cases/{crn}/accommodations/summary", crn)
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody<String>()
        .value {
          assertThatJson(it!!).matchesExpectedJson(EXPECTED_NO_FIXED_ABODE_RESPONSE)
        }
    }

    @Test
    fun `should return RISK_OF_NO_FIXED_ABODE caseAccommodationStatus`() {
      val accommodationType = accommodationTypeRepository.findAllByIsHomelessIsTrueAndActiveIsTrue().first()
      val currentAddress = currentAddress.copy(endDate = "2026-01-12")
      val nextAddress = nextAddress(accommodationType, noFixedAbode = true)

      val corePersonRecord = buildCorePersonRecord(
        addresses = listOf(currentAddress, nextAddress),
      )
      CorePersonRecordStubs.getCorePersonRecordOKResponse(crn, corePersonRecord)
      webTestClient.get().uri("/cases/{crn}/accommodations/summary", crn)
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody<String>()
        .value {
          assertThatJson(it!!).matchesExpectedJson(expectedRiskOfNoFixedAbodeResponse(crn))
        }
    }

    @Test
    fun `should return SETTLED caseAccommodationStatus`() {
      val accommodationType =
        accommodationTypeRepository.findAllBySettledTypeAndActiveIsTrue(AccommodationSettledType.SETTLED).first()
      val nextAddress = nextAddress(accommodationType)
      val corePersonRecord = buildCorePersonRecord(
        identifiers = buildIdentifiers(crns = listOf(crn)),
        addresses = listOf(nextAddress, currentAddress),
      )
      CorePersonRecordStubs.getCorePersonRecordOKResponse(crn = crn, response = corePersonRecord)

      webTestClient.get().uri("/cases/{crn}/accommodations/summary", crn)
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody<String>()
        .value {
          assertThatJson(it!!).matchesExpectedJson(
            expectedAccommodationStatusResponse(
              crn,
              settledType = CaseAccommodationStatus.SETTLED,
              currentCode = currentAddress.usages.first().usageCode.code!!,
              currentDescription = currentAddress.usages.first().usageCode.description!!,
              nextCode = accommodationType.code,
              nextDescription = accommodationType.name,
              caseAccommodationStatusDate = "\"2026-01-11\"",
            ),
          )
        }
    }

    @Test
    fun `should return TRANSIENT caseAccommodationStatus`() {
      val accommodationType =
        accommodationTypeRepository.findAllBySettledTypeAndActiveIsTrue(AccommodationSettledType.TRANSIENT).first()
      val nextAddress = nextAddress(accommodationType)
      val currentAddress = currentAddress.copy(
        usages = listOf(
          CanonicalAddressUsage(
            usageCode = CanonicalAddressUsageCode(
              code = accommodationType.code,
              description = accommodationType.name,
            ),
            isActive = true,
          ),
        ),
      )
      val corePersonRecord = buildCorePersonRecord(
        identifiers = buildIdentifiers(crns = listOf(crn)),
        addresses = listOf(nextAddress, currentAddress),
      )
      CorePersonRecordStubs.getCorePersonRecordOKResponse(crn = crn, response = corePersonRecord)

      webTestClient.get().uri("/cases/{crn}/accommodations/summary", crn)
        .withDeliusUserJwt()
        .exchangeSuccessfully()
        .expectBody<String>()
        .value {
          assertThatJson(it!!).matchesExpectedJson(
            expectedAccommodationStatusResponse(
              crn,
              settledType = CaseAccommodationStatus.TRANSIENT,
              currentCode = accommodationType.code,
              currentDescription = accommodationType.name,
              nextCode = accommodationType.code,
              nextDescription = accommodationType.name,
              caseAccommodationStatusDate = "\"2026-01-11\"",
            ),
          )
        }
    }
  }

  @Test
  @Suppress("LongMethod")
  fun `should get current accommodation for crn`() {
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "W5 2AB",
          thoroughfareName = "Another Street",
          postTown = "London",
          startDate = LocalDate.of(2025, 10, 17),
          endDate = LocalDate.of(2026, 1, 10),
          status = CanonicalAddressStatus(
            code = AddressStatusCode.P.name,
            description = AddressStatusCode.P.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07A.name,
                description = AddressUsageCode.A07A.description,
              ),
              isActive = true,
            ),
          ),
        ),
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          typeVerified = true,
          noFixedAbode = false,
          postcode = "SW1A 1AA",
          thoroughfareName = "Some Street",
          postTown = "London",
          startDate = LocalDate.of(2026, 1, 11),
          endDate = null,
          status = CanonicalAddressStatus(
            code = AddressStatusCode.M.name,
            description = AddressStatusCode.M.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07B.name,
                description = AddressUsageCode.A07B.description,
              ),
              isActive = true,
            ),
          ),
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(
      crn = crn,
      response = corePersonRecord,
    )
    ApprovedPremisesStubs.getCas1ResidenceNoContentResponse(
      crn = crn,
    )
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(
      crn = crn,
    )
    webTestClient.get().uri("/cases/{crn}/accommodations/current", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody(String::class.java)
      .value {
        assertThatJson(it!!).matchesExpectedJson(expectedGetCurrentAccommodationResponse(crn))
      }
  }

  @Test
  @Suppress("LongMethod")
  fun `should get current accommodation for crn when it is a prison`() {
    val cas1CurrentPremises = buildCas1PlacementV2()
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "W5 2AB",
          thoroughfareName = "Another Street",
          postTown = "London",
          startDate = LocalDate.of(2025, 10, 17),
          endDate = LocalDate.of(2026, 1, 10),
          status = CanonicalAddressStatus(
            code = AddressStatusCode.P.name,
            description = AddressStatusCode.P.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07A.name,
                description = AddressUsageCode.A07A.description,
              ),
              isActive = true,
            ),
          ),
        ),
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "SW1A 1AA",
          thoroughfareName = "Some Street",
          postTown = "London",
          startDate = LocalDate.of(2026, 1, 11),
          endDate = null,
          status = CanonicalAddressStatus(
            code = AddressStatusCode.M.name,
            description = AddressStatusCode.M.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07B.name,
                description = AddressUsageCode.A07B.description,
              ),
              isActive = true,
            ),
          ),
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(
      crn = crn,
      response = corePersonRecord,
    )
    ApprovedPremisesStubs.getCas1ResidenceOKResponse(crn, cas1CurrentPremises)
    PrisonerSearchStubs.getPrisonerOKResponse(
      prisonNumber = prisonNumber,
      response = buildPrisoner(
        prisonNumber = prisonNumber,
        prisonId = "WWI",
        prisonName = "Wandsworth",
        inOutStatus = InOutStatus.IN,
        releaseDate = LocalDate.of(2025, 10, 17),
      ),
    )
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(
      crn = crn,
    )
    webTestClient.get().uri("/cases/{crn}/accommodations/current", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody<String>()
      .value {
        assertThatJson(it!!).matchesExpectedJson(expectedGetCurrentAccommodationPrisonResponse(crn))
      }
  }

  @Test
  @Suppress("LongMethod")
  fun `should get current accommodation for crn when it is a cas1 current premises`() {
    val postcode = "SW1A 1AA"
    val cas1CurrentPremises = buildCas1PlacementV2(
      canonicalArrivalDate = LocalDate.of(2026, 1, 11),
      canonicalDepartureDate = LocalDate.of(2026, 5, 11),
      premises = buildCas1ExternalPremisesV2Dto(
        postcode = postcode,
      ),
    )
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "W5 2AB",
          thoroughfareName = "Another Street",
          postTown = "London",
          startDate = LocalDate.of(2025, 10, 17),
          endDate = LocalDate.of(2026, 1, 10),
          status = CanonicalAddressStatus(
            code = AddressStatusCode.P.name,
            description = AddressStatusCode.P.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07A.name,
                description = AddressUsageCode.A07A.description,
              ),
              isActive = true,
            ),
          ),
        ),
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = postcode,
          thoroughfareName = "Some Street",
          postTown = "London",
          startDate = LocalDate.of(2026, 1, 11),
          endDate = null,
          status = CanonicalAddressStatus(
            code = AddressStatusCode.M.name,
            description = AddressStatusCode.M.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A02.name,
                description = AddressUsageCode.A02.description,
              ),
              isActive = true,
            ),
          ),
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(
      crn = crn,
      response = corePersonRecord,
    )
    ApprovedPremisesStubs.getCas1ResidenceOKResponse(crn, cas1CurrentPremises)
    PrisonerSearchStubs.getPrisonerOKResponse(
      prisonNumber = prisonNumber,
      response = buildPrisoner(
        prisonNumber = prisonNumber,
        prisonId = "WWI",
        prisonName = "Wandsworth",
        inOutStatus = InOutStatus.OUT,
        releaseDate = LocalDate.of(2025, 10, 17),
      ),
    )
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(
      crn = crn,
    )
    webTestClient.get().uri("/cases/{crn}/accommodations/current", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody(String::class.java)
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetCurrentAccommodationCas1CurrentPremisesResponse(
            crn = crn,
            startDate = cas1CurrentPremises.canonicalArrivalDate.toString(),
            endDate = cas1CurrentPremises.canonicalDepartureDate.toString(),
          ),
        )
      }
  }

  @Test
  @Suppress("LongMethod")
  fun `should get current accommodation for crn when it is a cas3 current premises`() {
    val postcode1 = "SW1A 1AA"
    val postcode2 = "Sw1A1AA    "

    val cas3CurrentPremises = buildCas3PremisesSummary(postcode = postcode2)
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "W5 2AB",
          thoroughfareName = "Another Street",
          postTown = "London",
          startDate = LocalDate.of(2025, 10, 17),
          endDate = LocalDate.of(2026, 1, 10),
          status = CanonicalAddressStatus(
            code = AddressStatusCode.P.name,
            description = AddressStatusCode.P.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07A.name,
                description = AddressUsageCode.A07A.description,
              ),
              isActive = true,
            ),
          ),
        ),
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = postcode1,
          thoroughfareName = "Some Street",
          postTown = "London",
          startDate = LocalDate.of(2026, 1, 11),
          endDate = null,
          status = CanonicalAddressStatus(
            code = AddressStatusCode.M.name,
            description = AddressStatusCode.M.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A17.name,
                description = AddressUsageCode.A17.description,
              ),
              isActive = true,
            ),
          ),
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(
      crn = crn,
      response = corePersonRecord,
    )
    ApprovedPremisesStubs.getCas3CurrentPremisesOKResponse(crn, cas3CurrentPremises)
    PrisonerSearchStubs.getPrisonerOKResponse(
      prisonNumber = prisonNumber,
      response = buildPrisoner(
        prisonNumber = prisonNumber,
        prisonId = "WWI",
        prisonName = "Wandsworth",
        inOutStatus = InOutStatus.OUT,
        releaseDate = LocalDate.of(2025, 10, 17),
      ),
    )
    ApprovedPremisesStubs.getCas1ResidenceNoContentResponse(
      crn = crn,
    )
    webTestClient.get().uri("/cases/{crn}/accommodations/current", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody(String::class.java)
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetCurrentAccommodationCas3CurrentPremisesResponse(
            crn = crn,
            startDate = cas3CurrentPremises.startDate.toString(),
            endDate = cas3CurrentPremises.endDate.toString(),
          ),
        )
      }
  }

  @Test
  fun `get current accommodation should return no success when CPR Addresses call returns server error`() {
    val getPersonRecordUrl = CorePersonRecordStubs.getCorePersonRecordServerErrorResponse(crn)
    val getCas1CurrentPremisesUrl = ApprovedPremisesStubs.getCas1ResidenceServerErrorResponse(crn)
    val getCas3CurrentPremisesUrl = ApprovedPremisesStubs.getCas3CurrentPremisesServerErrorResponse(crn)
    val getPrisonerUrl = PrisonerSearchStubs.getPrisonerServerErrorResponse(prisonNumber)

    webTestClient.get().uri("/cases/{crn}/accommodations/current", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody<String>()
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetCurrentAccommodationWithAllUpstreamFailureResponse(
            getPersonRecordUrl,
            getCas1CurrentPremisesUrl,
            getCas3CurrentPremisesUrl,
            getPrisonerUrl,
          ),
        )
      }
  }

  @Test
  fun `should get accommodation by id with ROLE_SINGLE_ACCOMMODATION_SERVICE__CORE_PERSON_RECORD role`() {
    val startDate = LocalDate.now().minusMonths(5)
    val endDate = LocalDate.now().minusMonths(1)
    val entity = createAndSaveProposedAccommodation(startDate, endDate)

    webTestClient.get().uri("/accommodations/{id}", entity.id)
      .withClientCredentialsJwt(
        roles = listOf("ROLE_SINGLE_ACCOMMODATION_SERVICE__CORE_PERSON_RECORD"),
      )
      .exchangeSuccessfully()
      .expectBody(String::class.java)
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetAccommodationByIdResponse(
            crn = crn,
            cprAddressId = cprAddressId,
            startDate = startDate.toString(),
            endDate = endDate.toString(),
          ),
        )
      }
  }

  @Test
  @Suppress("MaxLineLength")
  fun `should return 404 when accommodation not found with ROLE_SINGLE_ACCOMMODATION_SERVICE__CORE_PERSON_RECORD role`() {
    val nonExistentId = UUID.randomUUID()

    webTestClient.get().uri("/accommodations/{id}", nonExistentId)
      .withDeliusUserJwt(roles = listOf("ROLE_SINGLE_ACCOMMODATION_SERVICE__CORE_PERSON_RECORD"))
      .exchange()
      .expectStatus().isNotFound
  }

  @Test
  fun `should return 403 when get accommodation by id with Delius JWT`() {
    webTestClient.get().uri("/accommodations/{id}", UUID.randomUUID())
      .withDeliusUserJwt()
      .exchange()
      .expectStatus().isForbidden
  }

  private fun createAndSaveProposedAccommodation(
    startDate: LocalDate? = null,
    endDate: LocalDate? = null,
    proposedAccommodationId: UUID = UUID.randomUUID(),
  ): ProposedAccommodationEntity {
    val accommodationTypeEntity = accommodationTypeRepository.findByCodeAndActiveIsTrue("A07B")
    val accommodationStatusEntity = accommodationStatusRepository.findByCodeAndActiveIsTrue("PR")
    val entity = buildProposedAccommodationEntity(
      id = proposedAccommodationId,
      caseId = caseEntity.id,
      cprAddressId = cprAddressId,
      typeVerified = true,
      noFixedAbode = false,
      verificationStatus = VerificationStatus.PASSED,
      nextAccommodationStatus = NextAccommodationStatus.YES,
      accommodationTypeEntity = accommodationTypeEntity!!,
      accommodationStatusEntity = accommodationStatusEntity,
      startDate = startDate,
      endDate = endDate,
      subBuildingName = "test sub building name",
      buildingName = "test building name",
      buildingNumber = "4",
      thoroughfareName = "test thoroughfare",
      dependentLocality = "test dependent locality",
      postTown = "test post town",
      county = "test county",
      postcode = "test postcode",
      uprn = "test uprn",
    )
    return proposedAccommodationRepository.save(entity)
  }

  @Test
  @Suppress("LongMethod")
  fun `should get the earliest next accommodation even when a newer application has a later placement`() {
    val nextAddress = buildCanonicalAddress(
      cprAddressId = UUID.randomUUID(),
      noFixedAbode = false,
      postcode = "W5 2AB",
      thoroughfareName = "Another Street",
      postTown = "London",
      startDate = LocalDate.of(2025, 10, 17),
      endDate = LocalDate.of(2026, 1, 10),
      status = CanonicalAddressStatus(
        code = AddressStatusCode.PR.name,
        description = AddressStatusCode.PR.description,
      ),
      usages = listOf(
        CanonicalAddressUsage(
          usageCode = CanonicalAddressUsageCode(
            code = AddressUsageCode.A07A.name,
            description = AddressUsageCode.A07A.description,
          ),
          isActive = true,
        ),
      ),
    )
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        nextAddress,
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "SW1A 1AA",
          thoroughfareName = "Some Street",
          postTown = "London",
          startDate = LocalDate.of(2026, 1, 11),
          endDate = null,
          status = CanonicalAddressStatus(
            code = AddressStatusCode.M.name,
            description = AddressStatusCode.M.description,
          ),
          usages = listOf(
            CanonicalAddressUsage(
              usageCode = CanonicalAddressUsageCode(
                code = AddressUsageCode.A07B.name,
                description = AddressUsageCode.A07B.description,
              ),
              isActive = true,
            ),
          ),
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(
      crn = crn,
      response = corePersonRecord,
    )
    val cas1Placement = buildCas1PlacementV2(
      status = Cas1PlacementStatus.UPCOMING,
      canonicalArrivalDate = LocalDate.of(2026, 1, 11),
      canonicalDepartureDate = LocalDate.of(2026, 1, 12),
      premises = buildCas1ExternalPremisesV2Dto(
        postcode = "SW1A 1AB",
        addressLine1 = "100 Some Street",
        addressLine2 = "Some Place",
        town = "London",
      ),
    )
    val cas1Application = buildCas1ApplicationV2(
      createdAt = OffsetDateTime.parse("2026-01-01T00:00:00Z"),
      submittedApplication = buildCas1SubmittedApplication(),
    )
    val newerApplication = buildCas1ApplicationV2(
      createdAt = OffsetDateTime.parse("2026-01-05T00:00:00Z"),
    )
    val cas1UpcomingRequestForPlacement = buildCas1ExternalRequestForPlacementOutcomeDto(
      applicationId = cas1Application.id,
      placement = cas1Placement,
    )
    val laterPlacement = buildCas1ExternalRequestForPlacementOutcomeDto(
      applicationId = newerApplication.id,
      placement = cas1Placement.copy(
        expectedArrivalDate = cas1Placement.expectedArrivalDate.plusDays(10),
        canonicalArrivalDate = cas1Placement.canonicalArrivalDate.plusDays(10),
        canonicalDepartureDate = cas1Placement.canonicalDepartureDate.plusDays(10),
      ),
    )
    ApprovedPremisesStubs.getCas1CaseSummaryOKResponse(
      crn = crn,
      response = buildCas1CaseSummary(
        applications = listOf(newerApplication, cas1Application),
        requestForPlacements = listOf(laterPlacement, cas1UpcomingRequestForPlacement),
      ),
    )
    val cas3Application = buildCas3Application(
      applicationStatus = Cas3ApplicationStatus.SUBMITTED,
      submittedApplication = buildCas3SubmittedApplication(
        latestBooking = buildCas3LatestBooking(
          status = Cas3BookingStatus.CONFIRMED,
          premises = buildCas3PremisesSummary(
            postcode = "SW1A 1A4",
          ),
        ),
      ),
    )
    ApprovedPremisesStubs.getCas3CurrentApplicationOKResponse(
      crn = crn,
      response = cas3Application,
    )
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(
      crn = crn,
    )
    webTestClient.get().uri("/cases/{crn}/accommodations/next", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody<String>()
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetNextAccommodationsResponse(
            crn = crn,
            prStartDate = cas1Placement.canonicalArrivalDate.toString(),
            prEndDate = cas1Placement.canonicalDepartureDate.toString(),
          ),
        )
      }
  }

  @Test
  fun `should get next accommodation for crn when it is a CPR address and proposed accommodation`() {
    val proposedAccommodationId = UUID.randomUUID()
    val nextAddress = buildCanonicalAddress(
      cprAddressId = cprAddressId,
      postcode = "W5 2AB",
      thoroughfareName = "Another Street",
      postTown = "London",
      status = CanonicalAddressStatus(
        code = AddressStatusCode.PR.name,
        description = AddressStatusCode.PR.description,
      ),
      usages = listOf(
        CanonicalAddressUsage(
          usageCode = CanonicalAddressUsageCode(
            code = AddressUsageCode.A07A.name,
            description = AddressUsageCode.A07A.description,
          ),
          isActive = true,
        ),
      ),
    )
    val corePersonRecord = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn)),
      addresses = listOf(
        nextAddress,
        buildCanonicalAddress(),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(crn = crn, response = corePersonRecord)
    ApprovedPremisesStubs.getCas1ResidenceNoContentResponse(crn = crn)
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(crn = crn)
    ApprovedPremisesStubs.getCas1CurrentApplicationOKResponse(crn = crn, response = buildCas1ApplicationV2())
    ApprovedPremisesStubs.getCas3CurrentApplicationOKResponse(crn = crn, response = buildCas3Application())
    createAndSaveProposedAccommodation(proposedAccommodationId = proposedAccommodationId)

    webTestClient.get().uri("/cases/{crn}/accommodations/next", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody<String>()
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetNextAccommodationProposedAccommodationResponse(
            crn = crn,
            proposedAccommodationId = proposedAccommodationId.toString(),
          ),
        )
      }
  }

  @Test
  fun `get next accommodations should return partial success when CPR Addresses call returns server error`() {
    val getPersonUpstreamUrl = CorePersonRecordStubs.getCorePersonRecordServerErrorResponse(crn)

    ApprovedPremisesStubs.getCas1ResidenceNoContentResponse(crn = crn)
    ApprovedPremisesStubs.getCas3CurrentPremisesNoContentResponse(crn = crn)
    ApprovedPremisesStubs.getCas1CurrentApplicationNoContentResponse(crn = crn)
    ApprovedPremisesStubs.getCas3CurrentApplicationNoContentResponse(crn = crn)

    webTestClient.get().uri("/cases/{crn}/accommodations/next", crn)
      .withDeliusUserJwt()
      .exchangeSuccessfully()
      .expectBody<String>()
      .value {
        assertThatJson(it!!).matchesExpectedJson(
          expectedGetNextAccommodationWithUpstreamFailureResponse(
            upstreamUrl = getPersonUpstreamUrl,
          ),
        )
      }
  }
}
