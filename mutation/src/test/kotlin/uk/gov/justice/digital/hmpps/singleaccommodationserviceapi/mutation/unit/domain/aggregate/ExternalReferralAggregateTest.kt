package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.unit.domain.aggregate

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ExternalReferralWithdrawalReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.ARCHIVED_WITHDRAWAL_REASONS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.COMPLETED_WITHDRAWAL_REASONS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.ExternalReferralAggregate
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.aggregate.REJECTED_WITHDRAWAL_REASONS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.ExternalReferralInvalidStatusTransitionException
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.ExternalReferralWithdrawalReasonOtherGreaterThanMaxLengthException
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.ExternalReferralWithdrawalReasonRequiredException
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.NoteIsEmptyException
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.mutation.domain.exceptions.NoteIsGreaterThanMaxLengthException
import java.time.LocalDate
import java.util.UUID
import java.util.stream.Stream
import kotlin.random.Random

class ExternalReferralAggregateTest {

  private val submissionDate = LocalDate.of(2026, 1, 15)

  @Test
  fun `hydrateNew and update produces a snapshot with all fields`() {
    val caseId = UUID.randomUUID()
    val crn = "X123456"

    val aggregate = ExternalReferralAggregate.hydrateNew(caseId = caseId, crn = crn)
    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = "Organisation name",
      website = "https://www.charity.org",
      submissionNote = "A submission note",
      email = "contact@example.com",
      phoneNumber = "01234567890",
    )

    val snapshot = aggregate.snapshot()

