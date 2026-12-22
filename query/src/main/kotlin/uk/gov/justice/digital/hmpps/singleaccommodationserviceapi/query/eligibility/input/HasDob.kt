package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input

import java.time.LocalDate

interface HasDob {
  val dob: LocalDate?
}
