# Copilot instructions for `hmpps-single-accommodation-service-api`

## What this repo is
- Kotlin/Spring Boot backend for the **Single Accommodation Service (SAS)** frontend.
- Multi-module Gradle repo with a root Spring Boot app plus `common`, `infrastructure`, `query`, and `mutation` modules.
- Runtime stack: **Java 25**, **Gradle 9.7.1 wrapper**, Spring Boot, JPA/PostgreSQL, Redis/Redisson, LocalStack SNS/SQS, Flyway, SpringDoc, Detekt, ktlint.
- Size/signals: ~450 Kotlin files across modules; read/write concerns are intentionally split.

## Trust these instructions first
Use this file as the default operating guide. Only search the repo when these instructions are incomplete or proved wrong.

## Scope discipline
- Do **not** refactor code in the same area while making a requested change.
- Do **not** get sidetracked by warnings, recommendations, or cleanup opportunities unless the task explicitly asks for them.
- Do **not** manually format or reformat code as part of unrelated changes; rely on running `./gradlew ktlintFormat --no-daemon` when formatting is needed.
- Focus solely on the task you were asked to do, and keep changes as small and targeted as possible.
- Do not document individual scripts in `README.md` unless explicitly asked.

## Commits, pushes and git state
- **Never commit or push anything unless the user explicitly asks you to.** Leave changes uncommitted in the working tree.
- Do not run commands that alter git state (`git stash`, `git reset`, `git checkout -- <file>`, `git rebase`, staging changes, etc.) without asking first.
- When asked to commit, the first line of the commit message must be 72 characters or fewer.

## Tooling safety
- Prefer the edit tool over regex/python rewrites of Kotlin files; regex edits have silently deleted neighbouring functions. Check `git diff` afterwards, and re-grep anchors after `ktlintFormat` since it reflows code.
- For focused integration tests in this repo, use the root task explicitly: `./gradlew :integrationTest --tests '...' --no-daemon`.
- Never use heredocs directly in `run_in_terminal`. Use a temporary file instead.
- Make Renovate configuration changes in `.github/renovate/cas-jvm.json` by default; the root `renovate.json` extends this preset.

## Avoid duplication
- Avoid introducing duplicated code when making changes; prefer existing helpers, fixtures, builders, and shared utilities where appropriate.
- In reviews, call out meaningful duplication and suggest consolidation, especially repeated test data setup, fixture construction, or repeated mapping logic.
- Keep any deduplication work scoped to the task at hand unless the request explicitly asks for broader cleanup.

## Fast repo map
- `src/main/kotlin/.../SingleAccommodationServiceApi.kt` — main entrypoint.
- `src/main/kotlin/.../api/controller/` — REST controllers.
- `src/main/resources/application.yml` — main app config.
- `src/main/resources/application-local.yml` — local profile.
- `src/test/resources/application-test.yml` — test profile; integration tests expect Postgres on `localhost:5434`, Redis on `6381`, LocalStack on `4566`.
- `common/` — shared DTOs, exceptions, test fixtures.
- `infrastructure/` — DB entities/repositories, Flyway migrations, external clients, security, caching, aggregator, app infrastructure config.
- `query/` — read-side services/orchestration/eligibility rules.
- `mutation/` — write-side application services, aggregates, inbox/outbox/event processing.
- `tech-docs/source/` — Middleman documentation, including ADRs, eligibility rules, and technical references.
- `scripts/` — Flyway helpers and Cloud Platform DB/Redis tunnel scripts.
- `helm_deploy/` — Helm chart values used by deployment workflows.

## Architecture facts that reduce bad edits
- Follow the established read path: **Controller -> Query/Application Service -> Orchestration Service -> `AggregatorService` / persistence**.
- Upstream HTTP aggregation lives in `infrastructure/.../aggregator/AggregatorService.kt`; prefer using existing caching/orchestration services rather than adding direct client calls in controllers.
- Write flows live in `mutation/` and usually go **Controller -> Mutation application service -> aggregate/repository -> inbox/outbox or event handlers**; avoid letting controllers reach straight into persistence.
- Dependency rules are enforced at build time via the Gradle project graph; violations typically surface as compile errors rather than failing tests:
  - the main app (`src/`) depends on `common`, `infrastructure`, `query`, and `mutation`
  - `query` depends on `common` + `infrastructure` only
  - `mutation` depends on `common` + `infrastructure` only
  - `infrastructure` depends on `common` only
  - `query` and `mutation` MUST NOT depend on each other
  - shared code belongs in `common` or `infrastructure`
