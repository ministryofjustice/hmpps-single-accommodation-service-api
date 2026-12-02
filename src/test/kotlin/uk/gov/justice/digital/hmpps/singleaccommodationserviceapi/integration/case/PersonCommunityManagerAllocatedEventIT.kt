package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.case

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.interceptor.SimpleKey
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.DomainEventIntegrationTestBase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.CaseAccommodationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.FULL_CASE_LIST
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremisesanddelius.CaseSummaries
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.CorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressUsage
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.canonical.CanonicalAddressUsageCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressStatusCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.probation.AddressUsageCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.Officer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCanonicalAddress
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalPremisesV2Dto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCase
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCorePersonRecord
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildIdentifiers
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildManager
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildTeam
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.messaging.event.IncomingHmppsDomainEventType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshFailureCategory
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.CaseRefreshPriority
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.IdentifierType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.OnboardedTeamEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.ProcessedStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.OnboardedTeamRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.USERNAME_OF_LOGGED_IN_DELIUS_USER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.ApprovedPremisesStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.CorePersonRecordStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.HmppsAuthStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.ProbationIntegrationDeliusStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.TierStubs
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.wiremock.WiremockStubber
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.DUTY_TO_REFER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.INBOX_EVENT
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.ONBOARDED_TEAM
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.OUTBOX_EVENT
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.DatabaseUtils.SasTables.SAS_CASE
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.utils.messaging.EnableMessageProcessing
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

@EnableMessageProcessing
class PersonCommunityManagerAllocatedEventIT : DomainEventIntegrationTestBase() {
  @Autowired
  lateinit var onboardedTeamRepository: OnboardedTeamRepository

  private val externalId: UUID = UUID.fromString("0418d8b8-3599-4224-9a69-49af02f806c5")
  private val crn = UUID.randomUUID().toString()
  private val prisonNumber = "P${UUID.randomUUID()}"

  private val eventType = IncomingHmppsDomainEventType.PERSON_COMMUNITY_MANAGER_ALLOCATED.typeName
  private val eventDescription = "test event"
  private val caseListCacheKey = SimpleKey(USERNAME_OF_LOGGED_IN_DELIUS_USER, USERNAME_OF_LOGGED_IN_DELIUS_USER, null)
  private fun eventDetailUrl() = "${applicationContext.environment.getProperty("service.tier.base-url")}" +
    "/v2/crn/$crn/tier"

  @BeforeEach
  fun setup() {
    HmppsAuthStubs.stubGrantToken()
    databaseUtils.truncate(SAS_CASE, DUTY_TO_REFER, INBOX_EVENT, OUTBOX_EVENT, ONBOARDED_TEAM)
    onboardedTeamRepository.save(OnboardedTeamEntity(teamCode = buildTeam().code))
    createSasSystemUser()
    cacheManager.setCacheNames(listOf(FULL_CASE_LIST))
    cacheManager.getCache(FULL_CASE_LIST)!!.put(caseListCacheKey, listOf(buildCase(crn = crn)))
  }

  @AfterEach
  fun tearDown() {
    cacheManager.setCacheNames(null)
  }

  @Test
  fun `should process incoming CASE_ALLOCATED domain event as PROCESSED when new case`() {
    shouldProcessCaseAllocationEventSuccessfully()
  }

  @Test
  @Suppress("MaxLineLength")
  fun `should process incoming CASE_ALLOCATED domain event as PROCESSED when case already exists - this is duplicate event scenario to prove idempotency`() {
    val existing = caseRepository.save(buildCaseEntity(tierScore = "A3") { withCrn(crn) })
    val responses = WiremockStubber().setupCaseOrchestrationStubs(crn, prisonNumber)
    val (cpr, cas1CurrentPlacement) = stubCurrentAndNextAddresses()

    // when
    publishCaseAllocatedEvent()

    // then
    assertPublishedSNSEvent(detailUrl = eventDetailUrl())
    assertSuccessful(
      expectedCas1CurrentPlacement = cas1CurrentPlacement,
      expectedTier = responses.tier!!.tierScore,
      expectedCpr = cpr,
      expectedRoshLevelCode = responses.case!!.roshLevel!!.code,
      expectedAssignedTo = responses.case!!.staff,
      expectedCaseId = existing.id,
    )
    assertCaseListCacheCleared()
    assertThat(testSentryService.exceptions).isEmpty()
  }

