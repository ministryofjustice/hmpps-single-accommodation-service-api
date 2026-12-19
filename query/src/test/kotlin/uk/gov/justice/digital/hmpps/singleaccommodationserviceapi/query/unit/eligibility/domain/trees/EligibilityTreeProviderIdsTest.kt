package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.trees

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.EligibilityScenarioTestBase

class EligibilityTreeProviderIdsTest : EligibilityScenarioTestBase() {

  @Autowired
  private lateinit var providers: List<EligibilityTreeProvider<*, *>>

  @Test
  fun `every tree has a unique id`() {
    val ids = providers.map { it.treeInfo.id }

    assertThat(ids).isNotEmpty()
    assertThat(ids).doesNotHaveDuplicates()
  }
}
