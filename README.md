# Single Accommodation Service (SAS) API

This is the backend for the Single Accommodation Service (SAS) FE

## Run application locally

1. We need `redis` for cacheing - so you will need to run a local docker infrastructure

```shell
docker compose up -d
```

2. Decode the hmpps-single-accommodation-service-api secrets from the DEV namespace from `k8s` by running the following
   command:

``` bash
kubectl get secrets hmpps-single-accommodation-service-api --namespace hmpps-community-accommodation-dev -o json | jq ".data | map_values(@base64d)"
```

See `Infrastructure` section below for more information on running `kubectl`.

3. Start application locally in `IntelliJ IDEA`:
    - Create a `Run Configuration` by running  `SingleAccommodationServiceApi`
        - This will attempt start the `SAS API` Spring boot application and fail due to missing configuration
    - Edit this new `SingleAccommodationServiceApi` run configuration
        - Set the `Active profiles` field's value to `local`
        - Set the `Environment variables` field's value to:
           ```
           SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_DEFAULT_CLIENT-ID=<SYSTEM_CLIENT_SINGLE_ACCOMMODATION_SERVICE_ID>;SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_DEFAULT_CLIENT-SECRET=<SYSTEM_CLIENT_SINGLE_ACCOMMODATION_SERVICE_SECRET>
           ```
    - Swap out the `<SYSTEM_CLIENT_SINGLE_ACCOMMODATION_SERVICE_ID>` and
      `<SYSTEM_CLIENT_SINGLE_ACCOMMODATION_SERVICE_SECRET>` values above for the values returned from the `kubectl`
      command in step 2.
    - `Run` the `SingleAccommodationServiceApi` run configuration again
        - the result should be a running application (you should see in the application logs that it is deployed on port
          `8080`)
        - swagger documentation will also be available at `http://localhost:8080/swagger-ui/index.html`

## Run tests locally

1. We need a test database running - so you will need to run a local docker infrastructure

```shell
docker compose up -d
```

2. The following `gradle command` will build the application and run the tests

```shell
./gradlew check
```

### CPR consumer contract tests

Run the CPR contract tests without Docker, AWS or a live CPR service:

```shell
# HTTP API only
./gradlew :infrastructure:cprApiPactTest

# Asynchronous events only
./gradlew :infrastructure:cprEventPactTest

# Both (also used by the existing CI Pact workflow)
./gradlew :infrastructure:pactTest
```

Both contracts use consumer `hmpps-single-accommodation-service-api` and are generated separately
in `infrastructure/build/pacts`:

| Contract | Provider                     | File                                                                     | Format                        |
|----------|------------------------------|--------------------------------------------------------------------------|-------------------------------|
| HTTP API | `hmpps-person-record`        | `hmpps-single-accommodation-service-api-hmpps-person-record.json`        | Pact V4                       |
| Events   | `hmpps-person-record-events` | `hmpps-single-accommodation-service-api-hmpps-person-record-events.json` | Pact V4 asynchronous messages |

The event contract covers probation address created, updated and deleted events,
and probation record updated, merged and deleted events.
CI publishes both contracts with the same SAS app version and branch for CPR provider verification.

## Coding Notes

1. At the early stages of this project it's best to look at `CaseController.getCases()` endpoint as this follows the
   standards set out below implementing the correct `n-tier architecture` required (i.e.
   `CaseController -> CaseService -> CaseOrchestration - AggregatorService`)
2. Best practice testing standards have been included for this endpoint (inc. unit tests / integration tests)

### Standards

1. All HTTP calls to upstream services are made through the `AggregatorService`
    - The `AggregatorService` is located in the `aggregator` submodule of this repository
    - You will see examples of how this is achieved in the `CaseOrchestration` service
    - Regardless of whether you are making a number of async calls, or a single synchronous one, the standard is to make
      all calls through the public function in the `AggregatorService`
        - you should not need to make any changes to the `AggregatorService` — hopefully it gives you everything you
          need!
    - Only services in the `Orchestration layer` should inject the `AggregatorService`

