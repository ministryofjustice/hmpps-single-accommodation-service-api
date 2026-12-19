---
name: live-cache-telemetry-docs
description: Maintains the telemetry documentation for the Live Cache service under docs/live-cache. Use when asked to update, refresh, or generate Live Cache telemetry/metric documentation, document new CaseRefresh/cache-healing telemetry, or check for drift between Application Insights telemetry and the docs.
---

# Live Cache Telemetry Documentation Maintainer

Maintains `docs/live-cache/` so it stays an accurate, human-quality description of the
Live Cache service's telemetry. This skill **learns the existing documentation format and
preserves it** — it does not impose a new structure, and it patches/enhances rather than
regenerates.

Known documentation layout in this repo (confirm by reading, do not assume it is complete —
the README has previously moved location, so re-verify rather than trusting this diagram):

```
docs/live-cache/
└── metrics/
    ├── README.md                            # narrative overview + metric catalogue/index
    ├── case-refresh-requests-received.md
    ├── case-refresh-run.md
    ├── case-refresh-health.md
    ├── case-refresh-queue-stats.md
    └── ...
```

`README.md` lives in the same directory as the metric pages, so metric-page links back to it
are same-directory links (`README.md`), and `README.md`'s links to metric pages are also
same-directory links (e.g. `case-refresh-run.html.md`), not `./metrics/case-refresh-run.md`.

## Step 1 — Learn the current documentation format

Before writing anything:

1. Locate the overview doc for the service (search for `docs/live-cache/**/README.md`; do not
   assume it is at `docs/live-cache/README.md` — confirm its actual path first) and read it in
   full.
2. Read every metric file under `docs/live-cache/metrics/*.md` in full.
3. From these, reverse engineer and note (mentally, not as a new file):
   - Heading hierarchy (e.g. `# EventName` title, `## Fields`, `## Why we record it`, `## What it tells us`).
   - Whether fields are documented as a `| Field | Meaning |` table or a
     `| Field | Kind | Meaning |` table (both styles exist in this repo — match whichever
     the specific document, or the majority of sibling documents, already uses).
   - The source-code attribution line directly under the title, e.g.
     `Emitted from [\`ClassName.kt\`](relative/path/to/File.kt#L<start>-L<end>)`.
   - The closing navigation line, e.g. `[Back to telemetry overview](README.md)`. Resolve it
     relative to the file it appears in (see Step 3a) rather than assuming a fixed target.
   - Terminology already in use (e.g. "live" vs "bulk", "claimed", "due", "abandoned claim
     timeout") — reuse it verbatim rather than paraphrasing.
   - How the overview doc cross-links to metric pages (currently a narrative doc with a
     `## Metrics` section listing each event with a one-line description and relative link).
4. Treat this discovered format as the source of truth for every new or edited file. Only
   introduce a new structure if `docs/live-cache/` does not exist at all yet.

## Step 2 — Discover Live Cache telemetry in code

Search (primarily, but not exclusively) within `mutation/` and `infrastructure/` for telemetry
related to: `CaseEntity`, inbox processing, `CaseRefresh*`, refresh workers, healing/
synchronisation processes, queue processing, event consumers, scheduled jobs, cache rebuilds,
and cache consistency checks. Known starting points in this repo:

- `infrastructure/src/main/kotlin/.../infrastructure/telemetry/TelemetryService.kt` — the
  shared wrapper around Application Insights `TelemetryClient`; find all its call sites.
- `mutation/.../mutation/application/service/CaseRefreshRequestService.kt`
- `mutation/.../mutation/domain/processor/CaseRefreshWorker.kt`
- `mutation/.../mutation/domain/processor/CaseRefreshHealthMonitor.kt`
- `mutation/.../mutation/domain/processor/CaseRefreshQueueMonitor.kt`

Also grep the whole codebase for: `TelemetryClient`, `trackEvent`, `trackMetric`,
`MeterRegistry`, `Counter.builder`, `Gauge.builder`, `Timer.`, `DistributionSummary`, and any
custom `@Scheduled` jobs or SQS/event consumers that call into the above. For each telemetry
point found, capture:

- Metric/event name (exact string as emitted).
- Emitting class/function and file:line range (for the `Emitted from` link).
- Every field/property/dimension emitted, and whether each is a tag/dimension or a numeric
  measurement.
- Units where inferable (ms, seconds, counts).
- When/how often it fires (e.g. "once per run that claims at least one request", "hourly").
- What code behaviour the field actually represents — read the surrounding logic, not just
  the field name, to explain it accurately.

## Step 3 — Compare against existing docs and produce a plan

For every discovered metric/event, and every documented one, classify it:

- **Missing documentation** — telemetry exists in code with no corresponding `.md` file.
- **Documentation requires update** — doc exists but is missing fields, has stale field
  names/units/dimensions, or describes behaviour that no longer matches the code.
- **Potentially obsolete documentation** — doc describes a metric/event no longer emitted
  anywhere in code.

When reporting drift (e.g. in response to "check for documentation drift"), use exactly this
shape:

```
## Documentation Drift

### Missing Documentation
...

### Documentation Requires Update
...

### Potentially Obsolete Documentation
...
```

## Step 3a — Verify every link resolves

Before finishing any task that touches `docs/live-cache/`, check **every** markdown link in
every file under `docs/live-cache/` (not just the ones you edited — files move independently
of the metric content, so a healthy file can still contain a broken link):

- For each `[text](target)` link with a relative, non-`http(s)` target: resolve `target`
  relative to the directory of the file containing the link, and confirm a file actually
  exists at that resolved path (including the anchor-free part before any `#`).
- For `Emitted from` links specifically, also confirm the `#L<start>-L<end>` range still
  points at the `trackEvent`/`trackMetric` call it claims to document — code moves, so a
  link can resolve to the right file but the wrong lines.
- For closing navigation links (`[Back to telemetry overview](...)` or similar), confirm the
  target is the actual overview doc's current path and name, not a historical one (e.g. a
  stale `../telemetry.md` or `../README.md` left over from before the overview doc moved).
