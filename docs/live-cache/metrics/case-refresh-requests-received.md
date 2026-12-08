# CaseRefreshRequestsReceived

Emitted from [`CaseRefreshRequestService.kt`](../../../mutation/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/mutation/application/service/CaseRefreshRequestService.kt#L148-L152).

Sent at the moment a refresh is accepted, once per live request and once per non-empty bulk submission.

| Field | Kind | Meaning |
| --- | --- | --- |
| `priority` | property | `LIVE` or `BULK` |
| `caseIds` | measurement | How many distinct cases that submission asked to refresh |

* For `LIVE` submissions, caseIds is always 1, so event count and caseIds total are the same.
* For `BULK` submissions, event count is the number of submissions, while caseIds total is the number of cases submitted. Duplicate case IDs within a single submission are counted once, and empty submissions generate no event.

## Why we record it

This is our demand signal. It's recorded before the worker runs, including overnight when the worker is stopped, allowing any morning backlog to be compared against the workload that arrived overnight.

It measures the request itself, even if the case is already queued. For example, a second LIVE event for the same case still records caseIds = 1. This helps us understand how often the system is being asked to refresh cases and determine whether a spike reflects genuine traffic or a bulk submission.

## What it tells us

* A rise in LIVE events reflects case-change activity, such as probation status changes, tier changes, accommodation updates, allocations, or new cases that need refreshing.
* Comparing hourly caseIds totals with the refreshed count from [CaseRefreshRun](./case-refresh-run.md) shows submitted demand alongside throughput, but does not establish queue growth because repeated requests for a case are coalesced. Use [CaseRefreshQueueStats](./case-refresh-queue-stats.md) to check backlog trends.
* LIVE demand recorded between 18:00 and 08:00 will typically wait until the worker starts, but the events are still recorded so overnight demand is visible the next morning.

[Back to telemetry overview](README.md)