  @Test
  @Suppress("MaxLineLength")
  fun `should process incoming CASE_ALLOCATED domain event as NOT_PROCESSED when case is NOT allocated to a SAS onboarded team`() {
    ProbationIntegrationDeliusStubs.postCaseSummariesOKResponse(
      response = CaseSummaries(
        listOf(
          buildCaseSummary(
            crn = crn,
            manager = buildManager(team = buildTeam(code = "NOT_ONBOARDED")),
          ),
        ),
      ),
    )

    // when
    publishCaseAllocatedEvent()

    // then
    assertPublishedSNSEvent(detailUrl = eventDetailUrl())
    testInboxEventHelper.assertExpectedInboxEvents(ProcessedStatus.IGNORED, 1)
    assertThat(caseRepository.findByIdentifier(crn, IdentifierType.CRN)).isNull()
    assertThat(cacheManager.getCache(FULL_CASE_LIST)!!.get(caseListCacheKey)).isNotNull
    assertThat(testSentryService.exceptions).isEmpty()
  }

  @Test
  fun `should leave a new case blank when the tier API call fails during the refresh`() {
    stubCaseSummary()
    WiremockStubber().setupCaseOrchestrationStubs(crn, prisonNumber)
    TierStubs.getTierServerErrorResponse(crn)

    // when
    publishCaseAllocatedEvent()

    // then
    assertPublishedSNSEvent(detailUrl = eventDetailUrl())
    testInboxEventHelper.assertMessageProcessed()

    val caseId = waitForEntity { caseRepository.findByIdentifier(crn, IdentifierType.CRN) }.id
    waitForFailedRefreshAttempt(caseId)
    val case = caseRepository.findById(caseId).get()
    assertThat(case.tierScore).isNull()
    assertThat(case.firstName).isNull()
    assertThat(case.lastName).isNull()
    assertThat(testSentryService.exceptions).isEmpty()
  }

  @Test
  fun `should not overwrite an existing case with a failed refresh when the tier API call fails`() {
    val existing =
      caseRepository.save(
        buildCaseEntity(tierScore = "A3", firstName = "Existing", lastName = "Case") { withCrn(crn) },
      )
    stubCaseSummary()
    WiremockStubber().setupCaseOrchestrationStubs(crn, prisonNumber)
    TierStubs.getTierServerErrorResponse(crn)

    // when
    publishCaseAllocatedEvent()

    // then
    testInboxEventHelper.assertMessageProcessed()
    waitForFailedRefreshAttempt(existing.id)
    val case = caseRepository.findById(existing.id).get()
    assertThat(case.tierScore).isEqualTo("A3")
    assertThat(case.firstName).isEqualTo("Existing")
    assertThat(testSentryService.exceptions).isEmpty()
  }

  private fun waitForFailedRefreshAttempt(caseId: UUID) = waitFor {
    val request = caseRefreshRequestRepository.findAll().single { it.caseId == caseId }
    assertThat(request.priority).isEqualTo(CaseRefreshPriority.LIVE)
    assertThat(request.attemptCount).isGreaterThanOrEqualTo(1)
    assertThat(request.lastFailureCategory).isEqualTo(CaseRefreshFailureCategory.UPSTREAM_SERVER_ERROR)
  }

  private fun shouldProcessCaseAllocationEventSuccessfully() {
    stubCaseSummary()
    val responses = WiremockStubber().setupCaseOrchestrationStubs(crn, prisonNumber)
    val (cpr, cas1CurrentPremises) = stubCurrentAndNextAddresses()

    // when
    publishCaseAllocatedEvent()

    // then
    assertPublishedSNSEvent(detailUrl = eventDetailUrl())
    assertSuccessful(
      expectedCas1CurrentPlacement = cas1CurrentPremises,
      expectedTier = responses.tier!!.tierScore,
      expectedCpr = cpr,
      expectedRoshLevelCode = responses.case!!.roshLevel!!.code,
      expectedAssignedTo = responses.case!!.staff,
    )
    assertCaseListCacheCleared()
    assertThat(testSentryService.exceptions).isEmpty()
  }

  private fun assertCaseListCacheCleared() {
    assertThat(cacheManager.getCache(FULL_CASE_LIST)!!.get(caseListCacheKey)).isNull()
  }

  private fun stubCaseSummary() = ProbationIntegrationDeliusStubs.postCaseSummariesOKResponse(
    response = CaseSummaries(listOf(buildCaseSummary(crn = crn, nomsId = prisonNumber))),
  )