- Fix every broken link you find as part of the same change, even if it is unrelated to the
  specific metric you were asked to update — a dangling link is always a defect, never
  something to leave for later.
- If an "obviously correct" relative path cannot be verified to resolve (e.g. the target
  genuinely does not exist anywhere in the repo and it's unclear what it should point to),
  treat it as drift and ask the user rather than guessing a replacement.

## Step 4 — Write or patch documentation

**New metric/event, no existing doc:**
- Create `docs/live-cache/metrics/<kebab-case-name>.md` following the discovered format
  exactly (title, `Emitted from` link with line range, fields table in the prevailing style,
  "Why we record it", "What it tells us", closing nav line).
- Add it to the `README.md` catalogue/index in the same place similar entries live, using the
  same table/list style and without disturbing unrelated rows.
- Derive the "why" and "what it tells us" prose from actual implementation behaviour (retry
  logic, scheduling windows, partitioning invariants, etc.), not from the metric name alone.

**Existing doc, needs enhancing:**
- Never rewrite the file from scratch.
- Diff current content against current implementation; add only the missing rows/sentences,
  correct only the inaccurate ones, and leave everything else — including manually written
  notes and existing wording — untouched.
- Keep the edit as small as possible; prefer targeted insertions over moving or reordering
  existing sections.

**README maintenance:**
- Keep it additive: new metrics get a new row/bullet in the catalogue; do not restructure
  the overview, "why these exist", or narrative sections unless they are factually wrong.

## Hard rules

- Analyse → compare → patch → enhance. Never delete → regenerate → replace unless the user
  explicitly asks for a full rewrite.
- Preserve existing markdown style, heading levels, section ordering, and terminology.
- Preserve manually written notes and prose; minimise diffs and avoid touching unrelated
  content or reformatting files you are not changing.
- Every documented metric must state where in the code it is emitted from (class + file link
  with line numbers), kept up to date when code moves.
- Every markdown link under `docs/live-cache/` must resolve to a real file (see Step 3a); this
  must be re-verified on every change, not assumed from a previous pass, since the overview
  doc's location is not guaranteed to stay fixed.
- If something in the discovered format is itself inconsistent and the correct fix is
  genuinely ambiguous (for example, a link whose intended target cannot be determined), flag
  it as potential drift rather than silently inventing a new convention — ask the user how
  they want it resolved.
