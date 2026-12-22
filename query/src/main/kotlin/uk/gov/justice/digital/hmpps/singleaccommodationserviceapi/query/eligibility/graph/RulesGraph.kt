package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

enum class GraphNodeKind {
  RULE_SET,
  CONTEXT_UPDATER,
  SUBTREE,
  OUTCOME,
}

data class RuleInfo(
  val className: String,
  val description: String,
  val sourcePath: String? = null,
  val failureReason: FailureReason? = null,
)

data class ContextUpdaterInfo(
  val name: String,
  val description: String,
  val outcomes: Map<String, EligibilityTreeResultSpec<*>> = emptyMap(),
  val kind: ContextUpdaterKind,
  val sourcePath: String? = null,
)

enum class ContextUpdaterKind {
  ON_PASS,
  ON_FAIL,
}

data class GraphNode(
  val id: String,
  val title: String,
  val kind: GraphNodeKind,
  val rules: List<RuleInfo> = emptyList(),
  val ruleSet: RuleSet<*>? = null,
  val onPassContextUpdater: ContextUpdaterInfo? = null,
  val onFailContextUpdater: ContextUpdaterInfo? = null,
  val sourcePath: String? = null,
  /** For [GraphNodeKind.SUBTREE] nodes, the name of the tree being called. */
  val subtree: String? = null,
  /** For [GraphNodeKind.SUBTREE] nodes, whether each branch status replaces the caller's failure reasons. */
  val subtreeStatusHasFailureReasons: Map<String, Boolean> = emptyMap(),
)

data class GraphEdge(
  val from: String,
  val to: String,
  /**
   * should be unique for all edges originating from the same node
   */
  val branchKey: String,
  val branchLabel: String = branchKey,
)

data class RulesGraph(
  val treeName: String,
  val nodes: List<GraphNode>,
  val edges: List<GraphEdge>,
  val info: EligibilityTreeInfo? = null,
)

data class GenerationResult(
  val text: String,
)
