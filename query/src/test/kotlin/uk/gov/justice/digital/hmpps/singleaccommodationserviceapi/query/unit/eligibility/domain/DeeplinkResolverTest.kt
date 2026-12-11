package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.ApprovedPremisesCachingService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3UrlTemplates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.DeeplinkResolver
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas2EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas3EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.LegacyEligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeResult

class DeeplinkResolverTest {
  private val cas1ApplicationStartUrl = "CAS1_APPLICATION_START_URL"
  private val cas1ApplicationViewUrl = "CAS1_APPLICATION_VIEW_URL"
  private val cas2ApplicationStartUrl = "CAS2_APPLICATION_START_URL#crn"
  private val cas2ApplicationViewUrl = "CAS2_APPLICATION_VIEW_URL"
  private val cas3ReferralStartUrl = "CAS3_REFERRAL_START_URL"
  private val cas3ReferralViewUrl = "CAS3_REFERRAL_VIEW_URL"
  private val approvedPremisesCachingService = mockk<ApprovedPremisesCachingService> {
    every { getCas1UrlTemplates() } returns Cas1UrlTemplates(cas1ApplicationStartUrl)
    every { getCas2UrlTemplates() } returns Cas2UrlTemplates(cas2ApplicationStartUrl)
    every { getCas3UrlTemplates() } returns Cas3UrlTemplates(cas3ReferralStartUrl)
  }
  private val resolver = DeeplinkResolver(approvedPremisesCachingService)

  private val crn = "X123456"

