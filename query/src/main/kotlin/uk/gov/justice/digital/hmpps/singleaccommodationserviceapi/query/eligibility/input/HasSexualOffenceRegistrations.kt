package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius.SexualOffenceRegistrations

interface HasSexualOffenceRegistrations {
  val sexualOffenceRegistrations: SexualOffenceRegistrations?
}
