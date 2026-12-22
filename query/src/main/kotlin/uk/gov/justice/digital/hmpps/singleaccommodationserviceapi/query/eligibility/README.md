# Decision Tree Model

A declarative, clean architecture for evaluating eligibility rules using an explicit decision tree pattern. With an
attempt to separate

- orchestration
- execution
- and analysis concerns

The goal being to make rule evaluation, testable, and extensible

## Overview

The decision was made to favour an explicit tree structure over a recursive model because:

- **Developers can focus on building logical nodes and outcomes**
- **Each node executes a ruleset and explicity branches based on results**
- **Context updates are separated from tree traversal, seperating node outcome from context update**

## Key Concepts

### Decision Tree Structure

A decision tree is composed of two types of nodes:

1. **RuleSetNode**: Executes a ruleset and branches to different nodes based on PASS/FAIL
2. **OutcomeNode**: Terminal node that returns a final `ServiceResult`

### Evaluation Context

`EvaluationContext` carries state through tree traversal:

- `data`: The domain data (prisoner info, applications, etc.)
- `current`: The current best-known `ServiceResult` (status, actions, application ID) etc

### Context Updaters

`ContextUpdater` implementations handle the analysis/mapping logic:

- Transform `RuleSetResult` into updated `ServiceResult`
- Extract business logic from tree traversal

### Status type

The engine types (`EligibilityTreeProvider`, `DecisionTreeBuilder`, `DecisionNode`, `ContextUpdater`,
`EvaluationContext` and `EligibilityTreeResult`) take a status type parameter `S : EligibilityTreeResultStatus`.
A tree and its builder, nodes and context updaters must all share the same `S`, so the compiler rejects
outcomes or context updaters that produce statuses the tree does not declare.

`EligibilityTreeResultStatus` is an interface implemented by an enum per tree in `domain/trees` (e.g.
`Cas1EligibilityTreeStatus`). Entries in tree-specific enums omit the service prefix; graph keys use the API status
name (e.g. `CAS1_NOT_ELIGIBLE`).

### Input type

The engine types also take an input type parameter `I`, declared before `S` (e.g.
`EligibilityTreeProvider<I, S>`, `DecisionNode<I, S>`, `EvaluationContext<I, S>`). `I` is the data the tree
evaluates: `DomainData` or a tree-specific input such as `PaEligibilityInput`. Rules declare `Rule<I>` using the
narrowest type they need (e.g. `Rule<HasNextAccommodation>`), so a rule can be shared by any tree whose input
implements that interface.

### Cross-tree checks

The CAS2 and CAS3 trees share PPC gates before their existing eligibility checks on paths that need a new application
or referral. When the PPC answers-present ruleset passes, evaluation goes to the enhanced-supervision-not-required
ruleset, which evaluates the PPC tree with the same `DomainData` and fails only when its completed result requires enhanced
supervision. When answers are missing, evaluation goes to the "PASS if the CAS1 application could not be started" ruleset.
It wraps `Cas1StatusNotUpcomingOrStartableRule` with `inverted(...)`, so it fails with `CAS1_STARTABLE` when the PPC-free
CAS1 tree returns `UPCOMING`, `NOT_STARTED` or `APPLICATION_REJECTED`, producing `NOT_ELIGIBLE` in CAS2 and CAS3. Otherwise,
service-specific eligibility continues without checking the PPC outcome. The PPC tree uses the unwrapped rule when answers
are missing: it passes to `PPC_NOT_STARTED` or fails with `CAS1_NOT_STARTABLE` to `PPC_NOT_ELIGIBLE`.

### Inverted rules

`InvertedRule` (created with `rule.inverted(description, failureReason)`) swaps a rule's PASS and FAIL results and gives
the inverted rule its own description and failure reason. Use it to reuse a rule where a tree needs the opposite
condition, rather than writing a mirror-image rule.

### Failure combinations in the graph

Set `rulesAreMutuallyExclusive = true` on the builder only when at most one rule can fail for valid inputs, as with the
CAS2 current accommodation checks. This changes how the interactive graph previews failure reasons, not how the engine
evaluates rules or collects reasons.

### Failure reasons through the tree

