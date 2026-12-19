---
name: live-cache-telemetry-docs
description: Maintains the Live Cache telemetry documentation in the Middleman site under tech-docs/source/technical-reference. Use when asked to update, refresh, or generate Live Cache telemetry/metric documentation, document new CaseRefresh/cache-healing telemetry, or check for drift between Application Insights telemetry and the docs.
---

# Live Cache Telemetry Documentation Maintainer

Maintains the Live Cache telemetry pages under `tech-docs/source/technical-reference/` so they stay an accurate, human-quality description of the
Live Cache service's telemetry. This skill **learns the existing documentation format and
preserves it** — it does not impose a new structure, and it patches/enhances rather than
regenerates.

Known documentation layout in this repo (confirm by reading; do not assume it is complete):

```
tech-docs/source/technical-reference/
├── live-cache-metrics.html.md.erb           # narrative overview + event catalogue
└── live-cache-metrics/
    ├── case-refresh-requests-received.html.md.erb
    ├── case-refresh-run.html.md.erb
    ├── case-refresh-health.html.md.erb
    ├── case-refresh-queue-stats.html.md.erb
    └── ...
```

These are Middleman source files: the published overview is `live-cache-metrics.html` and
metric pages are in `live-cache-metrics/` with `.html` extensions. Follow existing front
matter and links, including `github_file_url` ERB for repository source links; do not edit
generated files in `tech-docs/build/`.

## Step 1 — Learn the current documentation format

Before writing anything:

1. Locate and read the overview doc, currently
   `tech-docs/source/technical-reference/live-cache-metrics.html.md.erb`, in full.
2. Read every metric page under
   `tech-docs/source/technical-reference/live-cache-metrics/*.html.md.erb` in full.
3. From these, reverse engineer and note (mentally, not as a new file):
   - Heading hierarchy (e.g. `# EventName` title, `## Fields`, `## Why we record it`, `## What it tells us`).
   - Whether fields are documented as a `| Field | Meaning |` table or a
     `| Field | Kind | Meaning |` table (both styles exist in this repo — match whichever
     the specific document, or the majority of sibling documents, already uses).
   - The source-code attribution line directly under the title, using `github_file_url` and
     a line range identifying the emission.
   - The closing navigation line, e.g. `[Back to telemetry overview](../live-cache-metrics.html)`.
     Resolve it as a published URL (see Step 3a) rather than assuming a fixed target.
   - Terminology already in use (e.g. "live" vs "bulk", "claimed", "due", "abandoned claim
     timeout") — reuse it verbatim rather than paraphrasing.
   - How the overview doc cross-links to metric pages (currently a narrative doc with a
     `## Metrics` section listing each event with a one-line description and relative link).
4. Treat this discovered format as the source of truth for every new or edited file. Only
   introduce a new structure if the telemetry documentation does not exist at all yet.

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

- **Missing documentation** — telemetry exists in code with no corresponding metric page.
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

Before finishing any task that touches the telemetry pages, check **every** Markdown link in
the overview and metric pages (not just the ones you edited — files move independently of
the metric content, so a healthy file can still contain a broken link):

- Build the site with `bundle exec middleman build` from `tech-docs/` when dependencies are
  available. Resolve relative links against the rendered page URL and check the corresponding
  output in `tech-docs/build/`, including any anchors. Published `.html` links normally map
  to `.html.md.erb` source files, not files with the literal link target in `source/`.
- For `github_file_url` links, check the referenced repository file and confirm any
  `#L<start>-L<end>` range still points at the relevant emission or its surrounding logic.
  Check other repository links against their actual targets as well.
- For closing navigation links (`[Back to telemetry overview](...)` or similar), confirm the
  rendered target is the actual overview page, not a historical Markdown path.
- If the build cannot run, inspect the source mappings and anchors where possible and report
  that rendered-link verification was not completed; do not treat an unbuilt page as verified.
- Fix every broken link you find as part of the same change, even if it is unrelated to the
  specific metric you were asked to update — a dangling link is always a defect, never
  something to leave for later.
- If an "obviously correct" relative path cannot be verified to resolve (e.g. the target
  genuinely does not exist anywhere in the repo and it's unclear what it should point to),
  treat it as drift and ask the user rather than guessing a replacement.

## Step 4 — Write or patch documentation

**New metric/event, no existing doc:**
- Create `tech-docs/source/technical-reference/live-cache-metrics/<kebab-case-name>.html.md.erb`
  following the discovered format (front matter, title, `Emitted from` link with line range,
  fields table, "Why we record it", "What it tells us", closing nav line).
- Add it to the overview's relevant catalogue/index sections in the same place similar entries
  live, using the same table/list style and without disturbing unrelated rows.
- Derive the "why" and "what it tells us" prose from actual implementation behaviour (retry
  logic, scheduling windows, partitioning invariants, etc.), not from the metric name alone.

**Existing doc, needs enhancing:**
- Never rewrite the file from scratch.
- Diff current content against current implementation; add only the missing rows/sentences,
  correct only the inaccurate ones, and leave everything else — including manually written
  notes and existing wording — untouched.
- Keep the edit as small as possible; prefer targeted insertions over moving or reordering
  existing sections.

**Overview maintenance:**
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
- Every link in the telemetry overview and metric pages must resolve to the intended rendered
  page, anchor, or repository source (see Step 3a); re-verify on every change.
- If something in the discovered format is itself inconsistent and the correct fix is
  genuinely ambiguous (for example, a link whose intended target cannot be determined), flag
  it as potential drift rather than silently inventing a new convention — ask the user how
  they want it resolved.