- Controllers live in the app (`src/main/.../api/controller`) and delegate to query services for reads and/or mutation application services for writes.
- Persistence and migrations live under `infrastructure/src/main/resources/db/migration` and filenames are validated by `scripts/validate_flyway_filenames.sh` (`VNNNN__description.sql`).
- Kotlin formatting uses `.editorconfig`: **2-space indent** for `.kt`/`.kts`.

## Documentation maintenance
- For every code, configuration, migration, or operational change, check the relevant documentation under `tech-docs/source/` and other affected repository docs. Update it when behaviour, contracts, configuration, procedures, or architecture change; don't make unrelated edits when no update is needed.
- For documentation changes, cross-check claims, examples, links, defaults, and commands against the current implementation, configuration, tests, and scripts as appropriate. Do not infer behaviour from existing prose alone; flag anything that cannot be verified.
- The site uses the GOV.UK Tech Docs Middleman template. Edit `tech-docs/source/`, not the generated `tech-docs/build/`. Follow the existing `.html.md.erb` front matter, Markdown, HTML, and ERB conventions; published page links normally use `.html`, not the source extension. Use the existing `github_file_url` helper for links to repository files.
- Check navigation and links, including rendered targets and anchors, when adding or moving pages. Run `bundle exec middleman build` from `tech-docs/` for site changes when the Ruby dependencies are available; review the rendered output for changed pages and links. See `tech-docs/README.md` for setup and preview instructions.
- Eligibility graph pages are generated from the rules and explanations: update their inputs and regenerate them rather than editing generated graph output manually. For Live Cache telemetry documentation, follow the `live-cache-telemetry-docs` skill.

## Development standards
- Write clean, idiomatic Kotlin; prefer immutable data structures.
- Use data classes, sealed classes, extension functions, null safety, value classes, and coroutines where appropriate.
- Follow Spring Boot best practices; constructor injection by default (field injection acceptable in test-only contexts matching existing patterns).
- Keep business logic out of controllers; respect the layered flow above.
- Prefer configuration properties over scattered `@Value` usage, though `@Value` with defaults matches existing patterns when already established (for example, `@param:Value("${case-list.page-size:100}")`).
- Use Jakarta Bean Validation on controllers.
- Use global exception handling with `@ControllerAdvice` / `@RestControllerAdvice`.
- Use SLF4J logging via `LoggerFactory.getLogger(javaClass)`.
- Document a property with a KDoc on the property itself, including primary-constructor `val`s, rather than in the class-level KDoc.
- Prefer profile-based config for `local` and `test`.
- Avoid `@Suppress` where possible; fix the detekt finding instead.

## Testing
- Unit tests are plain JVM tests: use JUnit 5, AssertJ, and MockK with factories/builders; avoid loading Spring unless a test explicitly needs it.
- Do not create unit tests for controllers; prefer focused integration tests for controller behavior, auth/role checks, and response payloads. Unit tests are only appropriate for lower-level service/query logic, not Spring MVC controllers.
- Integration tests use the real Spring context and `IntegrationTestBase`, plus Postgres/Redis/LocalStack from `docker compose`.
- Keep tests deterministic and package-aligned with the code under test; prefer focused tests while iterating and the full suite before handoff for broad changes.
- For HTTP endpoints, cover the expected auth, happy path, validation/error path, and side effects/persistence changes.
- This repository uses consumer-side Pact tests for upstream API contracts. When changing an upstream client, its request/response models, or serialization, review and update any affected Pact tests (for example, `infrastructure/src/test/.../*PactTest.kt`) and run `./gradlew pactTest`.

- Do not write tests that assert a field is "ignored"; test the behaviour that matters.
- When a rule or updater consumes a precomputed value (for example `Cas1ApplicationDomainData.currentOutcome`), set that value directly in the test via the factory (`buildCas1ApplicationDomainData(application, currentOutcome)`, where `currentOutcome` is required and may be `null`), rather than deriving it through upstream model fields. Don't keep duplicate tests with different setup; rename existing tests instead.
- New upstream endpoints need a cache key in `ApiCallKeys` (named `GET_CAS_1_...`, with matching camelCase value), the 404-exclusion list if 204/404 means "none", and an entry in `RedissonCacheConfig`; integration tests need stubs in `ApprovedPremisesStubs` and `WiremockStubber`.

