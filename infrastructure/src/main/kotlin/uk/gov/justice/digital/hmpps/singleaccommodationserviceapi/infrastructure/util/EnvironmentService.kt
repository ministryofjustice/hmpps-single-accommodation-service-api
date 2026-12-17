package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.util

import org.springframework.core.env.Environment
import org.springframework.stereotype.Service

@Service
class EnvironmentService(
  private val environment: Environment,
) {
  fun isDevOrTest(): Boolean = environment.activeProfiles.any { it == "dev" || it == "test" }
}
