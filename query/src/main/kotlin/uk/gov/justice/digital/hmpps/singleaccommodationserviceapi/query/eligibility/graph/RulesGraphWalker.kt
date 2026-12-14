package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.FixedOutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.OutcomeNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSetNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.SubtreeNode
import kotlin.reflect.KClass

private const val QUERY_MAIN_KOTLIN = "../query/src/main/kotlin"

/**
 * Produces a RulesGraph (nodes and edges) for a given EligibilityTreeProvider
 */
@Suppress("TooManyFunctions") // one visit function per node type
class RulesGraphWalker {

  val nodes = LinkedHashMap<Any, GraphNode>()
  val usedNodeIds = mutableMapOf<String, Any>()
  val edges = mutableListOf<GraphEdge>()

  fun walk(provider: EligibilityTreeProvider<*>): RulesGraph = walk(
    treeName = provider.treeInfo.name,
    root = provider.tree(),
    info = provider.treeInfo,
  )

  fun walk(treeName: String, root: DecisionNode<*>, info: EligibilityTreeInfo? = null): RulesGraph {
    visit(root)
    return RulesGraph(treeName, nodes.values.toList(), edges, info)
  }

  fun visit(node: DecisionNode<*>) {
    val visitingStack = mutableSetOf<DecisionNode<*>>()

    if (node in visitingStack || node in nodes) return

    visitingStack += node
    when (node) {
      is OutcomeNode<*> -> {
        nodes[node] = node.toGraphNode()
      }

      is SubtreeNode<*, *> -> visitSubtree(node)

      is RuleSetNode<*> -> {
        val graphNode = node.toGraphNode()
        nodes[node] = graphNode

        addOutcomeEdge(
          fromGraphNode = graphNode,
          toNode = node.onPass,
          contextUpdater = node.onPassContextUpdater,
          branchKey = "PASS",
        )

        addOutcomeEdge(
          fromGraphNode = graphNode,
          toNode = node.onFail,
          contextUpdater = node.onFailContextUpdater,
          branchKey = "FAIL",
        )
      }
    }
    visitingStack -= node
  }

  private fun visitSubtree(node: SubtreeNode<*, *>) {
    val graphNode = node.toGraphNode()
    nodes[node] = graphNode
    node.branches.forEach { (status, next) ->
      visit(next)
      edges += GraphEdge(graphNode.id, nodes.getValue(next).id, status.name, status.uiStatusName)
    }
  }

  private fun addOutcomeEdge(
    fromGraphNode: GraphNode,
    toNode: DecisionNode<*>,
    contextUpdater: ContextUpdater<*>?,
    branchKey: String,
    branchLabel: String = branchKey,
  ) {
    if (contextUpdater == null || contextUpdater === ContextUpdater.identity<EligibilityTreeResultStatus>()) {
      visit(toNode)
      edges += GraphEdge(fromGraphNode.id, nodes.getValue(toNode).id, branchKey, branchLabel)
      return
    }

    if (contextUpdater.terminalNode) {
      val outcomeNode = nodes.getOrPut(contextUpdater) { contextUpdater.toOutcomeNode() }
      edges += GraphEdge(fromGraphNode.id, outcomeNode.id, branchKey, branchLabel)
      return
    }

    visit(toNode)
    val destinationId = nodes.getValue(toNode).id
    val key = contextUpdater to toNode
    val contextUpdaterNode = nodes.getOrPut(key) {
      contextUpdater.toContextUpdaterNode(key, destinationId)
    }
    edges += GraphEdge(fromGraphNode.id, contextUpdaterNode.id, branchKey, branchLabel)
    val continuation = GraphEdge(contextUpdaterNode.id, destinationId, "CONTINUE")
    if (continuation !in edges) edges += continuation
  }

  private fun OutcomeNode<*>.toGraphNode(): OutcomeGraphNode = when (this) {
    is FixedOutcomeNode<*> -> FixedOutcomeGraphNode(
      id = ensureUniqueId(slug(key), this),
      title = name,
      statusName = status.name,
    )
    is ContextOutcomeNode<*> -> ContextOutcomeGraphNode(
      id = ensureUniqueId(slug(key), this),
      title = name,
    )
  }

