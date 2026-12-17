package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.time.LocalDate

class Cas1StatusNotUpcomingOrStartableRuleTest {
  private val description = "FAIL if the CAS1 status is not upcoming, not started or application rejected"

  @ParameterizedTest
  @EnumSource(value = Cas1EligibilityTreeStatus::class, names = ["UPCOMING", "NOT_STARTED", "APPLICATION_REJECTED"])
  fun `rule passes for the specified CAS1 statuses`(status: Cas1EligibilityTreeStatus) {
    assertStatus(status, RuleStatus.PASS)
  }

  @ParameterizedTest
  @EnumSource(
    value = Cas1EligibilityTreeStatus::class,
    names = ["UPCOMING", "NOT_STARTED", "APPLICATION_REJECTED", "HIDE"],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `rule fails for all other CAS1 statuses`(status: Cas1EligibilityTreeStatus) {
    assertStatus(status, RuleStatus.FAIL)
  }

  @Test
  fun `rule throws if the CAS1 tree ignoring PPC returns HIDE`() {
    val data = buildDomainData()
    val rule = Cas1StatusNotUpcomingOrStartableRule(mockTree(data, Cas1EligibilityTreeStatus.HIDE))

    assertThatThrownBy { rule.evaluate(data) }
      .isInstanceOf(IllegalStateException::class.java)
      .hasMessage("CAS1 tree ignoring PPC returned HIDE for crn ${data.crn}")
  }

  private fun assertStatus(status: Cas1EligibilityTreeStatus, expected: RuleStatus) {
    val data = buildDomainData()
    val tree = mockTree(data, status)
    val rule = Cas1StatusNotUpcomingOrStartableRule(tree)

    assertThat(rule.evaluate(data)).isEqualTo(RuleResult(description, expected))
    verify(exactly = 1) { tree.initialContext(data) }
  }

  private fun mockTree(data: DomainData, status: Cas1EligibilityTreeStatus): Cas1EligibilityTreeProvider {
    val context = EvaluationContext<DomainData, Cas1EligibilityTreeStatus>(data = data, currentResult = null)
    val node = mockk<DecisionNode<DomainData, Cas1EligibilityTreeStatus>>()
    every { node.eval(any()) } answers {
      assertThat(firstArg<EvaluationContext<DomainData, Cas1EligibilityTreeStatus>>()).isSameAs(context)
      EligibilityTreeResult(
        serviceStatus = status,
        actionStartDate = if (status.isUpcoming) LocalDate.of(2026, 1, 1) else null,
      )
    }
    return mockk<Cas1EligibilityTreeProvider> {
      every { initialContext(data) } returns context
      every { treeIgnoringPpc() } returns node
    }
  }
}
