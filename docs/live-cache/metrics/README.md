# Case refresh telemetry

This document explains the three Application Insights events that describe the live case cache:

- what each one records
- why it is recorded
- what it tells us in operation

## Events

| Event | When it is sent | Question it answers |
| --- | --- | --- |
| [`CaseRefreshRequestsReceived`](case-refresh-requests-received.md) | A live or bulk refresh is asked for | How much refresh work is arriving, and how urgent is it? |
| [`CaseRefreshRun`](case-refresh-run.md) | A worker run claims at least one request | Is the worker keeping up, and how long does a refresh take? |
| [`CaseRefreshHealth`](case-refresh-health.md) | Once an hour, all day | How fresh is the case data people are actually reading? |

They are custom events:

- numeric fields are measurements
  - they can be summed
  - they can be averaged
- the only dimension among these three events is `priority` on `CaseRefreshRequestsReceived`
  - `LIVE`
  - `BULK`

## Why these three exist

SAS keeps a local copy of each case so reads do not call upstream services every time. That copy is rebuilt when:

- something changes
- a case is created with incomplete upstream data
- a bulk refresh is requested

We can only trust that the cache is being kept up to date if three things stay true:

1. We can see demand arriving
   - urgent live work
   - background bulk work
2. We can see each worker run
   - how much it cleared
   - how long due work waited
   - how long a successful refresh took from the original request
3. We can see the outcome on the cases themselves
   - how many active cases were refreshed recently
   - how many have never been refreshed
   - how old the oldest refresh is

Queue depth and permanent failures are reported elsewhere:

- [`CaseRefreshQueueStats`](case-refresh-queue-stats.md)
- a daily Sentry alert from `CaseRefreshFailureMonitor`

These three events cover:

- the demand
- the run
- the freshness of the cache

## How a refresh request is processed

Live requests:

- come from domain events, such as tier, probation, accommodation, or allocation changes
- come from case creation that still needs a full refresh
- are always claimed before bulk work
- each live request is one case
- a later bulk request cannot downgrade a case that is already live

The worker:

- runs every second from 08:00 to 18:00 London, because upstream services can be offline overnight
- takes at most 10 due requests per run (`max-requests-per-run`)
- treats a request as due when
  - its next attempt time has passed
  - a previous claim has been stuck in processing for 10 minutes (`abandoned-claim-timeout`)
- retries failed attempts with backoff
  - starting at 1 minute
  - capped at 30 minutes
  - up to 3 attempts

A successful refresh:

- writes the case
- sets `last_refreshed_at`

That timestamp is what the hourly health event is built from.

## Metrics

Each event has its own page covering its fields, why we record it, and what it tells us:

- [CaseRefreshRequestsReceived](case-refresh-requests-received.md) — the demand signal: live and bulk refresh requests as they arrive
- [CaseRefreshRun](case-refresh-run.md) — the batch-level view of each worker run: throughput, queue wait, and failures
- [CaseRefreshHealth](case-refresh-health.md) — the hourly freshness snapshot of all active cases
