package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.unit.util

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.mock.env.MockEnvironment
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.util.EnvironmentService

class EnvironmentServiceTest {
  @ParameterizedTest
  @ValueSource(strings = ["dev", "test", "dev,other", "other,test"])
  fun `should identify dev or test from active profiles`(profiles: String) {
    val environment = MockEnvironment()
    environment.setActiveProfiles(*profiles.split(",").toTypedArray())

    assertThat(EnvironmentService(environment).isDevOrTest()).isTrue()
  }

  @ParameterizedTest
  @ValueSource(strings = ["prod", "preprod", "local", "development", "testing", "prod,other"])
  fun `should reject other active profiles`(profiles: String) {
    val environment = MockEnvironment()
    environment.setActiveProfiles(*profiles.split(",").toTypedArray())

    assertThat(EnvironmentService(environment).isDevOrTest()).isFalse()
  }

  @Test
  fun `should reject when no profiles are active`() {
    val environment = MockEnvironment()

    assertThat(EnvironmentService(environment).isDevOrTest()).isFalse()
  }
}