### CPR Pact maintenance
- Keep the logical providers separate: `hmpps-person-record` for HTTP and `hmpps-person-record-events` for asynchronous messages. Separate test classes or output directories do not separate consumer/provider pairs in Pact Broker.
- Keep event-specific payloads and assertions in `CorePersonRecordEventPactTest` explicit, with shared helpers limited to common setup. Pass messages through the real SQS listener using an SNS envelope and mock inbox persistence.
- Require only fields consumed by SAS handlers. Merged records use `fromCRN`; the other covered CPR events use `CRN`. Address events require `additionalInformation.cprAddressId`, not `deliusAddressId`. Do not require a detail URL for deletion handling.
- Match event types, version and identifier types exactly; use type/regex/UUID matchers for variable values and allow additional identifiers in any order.
- Coordinate new event contracts with CPR's event verifier: its provider name must match, `@PactVerifyProvider` descriptions must match interaction descriptions, and `@State` callbacks must match `CPR publishes a <eventType> event`.
- The existing `pactPublish` configuration publishes both contracts using `APP_VERSION` and `GITHUB_BRANCH`; no separate publishing job is needed. If local generated contracts contain stale interactions, regenerate with `./gradlew :infrastructure:clean :infrastructure:pactTest`.

## Eligibility rules engine (decision trees)
- Trees are wired in `query/.../eligibility/domain/trees/*EligibilityTreeProvider.kt`; rules in `domain/rules/`, rulesets in `domain/rulesets/`, context updaters in `domain/contextupdaters/`. A rule can be shared across trees (for example `Cas1ApplicationInflightRule` and `Cas3ApplicationInflightRule` are also used by the PA tree via `NoActiveCas1OrCas3ApplicationsRuleSet`); grep for usages before changing a rule's status list.
- Naming: a **rule** is named after what makes it FAIL (`description = "FAIL if …"`); a **ruleset** is named after what PASSES it (`name = "PASS if …"`). Keep file names, descriptions and test names consistent with this when renaming.
- An **outcome** node ends evaluation; a **context updater** sets a provisional status and evaluation continues through the eligibility and timing checks. Moving a status from a context updater to an outcome (or vice versa) changes which scenarios are eligibility/timing checked.
- When a tree, rule or ruleset changes, update all of these together:
  1. Rule/ruleset unit tests under `query/src/test/.../unit/eligibility/domain/` (rename test classes when the rule is renamed; move statuses between pass/fail parameter lists).
  2. Scenario CSVs in `query/src/test/resources/<tree>-application-scenarios.csv` and `<tree>-eligibility-scenarios.csv`, run by `EligibilityScenarios<Tree>Test`. Update `expected…Status`, the URL column (empty unless the status has a link) and the description ending ("Expect …") where present. Follow the CSV fixture editing rules below.
  3. `EligibilityRulesGraphGenerationTest` — asserts node titles (for example outcome "Not submitted" vs context updater "Set current status to 'Not submitted'").
  4. `EligibilityTransformer` / `EligibilityTransformerTest` if application selection or links change.
  5. Integration expectations in `src/test/.../GetEligibilityResponses.kt` if failure reasons or statuses change.
  6. Tree explanation docs in `tech-docs/source/eligibility-rules/treeexplanations/<tree>-tree-explanation.md`: check stage tables, "Why" bullets, the "Stage N is reached only with…" list, the status summary (including "previous N" counts), the scenario CSV links and the input values table (update it when a scenario adds a new value). Set `Date:` to today. Check other trees' docs that share changed rules (for example PA).
  7. Regenerate `tech-docs/source/eligibility-rules/static-rules-graph.html.md.erb` and `interactive-rules-graph.html` (the interactive graph embeds the explanations): `./gradlew :query:generateEligibilityRulesGraphs --no-daemon`. Review the generated diff.
