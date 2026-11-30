package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus

val Cas1RequestForPlacementStatus.statusLabel: String
  get() = when (this) {
    Cas1RequestForPlacementStatus.REQUEST_UNSUBMITTED -> "Request unsubmitted"
    Cas1RequestForPlacementStatus.REQUEST_REJECTED -> "Request rejected"
    Cas1RequestForPlacementStatus.REQUEST_SUBMITTED -> "Request submitted"
    Cas1RequestForPlacementStatus.AWAITING_MATCH -> "Awaiting match"
    Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN -> "Request withdrawn"
    Cas1RequestForPlacementStatus.PLACEMENT_BOOKED -> "Placement booked"
  }

val Cas1PlacementStatus.statusLabel: String
  get() = when (this) {
    Cas1PlacementStatus.ARRIVED -> "Arrived"
    Cas1PlacementStatus.UPCOMING -> "Upcoming"
    Cas1PlacementStatus.DEPARTED -> "Departed"
    Cas1PlacementStatus.NOT_ARRIVED -> "Not arrived"
    Cas1PlacementStatus.CANCELLED -> "Cancelled"
  }

val Cas1ApplicationStatus.statusLabel: String
  get() = when (this) {
    Cas1ApplicationStatus.AWAITING_ASSESSMENT -> "Awaiting assessment"
    Cas1ApplicationStatus.UNALLOCATED_ASSESSMENT -> "Unallocated assessment"
    Cas1ApplicationStatus.ASSESSMENT_IN_PROGRESS -> "Assessment in progress"
    Cas1ApplicationStatus.AWAITING_PLACEMENT -> "Awaiting placement"
    Cas1ApplicationStatus.PLACEMENT_ALLOCATED -> "Placement allocated"
    Cas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION -> "Requested further information"
    Cas1ApplicationStatus.PENDING_PLACEMENT_REQUEST -> "Pending placement request"
    Cas1ApplicationStatus.STARTED -> "Started"
    Cas1ApplicationStatus.REJECTED -> "Rejected"
    Cas1ApplicationStatus.INAPPLICABLE -> "Inapplicable"
    Cas1ApplicationStatus.WITHDRAWN -> "Withdrawn"
    Cas1ApplicationStatus.EXPIRED -> "Expired"
  }

val Cas2AssessmentStatus.statusLabel: String
  get() = when (this) {
    Cas2AssessmentStatus.MORE_INFO_REQUESTED -> "More information needed"
    Cas2AssessmentStatus.AWAITING_DECISION -> "Awaiting decision"
    Cas2AssessmentStatus.ON_WAITING_LIST -> "On waiting list"
    Cas2AssessmentStatus.PLACE_OFFERED -> "Place offered"
    Cas2AssessmentStatus.OFFER_ACCEPTED -> "Offer accepted"
    Cas2AssessmentStatus.OFFER_DECLINED -> "Offer declined"
    Cas2AssessmentStatus.WITHDRAWN -> "Withdrawn"
    Cas2AssessmentStatus.CANCELLED -> "Cancelled"
    Cas2AssessmentStatus.AWAITING_ARRIVAL -> "Awaiting arrival"
  }

val Cas3ApplicationStatus.statusLabel: String
  get() = when (this) {
    Cas3ApplicationStatus.IN_PROGRESS -> "In Progress"
    Cas3ApplicationStatus.SUBMITTED -> "Submitted"
    Cas3ApplicationStatus.REQUESTED_FURTHER_INFORMATION -> "Requested Further Information"
    Cas3ApplicationStatus.REJECTED -> "Rejected"
  }

val Cas3AssessmentStatus.statusLabel: String
  get() = when (this) {
    Cas3AssessmentStatus.UNALLOCATED -> "Unallocated"
    Cas3AssessmentStatus.IN_REVIEW -> "In Review"
    Cas3AssessmentStatus.READY_TO_PLACE -> "Ready to Place"
    Cas3AssessmentStatus.CLOSED -> "Closed"
    Cas3AssessmentStatus.REJECTED -> "Rejected"
  }

val Cas3BookingStatus.statusLabel: String
  get() = when (this) {
    Cas3BookingStatus.PROVISIONAL -> "Provisional"
    Cas3BookingStatus.CONFIRMED -> "Confirmed"
    Cas3BookingStatus.ARRIVED -> "Arrived"
    Cas3BookingStatus.NOT_MINUS_ARRIVED -> "Not arrived"
    Cas3BookingStatus.DEPARTED -> "Departed"
    Cas3BookingStatus.CANCELLED -> "Cancelled"
    Cas3BookingStatus.CLOSED -> "Closed"
  }
