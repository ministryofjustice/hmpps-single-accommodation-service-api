package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.unit.util

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.mock.env.MockEnvironment
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.util.EnvironmentService

class EnvironmentServiceTest {
  @ParameterizedTest
  @ValueSource(strings = ["dev", "test", "dev,other", "other, test"])
  fun `should identify dev or test from the active profiles property`(profiles: String) {
    val environment = MockEnvironment().withProperty("spring.profiles.active", profiles)

    assertThat(EnvironmentService(environment).isDevOrTest()).isTrue()
  }

  @ParameterizedTest
  @ValueSource(strings = ["prod", "preprod", "local", "", "development", "testing", "prod,other"])
  fun `should reject other profile property values`(profiles: String) {
    val environment = MockEnvironment().withProperty("spring.profiles.active", profiles)

    assertThat(EnvironmentService(environment).isDevOrTest()).isFalse()
  }

  @Test
  fun `should reject a missing property even when test is an active profile`() {
    val environment = MockEnvironment()
    environment.setActiveProfiles("test")

    assertThat(EnvironmentService(environment).isDevOrTest()).isFalse()
  }
}