- To diagnose scenario failures, read `query/build/test-results/unitTest/*.xml` (parse with Python `xml.etree`) and group failures by expected → actual status before editing CSVs; explain proposed CSV changes in a table before making them.
- Focused runs: `./gradlew :query:unitTest --tests '*EligibilityScenariosCas1Test*' --no-daemon -q`; then `./gradlew :query:ktlintFormat :query:detekt --no-daemon` (detekt `MaxLineLength` applies to test files too — wrap long backtick test-name signatures by putting parameters on their own lines).
- Cross-tree dependency: the PPC tree consults CAS1 through `Cas1StatusNotUpcomingOrStartableRule`, which evaluates `Cas1EligibilityTreeProvider.treeIgnoringPpc()` (the CAS1 tree with its PPC stage skipped, built by the same `build(applyPpcChecks)` wiring; it is not in the graph). The full CAS1 tree returns `CAS1_HIDE` when PPC answers are missing, so changes to CAS1 statuses or the startable paths can change PPC results; rerun `EligibilityScenariosPpcTest` too. The PPC-free tree must never return `HIDE` (the rule throws).
- Scenario tests that depend on another tree let Spring build the tree under test and replace the dependency with `@TestBean(enforceOverride = true)` plus a static MockK factory; `clearMocks` and re-stub per scenario. Use real trees end to end in a separate focused test.
- Matrix CSVs (for example `ppc-eligibility-scenarios.csv`) are guarded by a coverage assertion in the test (`ensureScenariosExistFor…`); when adding a status or answer combination, add rows for every combination, renumber `testCaseId`s and explain in the description any row that cannot occur in reality.
- Factory gotchas: `ServiceResultV2` requires `actionStartDate` if and only if the status is upcoming; a CAS3 `IN_PROGRESS` application must have a null `submittedApplication`; `buildRoshLevel` defaults to `VERY_HIGH`.

## Subject Access Requests
- SAR functionality is part of this repo: the service aggregates data into a single SAR response and HTML report.
- The main SAR template is `src/main/resources/sar/template_hmpps-single-accommodation-service-api.mustache`.
- SAR compliance tests and fixture generation live under `src/test/kotlin/.../integration/sar/` with expected fixtures in `src/test/resources/sar/` and SAR test config in `src/test/resources/application-test-sar.yml`.
- SAR documentation (including the change control process) is `tech-docs/source/technical-reference/subject-access-request.html.md.erb`; follow it when changing SAR data retrieval, the template, entities, or Flyway migrations.
- To regenerate the SAR API/report/render-result fixtures, run `./gradlew updateSarFixtures --no-daemon` and review the diff.
- When Flyway migrations or JPA entities change, `SarMiscTest` (Flyway/JPA schema tests) will fail; after considering whether the SAR template needs updating, run `./gradlew updateSarSchemaTrackers --no-daemon`.
- To produce a sample PDF report for SAR change control, run `./gradlew generateSarPdf --no-daemon`.


```
hmpps-single-accommodation-service-api/
├── src/                 # Main Spring Boot app: bootstrap, config, health, REST controllers (api/controller)
├── common/              # Shared DTOs, exceptions, small helpers (+ testFixtures: DTO factories)
├── infrastructure/      # JPA entities, repositories & persistence services, upstream API clients +
│                        #   caching services, AggregatorService, security, audit, sentry, config,
│                        #   Flyway migrations, messaging (SQS listener → inbox, outbox publisher),
│                        #   accommodation helpers (+ testFixtures: entity/client factories)
├── query/               # READ side: query services, *OrchestrationService, *OrchestrationDto,
│                        #   the eligibility rules engine (engine + rule domains + graph generator)
└── mutation/            # WRITE side: DDD-lite aggregates, application services, mappers,
                         #   inbox event dispatcher + handlers, admin/bulk jobs
```


## Validated toolchain and environment
Validated on macOS on **2026-10-12** with:
- `java -version` → Temurin/OpenJDK **25.0.1 LTS**
- `./gradlew --version` → **Gradle 9.7.1**
- `docker compose version` → **v5.0.0-desktop.1**

## Bootstrap / local dependencies
Always start Docker services before **integration tests** or **local app runs**:
```bash
# run from the repository root
docker compose up -d
```
Validated services/ports from `docker-compose.yml`:
- Postgres `localhost:5434`
- Redis `localhost:6381`
- LocalStack `localhost:4566`

To stop them:
```bash
docker compose down
```

## Validated command order
### 1) Kotlin validation / compile / lint without tests
Matches CI `kotlin_validate` job:
```bash
./gradlew clean check -x test --no-daemon
```
Validated: **success**, ~30s from clean state.

### 2) Lint / static analysis
README command works:
```bash
./gradlew ktlintFormat detekt --no-daemon
```
Validated: **success**, ~14s.

### 3) Unit tests
Matches CI `unit_test` job:
```bash
./gradlew unitTest --no-daemon
```
Validated: **success**, ~55s.

### 4) Integration tests
Matches CI `integration_test` job; requires Docker dependencies first:
```bash
docker compose up -d
./gradlew integrationTest --no-daemon
```
Validated: **success**, ~4m26s, 387 tests / 1 skipped.