2. `Orchestration layer` in `n-tier architecture`
    - Resulting flow:
      ```
      *Controller -> *Service -> *OrchestrationService -> AggregatorService
      ```
    - Example in repository:
      ```
      CaseController -> CaseService -> CaseOrchestration -> AggregatorService
      ```
    - The `Orchestration layer` will be made up of `@Service` classes named `*OrchestrationService` and their job is to:
        - Inject the `AggregatorService`
        - Help orchestrate the async (and synchronous) calls using the `AggregatorService`
        - Return an `*OrchestrationDto` data class that holds `*Dto` responses from the upstream services
        - Hard rules:
            - Only retrieve and return the data in this layer please!
            - No business-logic should sit in this layer
            - Do not unit test this layer (covered by integration tests)
        - The big plus here is that when we release a new version of the `AggregatorService` in the `aggregator`
          submodule it will:
            - Only have rippling effects on the `Orchestration layer`
                - We will only need to refactor implementation code in the `Orchestration layer`
                - No unit test refactoring will be neccesary
                - The integration tests will give us coverage on the `AggregatorService` itself and need no refactoring
                  either

4. The `Service` layer that sits in between the `*Controller` and `*OrchestrationService` can be unit tested in the
   usual way with the `mockk` library

### Linting / Static Analysis

* There are linting and static analysis checks in the build pipeline. You can lint and check for issues by running

```bash
./gradlew ktlintFormat && ./gradlew detekt
```

## Infrastructure

