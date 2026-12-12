package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus

val allEligibilityTreeStatuses: List<EligibilityTreeResultStatus> =
  Cas1ApplicationTreeStatus.entries +
    Cas2EligibilityTreeStatus.entries +
    Cas3EligibilityTreeStatus.entries +
    CrsEligibilityTreeStatus.entries +
    DtrEligibilityTreeStatus.entries +
    PaEligibilityTreeStatus.entries +
    PpcEligibilityTreeStatus.entries