  private fun SubtreeNode<*, *>.toGraphNode() = SubtreeGraphNode(
    id = ensureUniqueId("subtree_" + slug(provider.treeInfo.id), this),
    title = provider.treeInfo.name,
    subtreeName = provider.treeInfo.name,
    sourcePath = sourceLinkPath(provider::class),
  )

  private fun RuleSetNode<*>.toGraphNode() = RuleSetGraphNode(
    id = ensureUniqueId(slug(ruleSetName), this),
    title = ruleSetName,
    ruleSet = ruleSet,
    rules = ruleSet.getRules().map { rule ->
      RuleInfo(
        className = rule::class.simpleName
          ?: error("Rules should not be defined as anonymous classes"),
        description = rule.description,
        sourcePath = sourceLinkPath(rule::class),
        failureReason = rule.failureReason,
      )
    },
    onPassContextUpdater = contextUpdaterInfo(onPassContextUpdater, ContextUpdaterKind.ON_PASS),
    onFailContextUpdater = contextUpdaterInfo(onFailContextUpdater, ContextUpdaterKind.ON_FAIL),
    sourcePath = sourceLinkPath(ruleSet::class),
  )

  private fun ContextUpdater<*>.toOutcomeNode() = ContextOutcomeGraphNode(
    id = ensureUniqueId("outcome_" + slug(graphKey()), this),
    title = description,
    sourcePath = sourceLinkPath(this::class),
  )

  private fun ContextUpdater<*>.toContextUpdaterNode(key: Any, destinationId: String) = ContextUpdaterGraphNode(
    id = ensureUniqueId("updater_" + slug(graphKey()) + "_" + destinationId, key),
    title = description,
    sourcePath = sourceLinkPath(this::class),
  )

  // Ids come from the class name, or for anonymous (e.g. constant) updaters the status enum names they set,
  // never from the description, because distinct statuses can share a UI label.
  private fun ContextUpdater<*>.graphKey(): String = this::class.simpleName
    ?: outcomes.values.map { it.serviceStatus.apiStatus?.name ?: it.serviceStatus.name }.distinct().joinToString("_")
      .let { if (it.isEmpty()) "anonymous" else "constant_$it" }

  private fun ensureUniqueId(base: String, node: Any): String {
    val existing = usedNodeIds[base]
    require(existing == null || existing === node) {
      "Duplicate graph node id '$base'. Give RuleSets unique names, and outcomes and context updaters unique keys."
    }
    usedNodeIds[base] = node
    return base
  }
}

internal fun slug(raw: String): String {
  val cleaned = raw.replace(Regex("[^A-Za-z0-9_]"), "_")
  return if (cleaned.firstOrNull()?.isLetter() == true) cleaned else "n_$cleaned"
}

@Suppress("ReturnCount")
internal fun contextUpdaterInfo(
  updater: ContextUpdater<*>?,
  updaterKind: ContextUpdaterKind,
): ContextUpdaterInfo? {
  if (updater == null) return null
  val kClass = updater::class
  val simple = kClass.simpleName
  if (simple.isNullOrBlank()) {
    if (updater.propagatesFailureReasons) return null
    return ContextUpdaterInfo(
      name = "constant",
      description = updater.description,
      outcomes = updater.outcomes,
      kind = updaterKind,
    )
  }
  return ContextUpdaterInfo(
    name = simple,
    description = updater.description,
    outcomes = updater.outcomes,
    sourcePath = sourceLinkPath(kClass),
    kind = updaterKind,
  )
}

@Suppress("ReturnCount")
internal fun sourceLinkPath(kClass: KClass<*>): String? {
  val javaClass = kClass.java
  if (javaClass.isAnonymousClass || javaClass.isLocalClass || javaClass.enclosingClass != null) return null
  val packageName = javaClass.packageName
  val simpleName = kClass.simpleName ?: return null
  if (packageName.isBlank()) return null
  return "$QUERY_MAIN_KOTLIN/${packageName.replace('.', '/')}/$simpleName.kt"
}
