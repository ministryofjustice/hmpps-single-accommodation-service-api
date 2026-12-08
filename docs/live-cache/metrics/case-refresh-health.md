# CaseRefreshHealth

Emitted from [`CaseRefreshHealthMonitor.kt`](../../../mutation/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/mutation/domain/processor/CaseRefreshHealthMonitor.kt#L32-L42).

Sent hourly, all day, including overnight. One pod publishes it. Each event is a snapshot of all active (`archived = false`) cases and the age of their most recent successful refresh.

## Fields

| Field | Meaning |
|---------|---------|
| `cases` | Total active cases. The denominator for all freshness measures. |
| `neverRefreshed` | Active cases with no `last_refreshed_at`. |
| `refreshedWithin1Day` | Active cases refreshed within the last 24 hours. |
| `refreshed1To7DaysAgo` | Active cases refreshed between 1 and 7 days ago. |
| `refreshedOver7DaysAgo` | Active cases refreshed more than 7 days ago. |
| `oldestRefreshAgeSeconds` | Age of the oldest refresh timestamp among cases that have been refreshed. |

The freshness buckets always add up to `cases`:

`neverRefreshed + refreshedWithin1Day + refreshed1To7DaysAgo + refreshedOver7DaysAgo = cases`

## Why we record it

This event measures the freshness of the cache itself, not the worker queue. A worker can be processing requests successfully while much of the case population remains old or untouched. By recording the age distribution of all active cases, we can see whether refreshes are actually reaching the wider caseload.

An hourly snapshot is sufficient because freshness changes over hours and days rather than seconds or minutes.

## What it tells us

- **Overall cache freshness** is shown by the distribution across the four refresh-age buckets.
- **Cases that have never been refreshed** are shown by `neverRefreshed`. Rising values suggest new or incomplete cases are arriving faster than successful refreshes are being applied.
- **Recently updated cases** are shown by `refreshedWithin1Day`. This bucket should grow when live demand or bulk loads are successfully updating cases.
- **Ageing cache data** is shown by `refreshedOver7DaysAgo` and `oldestRefreshAgeSeconds`. Growth in both indicates an increasing proportion of old case data.
- **Backlog recovery** can be seen when `neverRefreshed` falls while `refreshedWithin1Day` rises, particularly following periods where bulk refreshes have been running.
- **Refresh coverage** can be explored by comparing freshness trends with [CaseRefreshRun](./case-refresh-run.md) and [CaseRefreshRequestsReceived](./case-refresh-requests-received.md). Unchanged buckets alone do not establish a coverage gap: refreshes within the same bucket, or refreshes offset by other cases ageing, can leave the distribution unchanged.

Taken together, these metrics show whether active cases are being kept up to date over time, regardless of how healthy the queue or worker throughput appears.

[Back to telemetry overview](README.md)