  @Nested
  inner class Cas1 {
    private val draftWithExpiredOutcome = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = buildCas1ApplicationV2(status = Cas1ApplicationStatus.STARTED, uiUrl = "/draft"),
        currentOutcomeApplication = buildCas1ApplicationV2(status = Cas1ApplicationStatus.EXPIRED, uiUrl = "/expired"),
        currentOutcome = null,
      ),
    )

    @Test
    fun `CAS1_START_APPLICATION resolves to the application start url template`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(),
      )

      assertThat(result.url).isEqualTo(cas1ApplicationStartUrl)
    }

    @Test
    fun `CAS1_START_APPLICATION resolves to a null url when the url templates fetch fails`() {
      every { approvedPremisesCachingService.getCas1UrlTemplates() } throws RuntimeException("boom")

      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas1EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(),
      )

      assertThat(result.url).isNull()
    }

    @Test
    fun `CAS1_VIEW_APPLICATION resolves to the application uiUrl`() {
      val cas1Application = buildCas1ApplicationV2(
        uiUrl = cas1ApplicationViewUrl,
      )
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas1EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(
          cas1Application = buildCas1ApplicationDomainData(
            currentOutcomeApplication = cas1Application,
            currentOutcome = null,
          ),
        ),
      )

      assertThat(result.url).isEqualTo(cas1ApplicationViewUrl)
    }

    @Test
    fun `CAS1_VIEW_APPLICATION falls back to the active application when there is no current outcome application`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.NOT_SUBMITTED),
        buildDomainData(
          cas1Application = buildCas1ApplicationDomainData(
            activeApplication = buildCas1ApplicationV2(uiUrl = cas1ApplicationViewUrl),
            currentOutcomeApplication = null,
            currentOutcome = null,
          ),
        ),
      )

      assertThat(result.url).isEqualTo(cas1ApplicationViewUrl)
    }

    @Test
    fun `CAS1_VIEW_APPLICATION prefers the current outcome application over the active application`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.NOT_SUBMITTED),
        buildDomainData(
          cas1Application = buildCas1ApplicationDomainData(
            activeApplication = buildCas1ApplicationV2(uiUrl = "/active"),
            currentOutcomeApplication = buildCas1ApplicationV2(uiUrl = cas1ApplicationViewUrl),
            currentOutcome = null,
          ),
        ),
      )

      assertThat(result.url).isEqualTo(cas1ApplicationViewUrl)
    }

    @Test
    fun `CAS1_NOT_SUBMITTED resolves to the active draft when the current outcome application has expired`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.NOT_SUBMITTED),
        draftWithExpiredOutcome,
      )

      assertThat(result.url).isEqualTo("/draft")
    }

    @Test
    fun `CAS1_PLACEMENT_REQUEST_SUBMITTED resolves to the expired current outcome application`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_SUBMITTED),
        draftWithExpiredOutcome,
      )

      assertThat(result.url).isEqualTo("/expired")
    }

    @Test
    fun `CAS1_VIEW_APPLICATION with no application resolves to null url`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas1EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(
          cas1Application = buildCas1ApplicationDomainData(
            activeApplication = null,
            currentOutcomeApplication = null,
          ),
        ),
      )

      assertThat(result.url).isNull()
    }
  }

  @Nested
  inner class Cas2 {
    @Test
    fun `CAS2_START_APPLICATION resolves to the CAS2 application start url template`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(crn = crn),
      )

      assertThat(result.url).isEqualTo("CAS2_APPLICATION_START_URL$crn")
    }

    @Test
    fun `CAS2_START_APPLICATION resolves to a null url when the url templates fetch fails`() {
      every { approvedPremisesCachingService.getCas2UrlTemplates() } throws RuntimeException("boom")

      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas2EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(crn = crn),
      )

      assertThat(result.url).isNull()
    }

    @Test
    fun `CAS2_VIEW_APPLICATION resolves to the application uiUrl`() {
      val cas2Application = buildCas2ApplicationDomainData(
        application = buildCas2Application(
          uiUrl = cas2ApplicationViewUrl,
        ),
      )
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas2EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(cas2Application = cas2Application, crn = crn),
      )

      assertThat(result.url).isEqualTo(cas2ApplicationViewUrl)
    }

    @Test
    fun `CAS2_VIEW_APPLICATION with no application resolves to null url`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas2EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(cas2Application = null, crn = crn),
      )

      assertThat(result.url).isNull()
    }
  }

  @Nested
  inner class Ppc {
    @Test
    fun `PPC_START_CHECKER resolves to a null placeholder url`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = LegacyEligibilityTreeResultStatus.PPC_NOT_STARTED,
          url = "previous-url",
        ),
        buildDomainData(),
      )

      assertThat(result.url).isNull()
    }
  }

  @Nested
  inner class Cas3 {
    @Test
    fun `CAS3_START_REFERRAL resolves to the CAS3 referral start url template`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(),
      )

      assertThat(result.url).isEqualTo(cas3ReferralStartUrl)
    }

    @Test
    fun `CAS3_START_REFERRAL resolves to a null url when the url templates fetch fails`() {
      every { approvedPremisesCachingService.getCas3UrlTemplates() } throws RuntimeException("boom")

      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.NOT_STARTED,
        ),
        buildDomainData(),
      )

      assertThat(result.url).isNull()
    }

    @Test
    fun `CAS3_VIEW_REFERRAL resolves to the application uiUrl`() {
      val cas3Application = buildCas3Application(
        uiUrl = cas3ReferralViewUrl,
      )
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(cas3Application = cas3Application),
      )

      assertThat(result.url).isEqualTo(cas3ReferralViewUrl)
    }

    @Test
    fun `CAS3_VIEW_REFERRAL with no application resolves to null url`() {
      val result = resolver.resolve(
        buildEligibilityTreeResult(
          serviceStatus = Cas3EligibilityTreeStatus.NOT_SUBMITTED,
        ),
        buildDomainData(cas3Application = null),
      )

      assertThat(result.url).isNull()
    }
  }

  @Test
  fun `null linkType leaves result unchanged`() {
    val original = buildEligibilityTreeResult(serviceStatus = Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
    val result = resolver.resolve(original, buildDomainData())

    assertThat(result).isSameAs(original)
  }
}