  private fun stubCurrentAndNextAddresses(): Pair<CorePersonRecord, Cas1PlacementV2> {
    val cas1CurrentPremises = buildCas1PlacementV2(
      premises = buildCas1ExternalPremisesV2Dto(
        postcode = "SW1A 1AA",
      ),
    )
    val cpr = buildCorePersonRecord(
      identifiers = buildIdentifiers(crns = listOf(crn), prisonNumbers = listOf(prisonNumber)),
      addresses = listOf(
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = cas1CurrentPremises.premises.postcode,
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
        buildCanonicalAddress(
          cprAddressId = UUID.randomUUID(),
          noFixedAbode = false,
          postcode = "SW1A 1AD",
          endDate = null,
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
        ),
      ),
    )
    CorePersonRecordStubs.getCorePersonRecordOKResponse(crn, cpr)
    CorePersonRecordStubs.getCorePersonRecordByPrisonNumberOKResponse(prisonNumber, cpr)
    ApprovedPremisesStubs.getCas1ResidenceOKResponse(crn, cas1CurrentPremises)
    return cpr to cas1CurrentPremises
  }

  private fun assertSuccessful(
    expectedCas1CurrentPlacement: Cas1PlacementV2,
    expectedTier: String,
    expectedCpr: CorePersonRecord,
    expectedRoshLevelCode: String,
    expectedAssignedTo: Officer,
    expectedCaseId: UUID? = null,
  ) {
    testInboxEventHelper.assertMessageProcessed()

    // the case is created blank and populated asynchronously by the case refresh worker
    waitFor {
      val case = caseRepository.findByIdentifier(crn, IdentifierType.CRN)!!
      assertThat(case.id).isEqualTo(expectedCaseId ?: case.id)
      assertThat(case.tierScore).isEqualTo(expectedTier)
      assertThat(case.firstName).isEqualTo(expectedCpr.firstName)
      assertThat(case.lastName).isEqualTo(expectedCpr.lastName)
      assertThat(case.dateOfBirth).isEqualTo(expectedCpr.dateOfBirth)
      assertThat(case.accommodationStatus).isEqualTo(CaseAccommodationStatus.TRANSIENT)
      assertThat(case.roshLevelCode).isEqualTo(expectedRoshLevelCode)
      assertThat(case.assignedToForename).isEqualTo(expectedAssignedTo.name.forename)
      assertThat(case.assignedToSurname).isEqualTo(expectedAssignedTo.name.surname)
      assertThat(case.assignedToUsername).isEqualTo(expectedAssignedTo.username)

      val currentAccommodation = case.currentAccommodation!!
      assertThat(currentAccommodation.address.postcode).isEqualTo("SW1A 1AA")
      assertThat(currentAccommodation.type?.code).isEqualTo(AddressUsageCode.A02.name)
      assertThat(currentAccommodation.startDate).isEqualTo(expectedCas1CurrentPlacement.canonicalArrivalDate)
      assertThat(currentAccommodation.endDate).isEqualTo(expectedCas1CurrentPlacement.canonicalDepartureDate)

      val nextAccommodation = case.nextAccommodation!!
      assertThat(nextAccommodation.address.postcode).isEqualTo("SW1A 1AD")
      assertThat(nextAccommodation.startDate).isNull()
      assertThat(nextAccommodation.endDate).isNull()
    }
  }

  private fun assertPublishedSNSEvent(
    detailUrl: String,
  ) {
    testSqsDomainEventListener.assertMessageReceived(
      typeName = IncomingHmppsDomainEventType.PERSON_COMMUNITY_MANAGER_ALLOCATED.typeName,
      eventDescription = eventDescription,
      detailUrl = detailUrl,
    )
  }

  private fun publishCaseAllocatedEvent() {
    val snsEvent = """ 
      {
        "eventType": "$eventType",
        "externalId": "$externalId",
        "version": 1,
        "description": "$eventDescription",
        "detailUrl": "${eventDetailUrl()}", 
        "personReference": {
           "identifiers": [
              {
                "type": "CRN", 
                "value": "$crn"
               }
            ]
        },
        "occurredAt": "${Instant.now().atOffset(ZoneOffset.UTC)}"
      }
    """.trimIndent()

    testInboxEventHelper.publish(snsEvent, eventType)
  }
}
