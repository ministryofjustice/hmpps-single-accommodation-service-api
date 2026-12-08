# CaseRefreshQueueStats

Emitted from [`CaseRefreshQueueMonitor.kt`](../../../mutation/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/mutation/domain/processor/CaseRefreshQueueMonitor.kt#L50-L65).

Sent every minute, all day, so the overnight backlog is visible. One event is sent per `priority` (`LIVE` and `BULK`), so every run produces two events.

## Fields

| Field | Meaning |
|---------|---------|
| `priority` | Dimension: `LIVE` or `BULK`. Which queue this event describes. |
| `workerScheduleActive` | Dimension: `true` if the worker's cron schedule is due to run right now, `false` overnight when the worker is stopped. |
| `pendingDue` | Requests whose `next_attempt_at` has already passed and are waiting to be claimed. |
| `pendingWaitingRetry` | Requests waiting for a future retry attempt (`next_attempt_at` is still in the future). |
| `processing` | Requests currently claimed and being processed by a worker run. |
| `processingAbandoned` | Of those `processing`, requests claimed longer ago than the abandoned-claim timeout and due to be reclaimed. |
| `failed` | Requests that have permanently failed, across all failure categories. |
| `oldestDueWaitSeconds` | How long the oldest due request has been waiting since it became due. `0` when nothing is due. |
| `oldestDueAgeSeconds` | How long ago the oldest due request was originally requested. `0` when nothing is due. |
| `failedCorePersonRecordNotFound` | Permanently failed requests because the underlying person record could not be found. |
| `failedCurrentTierNotFound` | Permanently failed requests because the case's current tier could not be found. |
| `failedUpstreamClientError` | Permanently failed requests because an upstream service returned a client error. |
| `failedUpstreamServerError` | Permanently failed requests because an upstream service returned a server error. |
| `failedUpstreamTimeout` | Permanently failed requests because an upstream service call timed out. |
| `failedUpstreamUnexpectedError` | Permanently failed requests because of an unexpected upstream error. |
| `failedUnexpectedError` | Permanently failed requests because of an unexpected processing error. |

The per-category `failed*` fields always add up to `failed`.

## Why we record it

[CaseRefreshRun](./case-refresh-run.md) only reports on requests claimed during a run, so it cannot show what is sitting unclaimed in the queue, and [CaseRefreshRequestsReceived](./case-refresh-requests-received.md) only shows demand as it arrives. This event fills that gap: a per-minute snapshot of queue depth, by priority, so backlog can be seen building up even when no worker run has happened yet (for example, overnight).

`workerScheduleActive` is recorded alongside the queue depth so a growing `pendingDue` count can be read correctly — expected overnight when the worker is not scheduled, or a sign of a problem if it happens while the worker's schedule is active.

## What it tells us

- **Overnight backlog**: `pendingDue` rising while `workerScheduleActive = false` is expected; it should fall quickly once the worker schedule becomes active again.
- **Worker struggling to keep up**: `pendingDue` rising while `workerScheduleActive = true` means the worker is not claiming requests fast enough to keep up with demand.
- **Stuck workers**: a non-zero `processingAbandoned` means claimed requests have been stuck in `PROCESSING` beyond the abandoned-claim timeout and are waiting to be reclaimed.
- **Backlog age**: `oldestDueWaitSeconds` and `oldestDueAgeSeconds` show how stale the oldest unclaimed request is, independent of queue depth.
- **Permanent failures**: `failed` and the per-category `failed*` fields show which kind of upstream or processing error is responsible for cases that will no longer be retried automatically. These are also surfaced as a daily Sentry alert from `CaseRefreshFailureMonitor`.
- **Priority split**: comparing the `LIVE` and `BULK` series shows whether backlog or failures are concentrated in urgent live work or background bulk work.

[Back to telemetry overview](README.md)
