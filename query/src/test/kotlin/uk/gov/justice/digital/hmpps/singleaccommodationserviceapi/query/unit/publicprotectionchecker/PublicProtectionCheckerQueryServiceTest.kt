package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.publicprotectionchecker

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPublicProtectionCheckerEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.PublicProtectionCheckerRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerQueryService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerTransformer

class PublicProtectionCheckerQueryServiceTest {
  private val repository = mockk<PublicProtectionCheckerRepository>()
  private val transformer = mockk<PublicProtectionCheckerTransformer>()
  private val service = PublicProtectionCheckerQueryService(repository, transformer)
  private val caseEntity = buildCaseEntity()

  @Test
  fun `returns null when the case has no answers`() {
    every { repository.findFirstBySasCaseIdOrderByCreatedAtDesc(caseEntity.id) } returns null

    assertThat(service.getAnswers(caseEntity)).isNull()
    verify(exactly = 1) { repository.findFirstBySasCaseIdOrderByCreatedAtDesc(caseEntity.id) }
  }

  @ParameterizedTest
  @CsvSource(
    "true, true, true",
    "true, true, false",
    "true, false, true",
    "true, false, false",
    "false, true, true",
    "false, true, false",
    "false, false, true",
    "false, false, false",
  )
  fun `returns the latest answers for the case`(
    supervisionRequired: Boolean,
    controlMeasureSuitable: Boolean,
    practicalSupportSufficient: Boolean,
  ) {
    val entity = buildPublicProtectionCheckerEntity(
      sasCaseId = caseEntity.id,
      supervisionRequired = supervisionRequired,
      controlMeasuresSuitable = controlMeasureSuitable,
      practicalSupportSufficient = practicalSupportSufficient,
    )
    every { repository.findFirstBySasCaseIdOrderByCreatedAtDesc(caseEntity.id) } returns entity
    every { transformer.toPublicProtectionCheckerAnswersDto(entity) } returns PublicProtectionCheckerAnswersDto(
      supervisionRequired,
      controlMeasureSuitable,
      practicalSupportSufficient,
    )

    assertThat(service.getAnswers(caseEntity)).isEqualTo(
      PublicProtectionCheckerAnswersDto(supervisionRequired, controlMeasureSuitable, practicalSupportSufficient),
    )
    verify(exactly = 1) { repository.findFirstBySasCaseIdOrderByCreatedAtDesc(caseEntity.id) }
  }
}