### 5) Focused integration tests
When running focused root integration tests, **target the root task explicitly**:
```bash
./gradlew :integrationTest --tests 'uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.integration.health.HealthCheckIT' --no-daemon
```
Validated: **success**, ~31s.

Do **not** use unqualified `integrationTest --tests ...` for a focused run. This repo registers `integrationTest` in the root and each subproject, and the subproject tasks fail with `No tests found for given includes`.

## Faster local verification
- Choose tests based on **what behavior changed**, not how many files changed. Run the smallest relevant unit tests for isolated logic. Run focused integration tests when behavior depends on Spring wiring, HTTP endpoints, or infrastructure, even for a one-file change.
- Batch affected integration test classes into **one Gradle invocation**, with one `--tests` flag per class. For example:
```bash
./gradlew :integrationTest --no-daemon \
  --tests '*HealthCheckIT' \
  --tests '*InfoIT'
```
- Start Docker Compose dependencies before the first integration run and leave them running between iterations. Avoid `clean` during focused runs so Gradle can reuse compiled outputs.
- Do not parallelize root integration tests against the same services: tests reset shared WireMock state and truncate database tables.
- Run the full suite before handoff for broad or cross-cutting changes, including shared dependency/config changes, persistence changes, migrations, or messaging/event-flow changes.

## Running the app locally
Validated startup path:
```bash
docker compose up -d
./gradlew bootRun --args='--spring.profiles.active=local --server.port=8085' --no-daemon
```
This started successfully in ~9s on port `8085`.

Notes:
- `8080` may already be in use; one validated startup failed only because port `8080` was occupied.
- README also documents fetching DEV secrets via `kubectl` for real local auth/upstream usage. If local startup or authenticated flows fail, follow `README.md` for those env vars.

## Known failure modes and workarounds
- Running integration tests without Docker deps fails fast during Flyway startup with `Connection to localhost:5434 refused`.
- `bootRun` on the default port can fail with `Port 8080 was already in use`; override `server.port`.
- `compileKotlin` installs a Git pre-push hook via the `copyGitHooks` task; this is expected.
- Build output currently contains non-failing warnings from Java 25 / Netty / deprecated APIs; these did **not** block validated commands.

## CI / pre-checkin checks to mirror locally
Workflows in `.github/workflows/` run:
- `pipeline.yml`
  - Helm lint
  - `./gradlew check -x test`
  - `./gradlew unitTest`
  - `./gradlew integrationTest`
  - Docker build, then deploys
- security scans: OWASP, Snyk, CodeQL Actions, Veracode
- `generate-sas-ui-types.yml` triggers SAS UI type generation after dev deploy

Use the focused checks above for narrow changes. When the scope calls for full local validation, mirror CI with:
```bash
./gradlew clean check -x test --no-daemon
./gradlew unitTest --no-daemon
docker compose up -d
./gradlew integrationTest --no-daemon
```

## Useful repo-specific docs and scripts
- `README.md` — local run/test basics and architecture notes.
- `tech-docs/source/technical-reference/subject-access-request.html.md.erb` — SAR overview, change control, and Gradle tasks for fixture/schema updates.
- `tech-docs/source/technical-reference/inbox-event-dispatcher.html.md.erb` and `alerting.html.md.erb` — event processing/monitoring behavior.
- `tech-docs/source/tools/remote-db-tunnel.html.md.erb`, `tech-docs/source/tools/remote-redis-tunnel.html.md.erb` — remote environment access.
- `scripts/create_flyway_migration.sh` — safest way to create the next Flyway file.

## Root files worth knowing
`build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `docker-compose.yml`, `Dockerfile`, `detekt/detekt.yml`, `.editorconfig`, `.pre-commit-config.yaml`, `README.md`, `sonar-project.properties`, `.github/workflows/*`.

## CSV fixture editing rules
- Treat CSV fixture files as plain data files, not as JSON or Kotlin strings.
- Preserve the exact column order and row count when editing CSV fixtures.
- For multi-value `expectedFailureReasons`, keep the whole list in a single CSV field and wrap it in double quotes, for example: `"IN_COMMUNITY, INVALID_TIER"`.
- Do not introduce escaped triple quotes such as `"""IN_COMMUNITY, INVALID_TIER"""`; that is a CSV-escaping artifact, not the intended file value.
- Only update rows that match the explicit condition in the request; do not modify unrelated rows.
- After editing, read the affected rows back to confirm the actual file content matches the requested CSV representation.