    assertThat(snapshot.id).isNotNull()
    assertThat(snapshot.caseId).isEqualTo(caseId)
    assertThat(snapshot.crn).isEqualTo(crn)
    assertThat(snapshot.referenceNumber).isEqualTo("REF-001")
    assertThat(snapshot.submissionDate).isEqualTo(submissionDate)
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.SUBMITTED)
    assertThat(snapshot.organisationName).isEqualTo("Organisation name")
    assertThat(snapshot.website).isEqualTo("https://www.charity.org")
    assertThat(snapshot.submissionNote).isEqualTo("A submission note")
    assertThat(snapshot.email).isEqualTo("contact@example.com")
    assertThat(snapshot.phoneNumber).isEqualTo("01234567890")
  }

  @Test
  fun `blank contact email and contact number are treated as absent`() {
    val aggregate = ExternalReferralAggregate.hydrateNew(caseId = UUID.randomUUID(), crn = "X123456")
    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = "Organisation name",
      website = "https://www.charity.org",
      submissionNote = "A submission note",
      email = "   ",
      phoneNumber = "   ",
    )

    val snapshot = aggregate.snapshot()

    assertThat(snapshot.email).isNull()
    assertThat(snapshot.phoneNumber).isNull()
  }

  @Test
  fun `hydrateExisting and update produces a snapshot with the updated fields`() {
    val id = UUID.randomUUID()
    val caseId = UUID.randomUUID()
    val crn = "X123456"
    val newSubmissionDate = LocalDate.of(2026, 3, 1)

    val aggregate = ExternalReferralAggregate.hydrateExisting(
      id = id,
      caseId = caseId,
      crn = crn,
      referenceNumber = "REF-001",
      submissionDate = LocalDate.of(2026, 2, 20),
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = "Organisation name",
      website = "https://www.charity.org",
      submissionNote = "A submission note",
      notes = emptyList(),
    )

    aggregate.updateExternalReferral(
      submissionDate = newSubmissionDate,
      referenceNumber = "REF-002",
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = "New organisation name",
      website = "https://www.new-charity.org",
      submissionNote = "An updated submission note",
    )

    val snapshot = aggregate.snapshot()

    assertThat(snapshot.id).isEqualTo(id)
    assertThat(snapshot.caseId).isEqualTo(caseId)
    assertThat(snapshot.crn).isEqualTo(crn)
    assertThat(snapshot.referenceNumber).isEqualTo("REF-002")
    assertThat(snapshot.submissionDate).isEqualTo(newSubmissionDate)
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.SUBMITTED)
    assertThat(snapshot.organisationName).isEqualTo("New organisation name")
    assertThat(snapshot.website).isEqualTo("https://www.new-charity.org")
    assertThat(snapshot.submissionNote).isEqualTo("An updated submission note")
  }

  @ParameterizedTest
  @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
  fun `blank submission note is normalised to null`(note: String) {
    val aggregate = ExternalReferralAggregate.hydrateNew(caseId = UUID.randomUUID(), crn = "X123456")
    aggregate.updateExternalReferral(
      submissionDate = LocalDate.of(2026, 2, 20),
      referenceNumber = null,
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = null,
      website = null,
      submissionNote = note,
    )

    assertThat(aggregate.snapshot().submissionNote).isNull()
  }

  @Test
  fun `should addNote successfully`() {
    val aggregate = hydrateAndCreateReferral()

    val note = "note"
    aggregate.addNote(note)

    val aggregateSnapshot = aggregate.snapshot()

    assertThat(aggregateSnapshot.notes.first().id).isNotNull
    assertThat(aggregateSnapshot.notes.first().note).isEqualTo(note)
    assertThat(aggregateSnapshot.submissionDate).isEqualTo(submissionDate)
    assertThat(aggregateSnapshot.status).isEqualTo(ExternalReferralStatus.SUBMITTED)
  }

  @ParameterizedTest
  @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
  fun `addNote should throw NoteIsEmptyException domain exception when note is blank`(note: String) {
    assertThrows<NoteIsEmptyException> {
      val aggregate = hydrateAndCreateReferral()
      aggregate.addNote(note)
    }
  }

  @Test
  @Suppress("MaxLineLength")
  fun `addNote should throw NoteIsGreaterThanMaxLengthException domain exception when note is greater than 4000 chars`() {
    assertThrows<NoteIsGreaterThanMaxLengthException> {
      val aggregate = hydrateAndCreateReferral()
      aggregate.addNote(note = "a".repeat(4001))
    }
  }

  @Test
  fun `addNote should not throw exception when the note length is within the min-length and max-length boundaries`() {
    shouldSuccessfullyAddNote(note = "a".repeat(Random.nextInt(1, 4000)))
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED", "ACCEPTED", "REJECTED"])
  fun `updateExternalReferral accepts an outcome note without a reason for the given status`(
    status: ExternalReferralStatus,
  ) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = status,
      organisationName = null,
      website = null,
      submissionNote = null,
      outcomeNote = "An outcome note",
    )

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(status)
    assertThat(snapshot.withdrawalReason).isNull()
    assertThat(snapshot.withdrawalNote).isNull()
    assertThat(snapshot.outcomeNote).isEqualTo("An outcome note")
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED", "ACCEPTED", "REJECTED"])
  fun `updateExternalReferral accepts statuses without a reason or outcome note`(status: ExternalReferralStatus) {
    val aggregate = ExternalReferralAggregate.hydrateNew(caseId = UUID.randomUUID(), crn = "X123456")

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = status,
      organisationName = null,
      website = null,
      submissionNote = null,
    )

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(status)
    assertThat(snapshot.withdrawalReason).isNull()
    assertThat(snapshot.withdrawalNote).isNull()
    assertThat(snapshot.outcomeNote).isNull()
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED", "ACCEPTED", "REJECTED"])
  fun `updateExternalReferral preserves separately recorded withdrawal details`(status: ExternalReferralStatus) {
    val aggregate = ExternalReferralAggregate.hydrateExisting(
      id = UUID.randomUUID(),
      caseId = UUID.randomUUID(),
      crn = "X123456",
      referenceNumber = "REF-001",
      submissionDate = submissionDate,
      status = status,
      organisationName = null,
      website = null,
      submissionNote = null,
      notes = emptyList(),
      withdrawalReason = ExternalReferralWithdrawalReason.NO_CAPACITY,
      withdrawalNote = "Existing withdrawal note",
    )

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = status,
      organisationName = null,
      website = null,
      submissionNote = null,
    )

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(status)
    assertThat(snapshot.withdrawalReason).isEqualTo(ExternalReferralWithdrawalReason.NO_CAPACITY)
    assertThat(snapshot.withdrawalNote).isEqualTo("Existing withdrawal note")
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED", "ACCEPTED", "REJECTED"])
  fun `updateExternalReferral rejects outcome notes longer than 4000 characters`(status: ExternalReferralStatus) {
    val aggregate = hydrateAndCreateReferral()

    assertThrows<NoteIsGreaterThanMaxLengthException> {
      aggregate.updateExternalReferral(
        submissionDate = submissionDate,
        referenceNumber = "REF-001",
        status = status,
        organisationName = null,
        website = null,
        submissionNote = null,
        outcomeNote = "a".repeat(4001),
      )
    }
  }

  @ParameterizedTest
  @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
  fun `updateExternalReferral normalises blank outcome notes to null`(note: String) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = null,
      website = null,
      submissionNote = null,
      outcomeNote = note,
    )

    assertThat(aggregate.snapshot().outcomeNote).isNull()
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED", "ACCEPTED", "REJECTED"])
  fun `updateExternalReferral accepts outcome notes at the maximum length`(status: ExternalReferralStatus) {
    val aggregate = hydrateAndCreateReferral()
    val note = "a".repeat(4000)

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = status,
      organisationName = null,
      website = null,
      submissionNote = null,
      outcomeNote = note,
    )

    assertThat(aggregate.snapshot().outcomeNote).isEqualTo(note)
  }

  @Test
  fun `updateExternalReferral clears an omitted outcomeNote when moving from REJECTED to ACCEPTED`() {
    val aggregate = hydrateAndCreateReferral()
    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.REJECTED,
      organisationName = null,
      website = null,
      submissionNote = null,
      outcomeNote = "An outcome note",
    )

    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.ACCEPTED,
      organisationName = null,
      website = null,
      submissionNote = null,
    )

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.ACCEPTED)
    assertThat(snapshot.withdrawalReason).isNull()
    assertThat(snapshot.outcomeNote).isNull()
  }

  @ParameterizedTest
  @EnumSource(value = ExternalReferralStatus::class, names = ["SUBMITTED"], mode = EnumSource.Mode.EXCLUDE)
  fun `updateExternalReferral rejects moving back to SUBMITTED without changing the referral`(
    status: ExternalReferralStatus,
  ) {
    val aggregate = ExternalReferralAggregate.hydrateExisting(
      id = UUID.randomUUID(),
      caseId = UUID.randomUUID(),
      crn = "X123456",
      referenceNumber = "REF-001",
      submissionDate = submissionDate,
      status = status,
      organisationName = "An organisation",
      website = "https://www.charity.org",
      submissionNote = "A submission note",
      notes = emptyList(),
      withdrawalReason = ExternalReferralWithdrawalReason.NO_CAPACITY,
      withdrawalNote = "A withdrawal note",
      outcomeNote = "An outcome note",
    )
    val originalSnapshot = aggregate.snapshot()

    assertThrows<ExternalReferralInvalidStatusTransitionException> {
      aggregate.updateExternalReferral(
        submissionDate = submissionDate.plusDays(1),
        referenceNumber = "REF-002",
        status = ExternalReferralStatus.SUBMITTED,
        organisationName = null,
        website = null,
        submissionNote = null,
      )
    }

    assertThat(aggregate.snapshot()).isEqualTo(originalSnapshot)
  }

  private fun shouldSuccessfullyAddNote(note: String) {
    val aggregate = hydrateAndCreateReferral()
    aggregate.addNote(note)
    assertThat(aggregate.snapshot().notes.first().note).isEqualTo(note)
  }

  @ParameterizedTest
  @MethodSource("completedWithdrawalReasons")
  fun `updateExternalReferralWithdrawal sets status to COMPLETED for completed withdrawal reasons`(
    withdrawalReason: ExternalReferralWithdrawalReason,
  ) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(withdrawalReason = withdrawalReason)

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.COMPLETED)
    assertThat(snapshot.withdrawalReason).isEqualTo(withdrawalReason)
  }

  @ParameterizedTest
  @MethodSource("archivedWithdrawalReasons")
  fun `updateExternalReferralWithdrawal sets status to ARCHIVED for archived withdrawal reasons`(
    withdrawalReason: ExternalReferralWithdrawalReason,
  ) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = withdrawalReason,
      otherReason = "Some other reason",
    )

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.ARCHIVED)
    assertThat(snapshot.withdrawalReason).isEqualTo(withdrawalReason)
  }

  @ParameterizedTest
  @MethodSource("rejectedWithdrawalReasons")
  fun `updateExternalReferralWithdrawal sets status to REJECTED for rejected withdrawal reasons`(
    withdrawalReason: ExternalReferralWithdrawalReason,
  ) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(withdrawalReason = withdrawalReason)

    val snapshot = aggregate.snapshot()
    assertThat(snapshot.status).isEqualTo(ExternalReferralStatus.REJECTED)
    assertThat(snapshot.withdrawalReason).isEqualTo(withdrawalReason)
  }

  @Test
  fun `updateExternalReferralWithdrawal records a withdrawal note`() {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE,
      withdrawalNote = "A withdrawal note",
    )

    assertThat(aggregate.snapshot().withdrawalReason).isEqualTo(ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE)
    assertThat(aggregate.snapshot().withdrawalNote).isEqualTo("A withdrawal note")
  }

  @ParameterizedTest
  @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
  fun `updateExternalReferralWithdrawal normalises a blank withdrawal note to null`(note: String) {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE,
      withdrawalNote = note,
    )

    assertThat(aggregate.snapshot().withdrawalNote).isNull()
  }

  @Test
  fun `updateExternalReferralWithdrawal throws exception when the withdrawal note exceeds the maximum length`() {
    val aggregate = hydrateAndCreateReferral()

    assertThrows<NoteIsGreaterThanMaxLengthException> {
      aggregate.updateExternalReferralWithdrawal(
        withdrawalReason = ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE,
        withdrawalNote = "a".repeat(4001),
      )
    }
  }

  @Test
  fun `updateExternalReferralWithdrawal record with other reason`() {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.ANOTHER_REASON,
      otherReason = "Some other reason",
    )

    assertThat(aggregate.snapshot().withdrawalReason).isEqualTo(ExternalReferralWithdrawalReason.ANOTHER_REASON)
    assertThat(aggregate.snapshot().otherReason).isEqualTo("Some other reason")
  }

  @Test
  fun `updateExternalReferralWithdrawal ignores other reason when the reason is not ANOTHER_REASON`() {
    val aggregate = hydrateAndCreateReferral()

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.NO_CAPACITY,
      otherReason = "Some other reason",
    )

    assertThat(aggregate.snapshot().otherReason).isNull()
  }

  @Test
  @Suppress("MaxLineLength")
  fun `updateExternalReferralWithdrawal clears a previously set other reason when the reason changes from ANOTHER_REASON`() {
    val aggregate = hydrateAndCreateReferral()
    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.ANOTHER_REASON,
      otherReason = "Some other reason",
    )
    assertThat(aggregate.snapshot().otherReason).isEqualTo("Some other reason")

    aggregate.updateExternalReferralWithdrawal(
      withdrawalReason = ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE,
    )

    assertThat(aggregate.snapshot().withdrawalReason).isEqualTo(ExternalReferralWithdrawalReason.PLACEMENT_COMPLETE)
    assertThat(aggregate.snapshot().otherReason).isNull()
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = [" ", "   "])
  fun `updateExternalReferralWithdrawal throws exception when ANOTHER_REASON has a missing or blank other reason`(
    otherReason: String?,
  ) {
    val aggregate = hydrateAndCreateReferral()

    assertThrows<ExternalReferralWithdrawalReasonRequiredException> {
      aggregate.updateExternalReferralWithdrawal(
        withdrawalReason = ExternalReferralWithdrawalReason.ANOTHER_REASON,
        otherReason = otherReason,
      )
    }
  }

  @Test
  fun `updateExternalReferralWithdrawal throws exception when the other reason exceeds the maximum length`() {
    val aggregate = hydrateAndCreateReferral()

    assertThrows<ExternalReferralWithdrawalReasonOtherGreaterThanMaxLengthException> {
      aggregate.updateExternalReferralWithdrawal(
        withdrawalReason = ExternalReferralWithdrawalReason.ANOTHER_REASON,
        otherReason = "a".repeat(4001),
      )
    }
  }

  private fun hydrateAndCreateReferral(): ExternalReferralAggregate {
    val aggregate = ExternalReferralAggregate.hydrateNew(caseId = UUID.randomUUID(), crn = "X123456")
    aggregate.updateExternalReferral(
      submissionDate = submissionDate,
      referenceNumber = "REF-001",
      status = ExternalReferralStatus.SUBMITTED,
      organisationName = null,
      website = null,
      submissionNote = null,
    )
    return aggregate
  }

  private companion object {
    @JvmStatic
    fun completedWithdrawalReasons(): Stream<ExternalReferralWithdrawalReason> = COMPLETED_WITHDRAWAL_REASONS.stream()

    @JvmStatic
    fun archivedWithdrawalReasons(): Stream<ExternalReferralWithdrawalReason> = ARCHIVED_WITHDRAWAL_REASONS.stream()

    @JvmStatic
    fun rejectedWithdrawalReasons(): Stream<ExternalReferralWithdrawalReason> = REJECTED_WITHDRAWAL_REASONS.stream()
  }
}
