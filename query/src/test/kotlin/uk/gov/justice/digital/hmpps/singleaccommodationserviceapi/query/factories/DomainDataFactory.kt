package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.AccommodationSummaryDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.DutyToReferDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ExternalRequestForPlacementOutcome
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.commissionedrehabilitativeservices.CommissionedRehabilitativeServices
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.corepersonrecord.SexCode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.RoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.SexualOffenceRegistrations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.entity.AccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.Cas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import java.time.LocalDate

fun buildDomainData(
  crn: String = "CR12345N",
  tierScore: String? = null,
  sex: SexCode? = null,
  dob: LocalDate? = null,
  roshLevel: RoshLevel? = null,
  currentAccommodation: AccommodationSummaryDto? = null,
  currentAccommodationTypeEntity: AccommodationTypeEntity? = null,
  nextAccommodations: List<AccommodationSummaryDto> = emptyList(),
  cas1Application: Cas1ApplicationDomainData = buildCas1ApplicationDomainData(),
  cas2Application: Cas2ApplicationDomainData? = null,
  cas3Application: Cas3Application? = null,
  dutyToRefer: DutyToReferDto? = null,
  commissionedRehabilitativeServices: CommissionedRehabilitativeServices? = null,
  sexualOffenceRegistrations: SexualOffenceRegistrations? = null,
  publicProtectionChecker: PublicProtectionCheckerAnswersDto? = null,
) = DomainData(
  crn = crn,
  tierScore = tierScore,
  sex = sex,
  dob = dob,
  roshLevel = roshLevel,
  currentAccommodation = currentAccommodation,
  currentAccommodationTypeEntity = currentAccommodationTypeEntity,
  nextAccommodations = nextAccommodations,
  cas1Application = cas1Application,
  cas2Application = cas2Application,
  cas3Application = cas3Application,
  dutyToRefer = dutyToRefer,
  commissionedRehabilitativeServices = commissionedRehabilitativeServices,
  sexualOffenceRegistrations = sexualOffenceRegistrations,
  publicProtectionChecker = publicProtectionChecker,
)

fun buildCas1ApplicationDomainData(
  activeApplication: Cas1ApplicationV2? = buildCas1ApplicationV2(),
  currentOutcomeApplication: Cas1ApplicationV2? = buildCas1ApplicationV2(),
  currentOutcome: Cas1ExternalRequestForPlacementOutcome? = buildCas1ExternalRequestForPlacementOutcomeDto(),
  historyExcludingCurrentOutcome: List<Cas1ExternalRequestForPlacementOutcome> = emptyList(),
) = Cas1ApplicationDomainData(
  currentOutcome = currentOutcome,
  historyExcludingCurrentOutcome = historyExcludingCurrentOutcome,
  activeApplication = activeApplication,
  currentOutcomeApplication = currentOutcomeApplication,
)

fun buildCas2ApplicationDomainData(
  application: Cas2Application = buildCas2Application(),
  staffNameMarkedAsArrived: String? = null,
) = Cas2ApplicationDomainData(
  application = application,
  staffNameMarkedAsArrived = staffNameMarkedAsArrived,
)
