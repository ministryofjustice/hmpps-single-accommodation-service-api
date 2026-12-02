package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.externalreferral.json

import java.util.UUID

fun createExternalReferralRequestBody(
  submissionDate: String = "2026-02-20",
  referenceNumber: String? = "REF-001",
  status: String = "SUBMITTED",
  organisationName: String? = "Organisation name",
  website: String? = "https://www.charity.org",
  submissionNote: String? = null,
  email: String? = null,
  phoneNumber: String? = null,
  outcomeNote: String? = null,
): String = """
{
  "submissionDate": "$submissionDate",
  "status": "$status"${if (referenceNumber != null) {
  """,
  "referenceNumber": "$referenceNumber""""
} else {
  ""
}}${if (organisationName != null) {
  """,
  "organisationName": "$organisationName""""
} else {
  ""
}}${if (website != null) {
  """,
  "website": "$website""""
} else {
  ""
}}${if (submissionNote != null) {
  """,
  "submissionNote": "$submissionNote""""
} else {
  ""
}}${if (email != null) {
  """,
  "email": "$email""""
} else {
  ""
}}${if (phoneNumber != null) {
  """,
  "phoneNumber": "$phoneNumber""""
} else {
  ""
}}${if (outcomeNote != null) {
  """,
  "outcomeNote": "$outcomeNote""""
} else {
  ""
}}
}
""".trimIndent()

@Suppress("LongParameterList")
fun expectedExternalReferralResponseBody(
  id: UUID,
  caseId: UUID,
  crn: String,
  submissionDate: String = "2026-02-20",
  referenceNumber: String? = "REF-001",
  status: String = "SUBMITTED",
  createdBy: String,
  createdByUsername: String,
  createdAt: String,
  organisationName: String? = "Organisation name",
  website: String? = "https://www.charity.org",
  submissionNote: String? = null,
  email: String? = null,
  phoneNumber: String? = null,
  outcomeNote: String? = null,
  withdrawalReason: String? = null,
  otherReason: String? = null,
  withdrawalNote: String? = null,
): String = """
{
  "caseId": "$caseId",
  "crn": "$crn",
  "status": "$status",
  "submission": {
    "id": "$id",
    "referenceNumber": ${if (referenceNumber != null) "\"$referenceNumber\"" else "null"},
    "submissionDate": "$submissionDate",
    "createdBy": "$createdBy",
    "createdByUsername": "$createdByUsername",
    "createdAt": "$createdAt",
    "organisationName": ${if (organisationName != null) "\"$organisationName\"" else "null"},
    "website": ${if (website != null) "\"$website\"" else "null"},
    "submissionNote": ${if (submissionNote != null) "\"$submissionNote\"" else "null"},
    "email": ${if (email != null) "\"$email\"" else "null"},
    "phoneNumber": ${if (phoneNumber != null) "\"$phoneNumber\"" else "null"},
    "outcomeNote": ${if (outcomeNote != null) "\"$outcomeNote\"" else "null"}
  },
  "withdrawalReason": ${if (withdrawalReason != null) "\"$withdrawalReason\"" else "null"},
  "otherReason": ${if (otherReason != null) "\"$otherReason\"" else "null"},
  "withdrawalNote": ${if (withdrawalNote != null) "\"$withdrawalNote\"" else "null"}
}
""".trimIndent()

fun externalReferralNoteRequestBody(note: String): String = """
  {
    "note" : "$note"
  }
""".trimIndent()

fun externalReferralWithdrawalRequestBody(
  withdrawalReason: String = "PLACEMENT_COMPLETE",
  otherReason: String? = if (withdrawalReason == "ANOTHER_REASON") "Some other reason" else null,
  withdrawalNote: String? = null,
): String = """
{
  "withdrawalReason": "$withdrawalReason"${if (otherReason != null) {
  """,
  "otherReason": "$otherReason""""
} else {
  ""
}}${if (withdrawalNote != null) {
  """,
  "withdrawalNote": "$withdrawalNote""""
} else {
  ""
}}
}
""".trimIndent()

@Suppress("LongParameterList")
fun expectedGetExternalReferralResponseBody(
  id: UUID,
  caseId: UUID,
  crn: String,
  submissionDate: String = "2026-02-20",
  referenceNumber: String? = "REF-001",
  status: String = "SUBMITTED",
  createdBy: String,
  createdByUsername: String,
  createdAt: String,
  organisationName: String? = "Organisation name",
  website: String? = "https://www.charity.org",
  submissionNote: String? = null,
  email: String? = null,
  phoneNumber: String? = null,
  withdrawalReason: String? = null,
  otherReason: String? = null,
  withdrawalNote: String? = null,
): String = """{"data": ${expectedExternalReferralResponseBody(
  id = id,
  caseId = caseId,
  crn = crn,
  submissionDate = submissionDate,
  referenceNumber = referenceNumber,
  status = status,
  createdBy = createdBy,
  createdByUsername = createdByUsername,
  createdAt = createdAt,
  organisationName = organisationName,
  website = website,
  submissionNote = submissionNote,
  email = email,
  phoneNumber = phoneNumber,
  withdrawalReason = withdrawalReason,
  otherReason = otherReason,
  withdrawalNote = withdrawalNote,
)}}"""

fun expectedSearchExternalReferralResponseBody(
  referrals: List<String>,
): String = """{"data": [${referrals.joinToString(",")}]}"""
