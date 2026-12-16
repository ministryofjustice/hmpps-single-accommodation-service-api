package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.admin

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import org.springframework.test.context.TestPropertySource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCaseEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildPublicProtectionCheckerEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.withCrn
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.persistence.repository.PublicProtectionCheckerRepository
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.IntegrationTestBase

@TestPropertySource(properties = ["spring.profiles.active=test"])
class AdminPublicProtectionCheckerControllerIT : IntegrationTestBase() {
  @Autowired
  private lateinit var publicProtectionCheckerRepository: PublicProtectionCheckerRepository

  @Autowired
  private lateinit var environment: ConfigurableEnvironment

  private val crn = "A123456"
  private val adminRoles = listOf("ROLE_SAS_ADMIN_RW")

  @BeforeEach
  fun setup() {
    createTestDataSetupUserAndDeliusUser()
  }

  @Test
  fun `should delete all checks for the CRN without changing other case data`() {
    val case = caseRepository.save(buildCaseEntity { withCrn(crn) })
    val otherCase = caseRepository.save(buildCaseEntity { withCrn("B123456") })
    publicProtectionCheckerRepository.saveAll(
      listOf(
        buildPublicProtectionCheckerEntity(sasCaseId = case.id),
        buildPublicProtectionCheckerEntity(sasCaseId = case.id),
        buildPublicProtectionCheckerEntity(sasCaseId = otherCase.id),
      ),
    )

    deleteChecks()

    assertThat(publicProtectionCheckerRepository.findAllBySasCaseId(case.id)).isEmpty()
    assertThat(publicProtectionCheckerRepository.findAllBySasCaseId(otherCase.id)).hasSize(1)
    assertThat(caseRepository.findByCrn(crn)?.id).isEqualTo(case.id)
    assertThat(caseRepository.findByCrn("B123456")?.id).isEqualTo(otherCase.id)

    deleteChecks()
    assertThat(publicProtectionCheckerRepository.count()).isEqualTo(1)
  }

  @Test
  fun `should delete checks linked to an archived case`() {
    val case = caseRepository.save(buildCaseEntity { withCrn(crn) })
    publicProtectionCheckerRepository.save(buildPublicProtectionCheckerEntity(sasCaseId = case.id))
    caseRepository.archiveById(case.id)

    deleteChecks()

    assertThat(publicProtectionCheckerRepository.findAllBySasCaseId(case.id)).isEmpty()
  }

  @Test
  fun `should do nothing when the case has no checks`() {
    val case = caseRepository.save(buildCaseEntity { withCrn(crn) })

    deleteChecks()

    assertThat(publicProtectionCheckerRepository.count()).isZero()
    assertThat(caseRepository.findByCrn(crn)?.id).isEqualTo(case.id)
  }

  @Test
  fun `should do nothing when the case does not exist`() {
    deleteChecks()

    assertThat(publicProtectionCheckerRepository.count()).isZero()
    assertThat(caseRepository.findByCrn(crn)).isNull()
  }

  @Test
  fun `should reject invalid CRNs`() {
    webTestClient.delete().uri("/admin/public-protection-checker/{crn}", "invalid")
      .withClientCredentialsJwt(roles = adminRoles)
      .exchange()
      .expectStatus().isBadRequest
  }

  @Test
  fun `should reject requests without the admin role without deleting checks`() {
    val case = caseRepository.save(buildCaseEntity { withCrn(crn) })
    publicProtectionCheckerRepository.save(buildPublicProtectionCheckerEntity(sasCaseId = case.id))

    webTestClient.delete().uri("/admin/public-protection-checker/{crn}", crn)
      .withClientCredentialsJwt(roles = listOf("ROLE_SINGLE_ACCOMMODATION_SERVICE_PROBATION_PRACTITIONER"))
      .exchange()
      .expectStatus().isForbidden

    assertThat(publicProtectionCheckerRepository.findAllBySasCaseId(case.id)).hasSize(1)
  }

  @Test
  fun `should reject unauthenticated requests`() {
    webTestClient.delete().uri("/admin/public-protection-checker/{crn}", crn)
      .exchange()
      .expectStatus().isUnauthorized
  }

  @ParameterizedTest
  @ValueSource(strings = ["dev", "test"])
  fun `should allow deletion in dev and test`(profile: String) {
    val propertySourceName = "public-protection-checker-test"
    try {
      environment.propertySources.addFirst(
        MapPropertySource(propertySourceName, mapOf("spring.profiles.active" to profile)),
      )
      deleteChecks()
    } finally {
      environment.propertySources.remove(propertySourceName)
    }
  }

  @ParameterizedTest
  @ValueSource(strings = ["prod", "preprod", "local", ""])
  fun `should reject deletion outside dev and test`(profile: String) {
    val case = caseRepository.save(buildCaseEntity { withCrn(crn) })
    publicProtectionCheckerRepository.save(buildPublicProtectionCheckerEntity(sasCaseId = case.id))
    val propertySourceName = "public-protection-checker-test"

    try {
      environment.propertySources.addFirst(
        MapPropertySource(propertySourceName, mapOf("spring.profiles.active" to profile)),
      )

      webTestClient.delete().uri("/admin/public-protection-checker/{crn}", crn)
        .withClientCredentialsJwt(roles = adminRoles)
        .exchange()
        .expectStatus().isForbidden
        .expectBody()
        .jsonPath("developerMessage")
        .isEqualTo("Public protection checks can only be deleted in dev or test")

      assertThat(publicProtectionCheckerRepository.findAllBySasCaseId(case.id)).hasSize(1)
    } finally {
      environment.propertySources.remove(propertySourceName)
    }
  }

  private fun deleteChecks() {
    webTestClient.delete().uri("/admin/public-protection-checker/{crn}", crn)
      .withClientCredentialsJwt(roles = adminRoles)
      .exchange()
      .expectStatus().isNoContent
  }
}
