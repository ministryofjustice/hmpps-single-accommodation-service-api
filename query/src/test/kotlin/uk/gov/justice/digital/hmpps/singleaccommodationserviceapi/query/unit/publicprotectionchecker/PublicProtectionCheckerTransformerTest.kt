package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.publicprotectionchecker

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.PublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPublicProtectionCheckerEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.publicprotectionchecker.PublicProtectionCheckerTransformer

class PublicProtectionCheckerTransformerTest {
  private val transformer = PublicProtectionCheckerTransformer()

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
  fun `maps all public protection checker answers`(
    isImminentRisk: Boolean,
    otherMeasuresReduceRisk: Boolean?,
    enhancedSupervisionNeeded: Boolean?,
  ) {
    val entity = buildPublicProtectionCheckerEntity(
      isImminentRisk = isImminentRisk,
      otherMeasuresReduceRisk = otherMeasuresReduceRisk,
      enhancedSupervisionNeeded = enhancedSupervisionNeeded,
    )

    assertThat(transformer.toPublicProtectionCheckerAnswersDto(entity)).isEqualTo(
      PublicProtectionCheckerAnswersDto(
        isImminentRisk = isImminentRisk,
        otherMeasuresReduceRisk = otherMeasuresReduceRisk,
        enhancedSupervisionNeeded = enhancedSupervisionNeeded,
      ),
    )
  }
}
