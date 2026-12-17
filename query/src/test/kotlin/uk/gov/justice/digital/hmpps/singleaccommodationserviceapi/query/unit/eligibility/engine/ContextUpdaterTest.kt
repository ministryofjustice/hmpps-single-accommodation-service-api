package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.DtrEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class ContextUpdaterTest {
  private val context = EvaluationContext<EligibilityTreeResultStatus, DomainData>(
    data = buildDomainData(),
    currentResult = buildEligibilityTreeResult(
      serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED,
    ),
  )

  private val failureReasons = listOf(
    FailureReason.CRS_NOT_LIVE,
    FailureReason.DTR_REFERRAL_EXPIRED,
  )

  @Nested
  inner class UpdateTests {
    @Test
    fun `update passes failure reasons to toServiceResult context`() {
      var reasonsSeenByToServiceResult: List<FailureReason> = emptyList()
      val updater = object : ContextUpdater<DomainData, EligibilityTreeResultStatus>() {
        override fun toServiceResult(
          context: EvaluationContext<EligibilityTreeResultStatus, DomainData>,
        ): EligibilityTreeResult<EligibilityTreeResultStatus> {
          reasonsSeenByToServiceResult = context.currentResult!!.failureReasons
          return buildEligibilityTreeResult(
            serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_DTR_CRS,
          )
        }
      }

      updater.update(context, failureReasons)

      Assertions.assertThat(reasonsSeenByToServiceResult).containsExactlyElementsOf(failureReasons)
    }

    @Test
    fun `update does not propagate failure reasons by default`() {
      val updater = object : ContextUpdater<DomainData, EligibilityTreeResultStatus>() {
        override fun toServiceResult(
          context: EvaluationContext<EligibilityTreeResultStatus, DomainData>,
        ): EligibilityTreeResult<EligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_DTR_CRS,
        )
      }

      val result = updater.update(context, failureReasons)

      Assertions.assertThat(result.currentResult!!.failureReasons).isEmpty()
    }

    @Test
    fun `update propagates failure reasons when configured`() {
      val updater = object : ContextUpdater<DomainData, EligibilityTreeResultStatus>() {
        override val propagatesFailureReasons: Boolean = true

        override fun toServiceResult(
          context: EvaluationContext<EligibilityTreeResultStatus, DomainData>,
        ): EligibilityTreeResult<EligibilityTreeResultStatus> = buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.CANNOT_START_YET_SUBMIT_DTR_CRS,
        )
      }

      val result = updater.update(context, failureReasons)

      Assertions.assertThat(result.currentResult!!.failureReasons).containsExactlyElementsOf(failureReasons)
    }
  }

  @Nested
  inner class CompanionObjectTests {
    @Test
    fun `constant updater replaces service result and does not propagate failure reasons`() {
      val constantResult = buildEligibilityTreeResult(serviceStatus = DtrEligibilityTreeStatus.ACCEPTED)

      val result = ContextUpdater.constant<DomainData, EligibilityTreeResultStatus>(constantResult).update(context, failureReasons)

      Assertions.assertThat(result.currentResult).isEqualTo(constantResult)
    }

    @Test
    fun `identity updater keeps current result fields and propagates failure reasons`() {
      val result = ContextUpdater.identity<DomainData, EligibilityTreeResultStatus>().update(context, failureReasons)

      Assertions.assertThat(result.currentResult!!.serviceStatus).isEqualTo(context.currentResult!!.serviceStatus)
      Assertions.assertThat(result.currentResult.failureReasons).containsExactlyElementsOf(failureReasons)
    }

    @Test
    fun `identity updater throws a clear error when currentResult has not been set`() {
      val contextWithoutResult = EvaluationContext<EligibilityTreeResultStatus, DomainData>(
        data = buildDomainData(),
        currentResult = null,
      )

      Assertions.assertThatIllegalArgumentException()
        .isThrownBy {
          ContextUpdater.identity<DomainData, EligibilityTreeResultStatus>().update(contextWithoutResult, failureReasons)
        }
        .withMessageContaining("identity")
    }
  }
}