The service is deployed to the [MoJ Cloud Platform](https://user-guide.cloud-platform.service.justice.gov.uk). This is
managed by Kubernetes and Helm Charts which reside within this repo at [`./helm_deploy`](./helm_deploy/).

To get set up with Kubernetes and configure your system so that the `kubectl` command authenticates, see this
[MoJ guide to generating a 'kube' config](https://user-guide.cloud-platform.service.justice.gov.uk/documentation/getting-started/kubectl-config.html#generating-a-kubeconfig-file).

You should then be able to run `kubectl` commands, e.g. to list the 'pods' in a given 'namespace':

```bash
$ kubectl -n hmpps-community-accommodation-dev get pods

NAME                                                     READY   STATUS    RESTARTS   AGE
hmpps-single-accommodation-service-api-655968557b-5qlbc  1/1     Running   0          83m
hmpps-single-accommodation-service-api-655968557b-bp7v9  1/1     Running   0          83m
hmpps-single-accommodation-service-ui-67b49b8dcd-p85pt   1/1     Running   0          125m
hmpps-single-accommodationn-service-ui-67b49b8dcd-tgjd5  1/1     Running   0          125m
```

**NB**: this [`kubectl` cheatsheet](https://kubernetes.io/docs/reference/kubectl/cheatsheet/) is a good reference to
other commands you may need.

### Environments

[Details of the different environments and their roles can be found in
Confluence](https://dsdmoj.atlassian.net/wiki/spaces/AP/pages/5001478252/CAS+Environments).

## Release process

Our release process aligns with the other CAS teams and as
such [lives in Confluence](https://dsdmoj.atlassian.net/wiki/spaces/AP/pages/4247847062/Release+process).
The steps are also available in the [pull request checklist](./.github/pull_request_template.md).

## Rules Engine

`GET /cases/{crn}/v2/eligibility` returns `EligibilityV2Dto` in the standard API response envelope. It exposes
service-specific status codes (such as `CAS1_NOT_ELIGIBLE`) and per-service action positions. The endpoint requires
the probation practitioner role. The generated OpenAPI schema is available at `/v3/api-docs`.

When a case reaches the checks for starting a new CAS2 application or CAS3 referral, missing Public Protection
Checker (PPC) answers return `CAS2_HIDE` or `CAS3_HIDE`. These results have no URL or action start date, an empty
`failureReasons` list and an `actionPosition` of `-1`. If the PPC outcome requires enhanced supervision, the result
is `CAS2_NOT_ELIGIBLE` or `CAS3_NOT_ELIGIBLE` with `PPC_ENHANCED_SUPERVISION_REQUIRED`. Other completed PPC outcomes
allow eligibility checks to continue. Drafts and in-flight work bypass these checks.

Generate the rules graph from the code by running:

```bash
./gradlew :query:generateEligibilityRulesGraphs
```

This task generates both the [Markdown graph with Mermaid diagrams](./docs/eligibility-rules-graph.md) and
the [interactive HTML graph](./docs/eligibility-rules-graph.html). When the graphs change, review and commit both
generated files.

View
the [interactive eligibility rules graph](https://ministryofjustice.github.io/hmpps-single-accommodation-service-api/eligibility-rules-graph.html).
The home page includes the expandable [master architecture decision record](./docs/architecture/decisions/0000-Master-ADR-26112026.md);
regenerate the graph when it changes.
Each tree's sidebar contains an explanation and justification of that tree, or a message if none exists. Put tree
explanations in `docs/architecture/decisions/treeexplanations` using the filename `<tree>-tree-explanation.md` (for
example, `cas1-tree-explanation.md`), with one explanation per tree. Each must contain a `Date: YYYY-MM-DD` line; update
it to the current date whenever you change the file. Regenerate the graph after changing a file.
The home page and sidebar warn when the latest committed change to that tree's `<tree>-eligibility-scenarios.csv` or
`<tree>-application-scenarios.csv` is later than the Explanation's declared date. This is a prompt to review the
Explanation, not proof it is incorrect. The graph generator considers committed changes only: regenerate the graph after
committing scenario changes to update the warning. For a shallow checkout, it fetches the missing history from `origin`
before checking dates, which requires access to the remote.
Use **Search...** in the tree toolbar to highlight all matching nodes and dim the rest of the graph, including in
**Simulate** mode. The search includes node labels, rule descriptions and failure reasons; outside simulation, click a
node to see its details and incoming paths.
In **Simulate** mode, click a node with rules to set them all to FAIL, or all to PASS if they are already all failing.
You can still toggle individual rules in the sidebar. Each outcome panel shows its `ServiceStatusV2` enum value above
the preview. Outcomes whose status enum sets `hasFailureReasons`, including CAS3 **Cannot start yet**, show applicable
`FailureReason` enum values in place of an action. The graph previews possible combinations of failures from the same
ruleset. Rulesets marked as having mutually exclusive failures show each reason separately.

If the imported UI preview recognises a status but renders no card, the panel says the outcome is deliberately hidden.
The HTML graph uses the preview's status tag text and colours for outcomes and status updates wherever possible.
When the preview has no tag for a status, the graph uses a human-readable label from the backend enum name.
Status names stay on one line in the graph and side panel; the panel scrolls horizontally if needed.
A red warning flags an unrecognised status or, when a card renders for a status that carries failure reasons, an
unrecognised failure reason. A reason counts as recognised if the preview bundle mentions its enum anywhere. This avoids
flagging deliberately generic text, but does not check whether a specific service handles that reason.

GitHub Pages must be configured to deploy from `main` and `/docs`; `docs/.nojekyll` disables Jekyll processing for these
static files without changing the existing application deployment workflows.

To update the preview manually, run the **Update Status Card Preview HTML** workflow on `main` from GitHub Actions.
Leave `ui_run_id` blank to use the latest successful UI `main` pipeline run, or provide a run ID to select a specific
run.

To update the current local API branch instead, install Node.js and authenticate with `gh auth login`:

```bash
./scripts/update-status-card-preview.sh             # latest successful UI main pipeline
./scripts/update-status-card-preview.sh my-branch   # latest successful pipeline on a UI branch
```

The selected run must have an unexpired preview artifact. The script refuses to overwrite locally changed preview or
graph files.

The pre-push hook in `scripts/hooks/pre-push` regenerates both graphs and warns if either differs from its committed
version. The warning itself does not block the push. Gradle's `copyGitHooks` task installs the script locally (also run
automatically by root `compileKotlin`).