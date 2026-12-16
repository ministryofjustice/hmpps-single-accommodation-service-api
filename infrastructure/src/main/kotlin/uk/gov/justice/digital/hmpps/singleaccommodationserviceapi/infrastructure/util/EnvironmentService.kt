package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.util

import org.springframework.core.env.Environment
import org.springframework.stereotype.Service

@Service
class EnvironmentService(
  private val environment: Environment,
) {
  fun isDevOrTest(): Boolean = environment.getProperty("spring.profiles.active")
    ?.split(",")
    ?.any { it.trim() in setOf("dev", "test") } == true
}