A failing ruleset records its failure reasons in the `EvaluationContext`. Later passes keep them, and a later failing
ruleset with reasons replaces them. A failing ruleset with no reasons, such as the routing "PASS if the person is not
Male" check, keeps the earlier reasons. That lets CAS1 route a case with no PPC answers through its person checks and
still return `NO_PPC_ANSWERS` when they all pass.

## How It Works

### Tree Evaluation Flow

```mermaid
flowchart TD
    Start[Create EvalContext<br/>with initial data] --> Eval[Evaluate Root Node<br/>tree.eval context]
    
    Eval --> Check{Node Type?}
    
    Check -->|RuleSetNode| Execute[Execute Ruleset<br/>via RulesEngine]
    Check -->|OutcomeNode| Return[Return ServiceResult]
    
    Execute --> Result{RuleSet Result?}
    
    Result -->|PASS| PassUpdate[Apply onPass updater<br/>if configured]
    PassUpdate --> PassEval[Evaluate onPass node]
    Result -->|FAIL| FailUpdate[Apply onFail updater<br/>if configured]
    
    FailUpdate --> FailEval[Evaluate onFail node]
    
    PassEval --> Eval
    FailEval --> Eval
    
    Return --> End[Final ServiceResult]
    
    style Start fill:#e1f5ff
    style Execute fill:#fff4e1
    style PassUpdate fill:#fce4ec
    style FailUpdate fill:#fce4ec
    style Return fill:#c8e6c9
    style End fill:#c8e6c9
```

**Step-by-step process:**

1. **Start**: Create `EvalContext` with initial domain data and default `ServiceResult`
2. **Evaluate Root Node**: Call `tree.eval(initialContext)`
3. **RuleSetNode Execution**:
    - Execute ruleset using `RulesEngine`
    - Follow the matching **PASS** or **FAIL** edge
    - Apply that edge's `ContextUpdater` if configured, then evaluate its next node
4. **OutcomeNode**: Return final `ServiceResult`

### Example: CAS1 Tree Structure

```mermaid
graph TD
    Start[Completion Ruleset] -->|PASS| Confirmed1[CONFIRMED]
    Start -->|FAIL| Suitability[Suitability Ruleset]
    
    Suitability -->|PASS| Confirmed2[CONFIRMED]
    Suitability -->|FAIL| Eligibility[Eligibility Ruleset]
    
    Eligibility -->|PASS| Confirmed3[CONFIRMED]
    Eligibility -->|FAIL| NotEligible[NOT_ELIGIBLE]
    
    style Start fill:#e3f2fd
    style Suitability fill:#e3f2fd
    style Eligibility fill:#e3f2fd
    style Confirmed1 fill:#c8e6c9
    style Confirmed2 fill:#c8e6c9
    style Confirmed3 fill:#c8e6c9
    style NotEligible fill:#ffcdd2
```

## Usage Examples

### Building a Chain Tree (CAS1)

```kotlin
val treeBuilder = DecisionTreeBuilder<DomainData, Cas1EligibilityTreeStatus>(engine, treeInfo)
val contextUpdater = Cas1ContextUpdater()

val confirmed = treeBuilder.confirmed()
val notEligible = treeBuilder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)

// Build from bottom up (last → first)
val eligibility = treeBuilder
    .ruleSet(eligibilityRuleSet, contextUpdater)
    .onPass(confirmed)
    .onFail(notEligible)
    .build()

val suitability = treeBuilder
    .ruleSet(suitabilityRuleSet, contextUpdater)
    .onPass(confirmed)
    .onFail(eligibility)
    .build()

val tree = treeBuilder
    .ruleSet(completionRuleSet, contextUpdater)
    .onPass(confirmed)
    .onFail(suitability)
    .build()
```

### Custom Outcome

```kotlin
val customOutcome = treeBuilder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)

val tree = treeBuilder
    .ruleSet(myRuleSet, myContextUpdater)
    .onPass(customOutcome)
    .onFail(treeBuilder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE))
    .build()
```

## Design Decisions

### PASS vs FAIL Behavior

Each PASS and FAIL edge can have its own context updater. If the selected edge has none, evaluation continues with the
current context. Trees use these updaters to set provisional statuses on either branch before checking later rules:

- A PASS or FAIL result does not by itself determine whether evaluation is finished; the selected node may be an
  outcome or another ruleset.
- An updater can set the status before evaluation continues, and later rulesets can replace or preserve it.
