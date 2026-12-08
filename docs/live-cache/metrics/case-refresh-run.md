# CaseRefreshRun

Emitted from [`CaseRefreshWorker.kt`](../../../mutation/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/mutation/domain/processor/CaseRefreshWorker.kt#L128-L147).

Sent once at the end of a worker run that claimed at least one request. Runs that find nothing due are not sent. Every metric on the event relates to that single batch.

## Fields

| Field | Meaning |
|---------|---------|
| `claimed` | Requests taken from the queue in this run, up to `maxRequestsPerRun`. |
| `claimedLive` | Claimed requests processed as live priority. |
| `claimedBulk` | Claimed requests processed as bulk priority. |
| `refreshed` | Cases successfully refreshed and saved. |
| `failed` | Refresh attempts that failed and will be retried, or eventually marked permanently failed. |
| `caseNotFound` | Requests dropped because the case was archived, deleted, or the underlying person record was not found. |
| `staleClaim` | Claims ignored because the worker no longer owns the request, for example after abandoned work was reclaimed or the request disappeared. |
| `reclaimedAbandoned` | Requests reclaimed after being left in `PROCESSING` beyond the 10‑minute abandoned claim timeout. |
| `durationMs` | Total run time from claim to completion of the final case in the batch. |
| `maxRequestsPerRun` | Batch size limit in force for this run. |
| `fullRun` | `1` if the run reached the batch limit; otherwise `0`. |
| `maxQueueWaitSeconds` | Longest time a due request waited before being claimed. |
| `avgQueueWaitSeconds` | Average queue wait time for claimed requests. |
| `maxEndToEndSeconds` | Longest successful refresh time from original request to save. |
| `avgEndToEndSeconds` | Average successful refresh time from original request to save. |

`refreshed`, `failed`, `caseNotFound`, and `staleClaim` partition `claimed`. Their totals always add up to `claimed`.

## Why we record it

This event provides a batch-level view of worker activity that can be charted in Application Insights. Unlike pod logs, it allows throughput, queue health, worker saturation, success rates, and processing delays to be measured over time and compared against incoming demand.

## What it tells us

- **Throughput**: `refreshed` shows how many cases were successfully updated. Compare it with `caseIds` from [CaseRefreshRequestsReceived](./case-refresh-requests-received.md) to see whether incoming demand is being cleared.
- **Worker saturation**: sustained `fullRun = 1` means the worker is consistently reaching its batch limit and due work is likely waiting in the queue.
- **Demand mix**: `claimedLive` and `claimedBulk` show whether the worker is spending its time handling live case changes or bulk refreshes.
- **Queue pressure**: rising `maxQueueWaitSeconds` or `avgQueueWaitSeconds` means requests are sitting due before they can be claimed.
- **User-visible delay**: `maxEndToEndSeconds` and `avgEndToEndSeconds` show how long successful refreshes take from the original request to the cache being updated.
- **Slow processing**: increasing `durationMs`, especially alongside `fullRun = 1`, suggests upstream dependencies are slowing the worker and reducing throughput.
- **Failures**: rising `failed` counts indicate upstream errors, processing exceptions, or other refresh problems.
- **Abandoned work**: non-zero `reclaimedAbandoned` values indicate previously claimed work had to be recovered because a worker stopped or exceeded the abandoned-claim timeout.
- **Repeated requests**: `staleClaim` indicates a newer refresh request superseded one already being processed.
- **Missing cases**: `caseNotFound` shows requests that could not complete because the case or person record no longer existed.

Taken together, these metrics show whether the worker is keeping up with demand, where time is being spent, and whether backlog growth is being driven by volume, slow processing, or failures.

[Back to telemetry overview](README.md)
