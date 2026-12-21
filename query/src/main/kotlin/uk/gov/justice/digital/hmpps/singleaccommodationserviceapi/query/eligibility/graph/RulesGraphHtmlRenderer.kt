package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.allEligibilityTreeStatuses
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.statusNameLabel
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.io.path.extension
import kotlin.io.path.name

data class TreeExplanation(val date: LocalDate, val markdown: String)

fun loadTreeExplanations(directory: Path): Map<String, TreeExplanation> {
  require(Files.isDirectory(directory)) { "Tree directory does not exist: $directory" }
  val filename = Regex("""^([a-z0-9]+)-tree-explanation\.md${'$'}""", RegexOption.IGNORE_CASE)
  val dateLine = Regex("""(?m)^Date:[ \t]*(\d{4}-\d{2}-\d{2})[ \t]*\r?${'$'}""")
  val explanations = mutableMapOf<String, TreeExplanation>()
  Files.list(directory).use { paths ->
    paths.filter { Files.isRegularFile(it) && it.extension.equals("md", ignoreCase = true) }.sorted().forEach { path ->
      val match = requireNotNull(filename.matchEntire(path.name)) { "Invalid tree explanation filename: $path" }
      val treeName = match.groupValues[1].uppercase(Locale.ROOT)
      val markdown = Files.readString(path)
      val dateText = requireNotNull(dateLine.find(markdown)) { "Missing Date: YYYY-MM-DD in tree explanation: $path" }.groupValues[1]
      val date = try {
        LocalDate.parse(dateText)
      } catch (ex: DateTimeParseException) {
        throw IllegalArgumentException("Invalid tree explanation date in $path: $dateText", ex)
      }
      require(explanations.put(treeName, TreeExplanation(date, markdown)) == null) {
        "Multiple explanations for " +
          "$treeName: $path"
      }
    }
  }
  return explanations
}

/**
 * Renders the eligibility rules graphs as a standalone, interactive HTML page using Cytoscape.js.
 *
 * The graph model is embedded as JSON; Cytoscape.js, dagre and cytoscape-dagre are loaded from a CDN.
 */
@Suppress("LargeClass")
object RulesGraphHtmlRenderer : RulesGraphRenderer {

  private val jsonMapper = JsonMapper.builder().build()
  private val cardPreview = requireNotNull(javaClass.getResource("/eligibility/status-card-preview.html")).readText()

  // The UI bundle has no list of failure reasons, so a reason counts as recognised if the UI code mentions it.
  private val uiFailureReasons = FailureReason.entries.map { it.name }
    .filter { Regex("\\b$it\\b").containsMatchIn(cardPreview) }
  private val markdownExtensions = listOf(TablesExtension.create())
  private val markdownParser = Parser.builder().extensions(markdownExtensions).build()
  private val markdownRenderer =
    HtmlRenderer.builder().extensions(markdownExtensions).escapeHtml(true).sanitizeUrls(true).build()

  override fun render(graphs: List<RulesGraph>): String = render(graphs, emptyMap())

  fun render(
    graphs: List<RulesGraph>,
    explanations: Map<String, TreeExplanation>,
    scenarioChangeDates: Map<String, LocalDate> = emptyMap(),
    masterAdr: String? = null,
  ): String {
    val json = jsonMapper.writeValueAsString(toJson(graphs, explanations, scenarioChangeDates, masterAdr)).replace(
      "</",
      "<\\/",
    )
    return TEMPLATE.replace("__STATUS_CARD_PREVIEW__", cardPreview).replace(DATA_PLACEHOLDER, json)
  }

  internal fun toJson(
    graphs: List<RulesGraph>,
    explanations: Map<String, TreeExplanation> = emptyMap(),
    scenarioChangeDates: Map<String, LocalDate> = emptyMap(),
    masterAdr: String? = null,
  ): Map<String, Any?> = mapOf(
    "masterAdr" to masterAdr?.let { markdownRenderer.render(markdownParser.parse(it)) },
    "uiFailureReasons" to uiFailureReasons,
    "statuses" to allEligibilityTreeStatuses.associate { status ->
      status.apiStatus.name to mapOf(
        "service" to status.service.name,
        "text" to status.statusNameLabel(),
        "linkText" to status.link?.text,
        "upcoming" to status.isUpcoming,
        "hasFailureReasons" to status.hasFailureReasons,
      )
    },
    "trees" to graphs.sortedBy { it.treeName }.map { graph ->
      mapOf(
        "name" to graph.treeName,
        "fullName" to graph.info?.fullName,
        "description" to graph.info?.description,
        "displayOrder" to graph.info?.displayOrder,
        "explanation" to explanations[graph.treeName]?.let { explanation ->
          mapOf(
            "date" to explanation.date.toString(),
            "html" to markdownRenderer.render(markdownParser.parse(explanation.markdown)),
            "scenarioChangeDate" to scenarioChangeDates[graph.treeName]?.takeIf { it > explanation.date }?.toString(),
          )
        },
        "nodes" to graph.nodes.map { node ->
          mapOf(
            "id" to node.id,
            "title" to node.title,
            "label" to RulesGraphMarkdownRenderer.nodeLabel(node),
            "kind" to node.kind.name,
            "updatedStatuses" to node.updatedStatuses.map { it.name },
            "sourcePath" to githubSourceUrl(node.ruleSet?.let { sourceLinkPath(it::class) } ?: node.sourcePath),
            "rulesAreMutuallyExclusive" to (node.ruleSet?.rulesAreMutuallyExclusive == true),
            "rules" to node.rules.map { rule ->
              mapOf(
                "className" to rule.className,
                "description" to rule.description,
                "failureReason" to rule.failureReason?.name,
                "sourcePath" to githubSourceUrl(rule.sourcePath),
              )
            },
            "onPass" to node.onPassContextUpdater?.let(::updaterJson),
            "onFail" to node.onFailContextUpdater?.let(::updaterJson),
          )
        },
        "edges" to graph.edges.map { edge ->
          mapOf("from" to edge.from, "to" to edge.to, "label" to edge.label)
        },
      )
    },
  )

  private fun updaterJson(updater: ContextUpdaterInfo): Map<String, Any?> = mapOf(
    "name" to updater.name,
    "description" to updater.description,
    "kind" to updater.kind.name,
    "sourcePath" to githubSourceUrl(updater.sourcePath),
    "outcomes" to updater.outcomes.values.map(::outcomeJson),
  )

  private fun githubSourceUrl(sourcePath: String?): String? = sourcePath?.let {
    "https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/${it.removePrefix("../")}"
  }

  private fun outcomeJson(result: EligibilityTreeResultSpec<*>): Map<String, Any?> = mapOf(
    "status" to result.serviceStatus.apiStatus.name,
    "linkType" to result.serviceStatus.link?.type?.name,
    "blockingReason" to result.serviceStatus.blockingStatusReason?.name,
    "failureReasons" to result.failureReasons.map { it.name },
  )

  private const val DATA_PLACEHOLDER = "__GRAPH_DATA__"

  private val TEMPLATE = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Eligibility rules graph</title>
<!-- Generated by ./gradlew :query:generateEligibilityRulesGraphHtml. Do not edit by hand. -->
<script src="https://unpkg.com/cytoscape@3.30.2/dist/cytoscape.min.js"></script>
<script src="https://unpkg.com/dagre@0.8.5/dist/dagre.min.js"></script>
<script src="https://unpkg.com/cytoscape-dagre@2.5.0/cytoscape-dagre.js"></script>
<style>
  * { box-sizing: border-box; }
  body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Arial, sans-serif; display: flex; height: 100vh; }
  #main { flex: 1; display: flex; flex-direction: column; min-width: 0; }
  #toolbar { padding: 8px 12px; border-bottom: 1px solid #ddd; display: flex; gap: 8px; align-items: center; flex-wrap: wrap; background: #f7f7f7; }
  #toolbar label { font-size: 13px; }
  #tree-search-input::placeholder { color: #666; opacity: 1; }
  #tree-search-status { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  #cy { flex: 1; }
  #panel { width: 546px; border-left: 1px solid #ddd; overflow: auto; padding: 12px 16px; font-size: 14px; }
  #panel.expanded { width: 760px; }
  #panel h1 { margin-top: 0; font-size: 20px; }
  #panel h2 { margin-top: 0; font-size: 18px; word-break: break-word; }
  #panel h3 { font-size: 15px; margin-bottom: 4px; }
  #panel h4 { font-size: 14px; margin: 8px 0 4px; }
  #tree-explanation { border-bottom: 1px solid #ddd; padding-bottom: 12px; margin-bottom: 12px; }
  .explanation summary { cursor: pointer; font-weight: bold; }
  .explanation .explanation-content { overflow-wrap: anywhere; }
  .result code { overflow-wrap: anywhere; }
  #panel .graph-status-name, #panel .govuk-tag {
    display: inline-block; white-space: nowrap; overflow-wrap: normal; word-break: normal; max-width: none;
  }
  .card-warning { border-left: 4px solid #d4351c; padding: 8px; background: #fdf2f2; }
  .explanation pre { overflow-x: auto; }
  .explanation-warning { border-left: 4px solid #d4351c; padding: 8px; background: #fdf2f2; }
  #panel .kind { margin: 0 0 2px; }
  #panel .route { border-top: 1px solid #ddd; margin-top: 12px; padding-top: 4px; }
  #panel-content > .trace-outcomes, #panel .route .trace-outcomes { margin: 8px 0 12px; }
  table { border-collapse: collapse; width: 100%; font-size: 12px; margin: 6px 0; }
  th, td { border: 1px solid #ccc; padding: 3px 5px; text-align: left; vertical-align: top; }
  th { background: #eee; }
  .muted { color: #666; }
  code { background: #f0f0f0; padding: 0 3px; border-radius: 3px; }
  ul { padding-left: 18px; }
  .sim-group { border: 1px solid #ddd; border-radius: 6px; padding: 6px 8px; margin: 8px 0; }
  .sim-group.visited { border-color: #3b73c4; }
  .sim-group.skipped { opacity: 0.5; }
  .sim-group h4 { margin: 0 0 4px; font-size: 13px; display: flex; justify-content: space-between; }
  .sim-rule { display: flex; gap: 6px; align-items: flex-start; font-size: 12px; margin: 4px 0; }
  .sim-rule button { min-width: 48px; font-size: 11px; font-weight: bold; border-radius: 4px; border: 1px solid; cursor: pointer; }
  .sim-rule button.pass { background: #d9f2d9; border-color: #2e8b2e; color: #1e6b1e; }
  .sim-rule button.fail { background: #f8d7d3; border-color: #c0392b; color: #a02a1e; }
  .badge { font-size: 11px; padding: 1px 6px; border-radius: 8px; }
  .badge.pass { background: #d9f2d9; color: #1e6b1e; }
  .badge.fail { background: #f8d7d3; color: #a02a1e; }
  .badge.update { background: ${RulesGraphColours.UPDATER_FILL}; color: #594d00; }
  .badge.continue { background: #d6e9ff; color: #0055aa; }
  .badge.na { background: #eee; color: #666; }
  ol.trace { padding-left: 20px; font-size: 13px; }
  ol.trace li { margin: 4px 0; }
  .trace-outcomes { background: ${RulesGraphColours.RULE_SET_FILL}; border: 1px solid ${RulesGraphColours.RULE_SET_BORDER}; border-radius: 6px; padding: 10px; }
  #panel .graph-status-label .govuk-tag, #panel .trace-update .govuk-tag { font-size: inherit; }
  .simulation-actions { display: flex; gap: 6px; margin-bottom: 12px; }
  body.home #main, body.home #panel { display: none; }
  body:not(.home) #home { display: none; }
  #home { flex: 1; overflow-y: auto; padding: 24px 32px; }
  #home h1 { margin-top: 0; }
  #home .intro { max-width: 760px; color: #444; }
  #tree-cards { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin-top: 20px; }
  #master-explanation { margin-top: 24px; }
  .tree-card { text-align: left; font: inherit; background: #fff; border: 1px solid #b1b4b6; border-left: 4px solid #1d70b8; padding: 16px; cursor: pointer; }
  .tree-card:hover, .tree-card:focus { border-color: #3b73c4; border-left-color: #1d70b8; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); }
  .tree-card h2 { margin: 0 0 4px; font-size: 20px; }
  .tree-card .full-name { margin: 0 0 8px; font-weight: bold; }
  .tree-card p { margin: 0 0 8px; font-size: 14px; }
  #tree-heading { border-bottom: 1px solid #ddd; margin-bottom: 12px; }
</style>
</head>
<body class="home">
<div id="home">
  <h1>Eligibility rules graphs</h1>
  <p class="intro">Each service has a decision tree that works out a person's status from their case data.
  Choose a service to see its tree and explore its rule sets, context updaters and outcomes, or to simulate how a case moves through it.</p>
  <div id="tree-cards"></div>
  <div id="master-explanation" class="explanation"></div>
</div>
<div id="main">
  <div id="toolbar">
    <button id="return-home">Return to all trees</button>
    <label>Tree <select id="tree"></select></label>
    <button id="fit">Fit</button>
    <button id="reset">Clear highlight</button>
    <button id="toggle-panel" aria-controls="panel" aria-expanded="false">Expand panel</button>
    <label><input type="checkbox" id="simulate"> <b>Simulate</b></label>
    <div id="tree-search" role="search" aria-label="Search current tree">
      <input id="tree-search-input" type="search" aria-label="Find a node or rule" placeholder="Search...">
      <span id="tree-search-status" role="status"></span>
    </div>
  </div>
  <div id="cy"></div>
</div>
<div id="panel"><div id="tree-heading"></div><div id="tree-explanation" class="explanation"></div><div id="panel-content"></div></div>

<script type="application/json" id="graph-data">$DATA_PLACEHOLDER</script>
__STATUS_CARD_PREVIEW__
<script>
  const data = JSON.parse(document.getElementById('graph-data').textContent);
  if (data.masterAdr) {
    document.getElementById('master-explanation').innerHTML =
      '<details><summary>Architecture decision record</summary><div class="explanation-content">' + data.masterAdr + '</div></details>';
  }
  const panel = document.getElementById('panel');
  const togglePanelButton = document.getElementById('toggle-panel');
  const treeHeading = document.getElementById('tree-heading');
  const treeExplanation = document.getElementById('tree-explanation');
  const treeSelect = document.getElementById('tree');
  const panelContent = document.getElementById('panel-content');
  const searchInput = document.getElementById('tree-search-input');
  const searchStatus = document.getElementById('tree-search-status');

  const orderedTrees = [...data.trees].sort((a, b) =>
    (a.displayOrder ?? Number.MAX_SAFE_INTEGER) - (b.displayOrder ?? Number.MAX_SAFE_INTEGER));

  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const sourceHtmlLink = (html, path) => path ?
    '<a href="' + esc(path) + '" target="_blank" rel="noopener noreferrer">' + html + '</a>' : html;
  const sourceTextLink = (text, path) => sourceHtmlLink(esc(text), path);
  const isUnsupportedUiStatus = (error, outcome) => error.message === 'Unsupported UI status: ' + outcome.status;
  const statusTags = new Map();

  function statusTagFor(status) {
    if (statusTags.has(status)) return statusTags.get(status);
    const text = data.statuses[status].text;
    const outcome = { status };
    let tag = { text, html: '<span class="graph-status-name">' + esc(text) + '</span>' };
    try {
      const sample = document.createElement('div');
      sample.className = 'status-card-preview';
      sample.hidden = true;
      sample.innerHTML = statusCardTag(outcome);
      const badge = sample.querySelector('.govuk-tag');
      if (badge?.textContent.trim()) {
        // Cytoscape draws on a canvas, so read the colours from the preview's actual tag.
        document.body.appendChild(sample);
        const { backgroundColor, color } = getComputedStyle(badge);
        sample.remove();
        tag = {
          text: badge.textContent.trim(),
          html: '<span class="status-card-preview">' + badge.outerHTML + '</span>',
          backgroundColor, color,
        };
      }
    } catch (error) {
      if (!isUnsupportedUiStatus(error, outcome)) throw error;
    }
    statusTags.set(status, tag);
    return tag;
  }

  function nodeTags(node) {
    const statuses = Object.hasOwn(data.statuses, node.id) ? [node.id] : node.updatedStatuses;
    return [...new Map(statuses.map(statusTagFor).map(tag => [tag.html, tag])).values()];
  }

  function nodeStatusLabel(node, labels, separator) {
    const prefix = node.kind !== 'CONTEXT_UPDATER' ? '' :
      labels.length === 1 ? 'Set current status to ' : 'Set current status to one of: ';
    return prefix + labels.join(separator);
  }

  function graphNodeData(node) {
    const tags = nodeTags(node);
    const hasStatus = tags.length > 0;
    const label = hasStatus ? nodeStatusLabel(node, tags.map(tag => tag.text), ', ') : node.label;
    const tag = tags[0];
    const colours = tag?.backgroundColor &&
      tags.every(other => other.backgroundColor === tag.backgroundColor && other.color === tag.color)
      ? { tagBackground: tag.backgroundColor, tagColour: tag.color } : {};
    return { id: node.id, label, kind: node.kind, hasStatus, ...colours };
  }

  const cy = cytoscape({
    container: document.getElementById('cy'),
    wheelSensitivity: 0.3,
    style: [
      { selector: 'node', style: {
        'label': 'data(label)', 'text-wrap': 'wrap', 'text-max-width': 360, 'font-size': 12,
        'text-valign': 'center', 'text-halign': 'center', 'width': 'label', 'height': 'label', 'padding': 12,
        'shape': 'round-rectangle', 'border-width': 2, 'color': '${RulesGraphColours.TEXT}' } },
      { selector: 'node[kind = "RULE_SET"]', style: { 'background-color': '${RulesGraphColours.RULE_SET_FILL}', 'border-color': '${RulesGraphColours.RULE_SET_BORDER}', 'text-justification': 'left' } },
      { selector: 'node[kind = "CONTEXT_UPDATER"]', style: { 'background-color': '${RulesGraphColours.UPDATER_FILL}', 'border-color': '${RulesGraphColours.UPDATER_BORDER}', 'font-size': 11 } },
      { selector: 'node[kind = "OUTCOME"]', style: { 'background-color': '${RulesGraphColours.OUTCOME_FILL}', 'border-color': '${RulesGraphColours.OUTCOME_BORDER}' } },
      { selector: 'node[?hasStatus]', style: { 'text-wrap': 'none' } },
      { selector: 'node[tagBackground]', style: { 'background-color': 'data(tagBackground)', 'color': 'data(tagColour)', 'font-weight': 'bold' } },
      { selector: 'edge', style: {
        'curve-style': 'bezier', 'target-arrow-shape': 'triangle', 'width': 2, 'label': 'data(label)',
        'font-size': 10, 'text-background-color': '${RulesGraphColours.EDGE_LABEL_BACKGROUND}', 'text-background-opacity': 1, 'text-background-padding': 2 } },
      { selector: 'edge[label = "PASS"]', style: { 'line-color': '${RulesGraphColours.PASS}', 'target-arrow-color': '${RulesGraphColours.PASS}', 'color': '${RulesGraphColours.PASS}' } },
      { selector: 'edge[label = "FAIL"]', style: { 'line-color': '${RulesGraphColours.FAIL}', 'target-arrow-color': '${RulesGraphColours.FAIL}', 'color': '${RulesGraphColours.FAIL}' } },
      { selector: 'edge[label = "CONTINUE"]', style: { 'line-color': '${RulesGraphColours.CONTINUE}', 'target-arrow-color': '${RulesGraphColours.CONTINUE}', 'color': '${RulesGraphColours.CONTINUE}' } },
      { selector: '.faded, .search-faded', style: { 'opacity': 0.15 } },
      { selector: 'node:selected, node.search-match', style: {
        'border-width': 5, 'border-color': '${RulesGraphColours.SELECTED}' } },
      { selector: 'node.onpath', style: { 'border-width': 6, 'border-color': '${RulesGraphColours.HIGHLIGHT}' } },
      { selector: 'edge.onpath', style: { 'width': 6, 'z-index': 10 } },
      { selector: 'node.sim-fail', style: { 'background-color': '${RulesGraphColours.SIMULATION_FAIL}' } },
      { selector: 'node.sim-pass', style: { 'background-color': '${RulesGraphColours.SIMULATION_PASS}' } },
      { selector: 'node.search-match', style: {
        'opacity': 1, 'z-index': 20, 'border-width': 5, 'border-color': '${RulesGraphColours.SELECTED}' } },
    ],
  });

  let currentTree;

  function runLayout() {
    cy.layout({ name: 'dagre', rankDir: 'TB', nodeSep: 40, rankSep: 70, edgeSep: 20 }).run();
    cy.fit(undefined, 30);
  }

  function showTree(name) {
    currentTree = data.trees.find(t => t.name === name);
    cy.elements().remove();
    cy.add(currentTree.nodes.map(node => ({ group: 'nodes', data: graphNodeData(node) })));
    cy.add(currentTree.edges.map((e, i) => ({ group: 'edges', data: {
      id: 'e' + i, source: e.from, target: e.to, label: e.label } })));
    runLayout();
    showTreeOverview();
  }

  function showTreeOverview() {
    panelContent.innerHTML = '';
  }

  const KIND_NAMES = { RULE_SET: 'Rule Set', CONTEXT_UPDATER: 'Context Updater', OUTCOME: 'Outcome' };
  function nodeStatusHtml(node) {
    const tags = nodeTags(node);
    return tags.length ? nodeStatusLabel(node, tags.map(tag => tag.html), ', ') : esc(node.title);
  }

  const nodeLink = node => sourceHtmlLink(nodeStatusHtml(node), node.sourcePath);
  const nodeById = id => currentTree.nodes.find(x => x.id === id);
  const showsFailureReasons = status => data.statuses[status]?.hasFailureReasons === true;
  const enumHtml = value => '<code>' + esc(value) + '</code>';

  function outcomePreviewHtml(outcome, reasons, inTrace = false) {
    const status = '<p class="card-status"><b>Service status:</b> <code class="graph-status-name">' +
      esc(outcome.status) + '</code></p>';
    const meta = data.statuses[outcome.status];
    if (!meta) return status + '<p>Card preview unavailable.</p>';

    const serviceName = orderedTrees.find(tree => tree.name === meta.service)?.fullName || meta.service;
    const tag = statusTagFor(outcome.status);
    const outcomeText = '<p><b>Outcome:</b> ' + esc(serviceName) + ' &ndash; ' + tag.html + '</p>';
    const unavailable = () => {
      const heading = inTrace ? '<h3>' + tag.html + '</h3>' : '';
      return heading + status + outcomeText +
        '<p class="card-warning">The UI does not recognise this service status. Frontend work is still needed to display it.</p>' +
        outcomeFooterHtml(outcome, reasons, false);
    };

    let preview;
    try {
      StatusCardPreview.graphServiceResult(outcome, reasons, data.statuses);
      preview = statusCardPreview(outcome, reasons);
    } catch (error) {
      if (isUnsupportedUiStatus(error, outcome) ||
          error.message === 'No eligibility card for service: ' + meta.service) return unavailable();
      throw error;
    }

    const template = document.createElement('template');
    template.innerHTML = preview || '';
    const heading = template.content.querySelector('.sas-card__head h3');
    // Older UI exports can render a card with an empty heading for an unsupported service.
    if (heading && !heading.textContent.trim()) return unavailable();

    const hasCard = !!template.content.querySelector('.status-card-preview');
    const body = hasCard ? preview : outcomeText + '<p class="muted">The UI deliberately shows no card for this outcome.</p>';
    return status + body + (hasCard ? unrecognisedReasonsHtml(outcome, reasons) : '') +
      outcomeFooterHtml(outcome, reasons, hasCard);
  }

  function unrecognisedReasonsHtml(outcome, reasons) {
    if (!showsFailureReasons(outcome.status)) return '';
    const failureReasons = [...new Set(outcome.failureReasons?.length ? outcome.failureReasons : reasons)];
    const unrecognised = failureReasons.filter(reason => !data.uiFailureReasons.includes(reason));
    if (!unrecognised.length) return '';
    return '<p class="card-warning">The UI does not recognise ' + unrecognised.map(enumHtml).join(', ') +
      '. Frontend work is still needed to display ' + (unrecognised.length === 1 ? 'it' : 'them') + '.</p>';
  }

  function outcomeFooterHtml(outcome, reasons, hasCard = true) {
    const failureReasons = [...new Set(outcome.failureReasons?.length ? outcome.failureReasons : reasons)];
    if (showsFailureReasons(outcome.status) && failureReasons.length) {
      const label = failureReasons.length === 1 ? 'Failure reason' : 'Failure reasons';
      return '<p class="card-action"><b>' + label + ':</b> ' + failureReasons.map(enumHtml).join(', ') + '</p>';
    }
    if (!hasCard) return '';

    try {
      return statusActionPreview(outcome);
    } catch (error) {
      if (error.message.startsWith('Missing UI action label: ') ||
          error.message === 'Missing UI action mapping: ' + outcome.status) {
        return '<p class="card-action"><b>Action:</b> Not implemented in the UI.</p>';
      }
      throw error;
    }
  }

  const cardHtml = (outcome, reasons) => '<div class="trace-outcomes"><div class="result">' +
    outcomePreviewHtml(outcome, reasons) + '</div></div>';

  const ruleLink = r => sourceTextLink(r.description, r.sourcePath);
  const updaterFor = route => route.label === 'PASS' ? route.ruleSet.onPass : route.ruleSet.onFail;
  const routeCause = (route, rule) => nodeLink(route.ruleSet) + ' ' + badge(route.label) + (rule ? ' – ' + ruleLink(rule) : '');

  // Shows each distinct card once, listing every route (and rule) that leads to it above the card.
  function distinctCardsHtml(entries) {
    const groups = new Map();
    entries.forEach(({ html, cause }) => {
      const group = groups.get(html) || groups.set(html, { causes: new Set() }).get(html);
      group.causes.add(cause);
    });
    return [...groups].map(([html, g]) =>
      '<div class="route"><ul>' + [...g.causes].map(c => '<li>' + c + '</li>').join('') + '</ul>' + html + '</div>').join('');
  }

  // The rule sets (and the PASS/FAIL branch) that lead to a node, looking through context updater nodes.
  function routesInto(id) {
    return currentTree.edges.filter(e => e.to === id).flatMap(e => {
      const source = nodeById(e.from);
      return source.kind === 'CONTEXT_UPDATER' ? routesInto(source.id) : [{ ruleSet: source, label: e.label }];
    });
  }

  function reasonText(reason) {
    const rules = [...new Map(currentTree.nodes.flatMap(n => n.rules)
      .filter(r => r.failureReason === reason).map(r => [r.className, r])).values()];
    return rules.length ? rules.map(rule => sourceTextLink(
      rule.description.replace(/^FAIL if\s+/i, ''), rule.sourcePath)).join(' or ') : esc(reason);
  }

  const updaterOutcomeHtml = o =>
    (o.failureReasons.length ? '<p>When ' + o.failureReasons.map(reasonText).join(' and ') + '</p>' : '') + cardHtml(o, []);

  // The distinct cards set by the context updaters on the routes into a node.
  function updaterCardsHtml(routes) {
    return distinctCardsHtml(routes.flatMap(route => (updaterFor(route)?.outcomes || []).map(o =>
      ({ html: updaterOutcomeHtml(o), cause: routeCause(route) }))));
  }

  // Each distinct card a context updater node can set, shown once however many routes lead to it.
  function distinctUpdaterCardsHtml(routes) {
    const outcomes = new Map();
    routes.forEach(route => (updaterFor(route)?.outcomes || []).forEach(o =>
      outcomes.set(JSON.stringify([o.status, o.failureReasons]), o)));
    return [...outcomes.values()].map(updaterOutcomeHtml).join('');
  }

  function outcomeCardsHtml(n) {
    const routes = routesInto(n.id);
    if (data.statuses[n.id]) {
      const outcome = { status: n.id };
      const failureRoutes = routes.filter(r =>
        r.label === 'FAIL' && r.ruleSet.rules.some(rule => rule.failureReason));
      if (!failureRoutes.length || !showsFailureReasons(n.id)) return cardHtml(outcome, []);

      const ruleSetGroups = new Map();
      failureRoutes.forEach(route => {
        const rulesWithFailureReasons = route.ruleSet.rules.filter(rule => rule.failureReason);
        const combinations = route.ruleSet.rulesAreMutuallyExclusive
          ? [[], ...rulesWithFailureReasons.map(rule => [rule])]
          : rulesWithFailureReasons.reduce(
            (subsets, rule) => subsets.concat(subsets.map(subset => [...subset, rule])),
            [[]]);
        const cards = new Map();
        combinations.slice(1).forEach(rules => {
          const failureReasons = [...new Set(rules.map(rule => rule.failureReason))].sort();
          const renderedCard = cardHtml(outcome, failureReasons);
          const card = cards.get(renderedCard) || { renderedCard, conditions: new Map() };
          card.conditions.set(JSON.stringify(rules.map(rule => rule.className).sort()), rules);
          cards.set(renderedCard, card);
        });

        const cardList = [...cards.keys()].sort();
        const key = JSON.stringify(cardList);
        const group = ruleSetGroups.get(key) || {
          cards: new Map(cardList.map(renderedCard => [renderedCard, { renderedCard, conditions: new Map() }])),
        };
        cards.forEach((card, renderedCard) => {
          const groupedCard = group.cards.get(renderedCard);
          card.conditions.forEach((rules, condition) =>
            groupedCard.conditions.set(route.ruleSet.id + ':' + condition, { ruleSet: route.ruleSet, rules }));
        });
        ruleSetGroups.set(key, group);
      });

      return [...ruleSetGroups.values()].map(({ cards }) => {
        const cardsHtml = [...cards.values()].map(({ renderedCard, conditions: cardConditions }) => {
          const triggers = [...cardConditions.values()].map(({ ruleSet, rules }) =>
            '<li>' + nodeLink(ruleSet) + ': ' + rules.map(ruleLink).join(' and ') + '</li>').join('');
          return '<div class="route"><p>Shown when these rules fail:</p><ul>' + triggers + '</ul>' +
            renderedCard + '</div>';
        }).join('');
        return cardsHtml;
      }).join('');
    }
    const updaterCards = updaterCardsHtml(routes);
    if (updaterCards) return updaterCards;
    const earlier = new Map();
    cy.getElementById(n.id).predecessors('edge').forEach(e => {
      const source = nodeById(e.source().id());
      if (source.kind !== 'RULE_SET') return;
      (updaterFor({ ruleSet: source, label: e.data('label') })?.outcomes || []).forEach(o => earlier.set(o.status, o));
    });
    if (!earlier.size) return '<p class="muted">Keeps the status from earlier in the tree; no status is set on the way here.</p>';
    return '<p class="muted">Keeps the status set earlier in the tree, so it could be any of these:</p>' +
      [...earlier.values()].map(o => cardHtml(o, [])).join('');
  }
  function showNode(id) {
    const n = nodeById(id);
    let html = '<p class="muted kind">' + esc(KIND_NAMES[n.kind] || n.kind) +
      '</p><h2 class="graph-status-label">' + nodeLink(n) + '</h2>';
    if (n.kind === 'RULE_SET') {
      html += '<h3>Rules</h3>';
      html += n.rules.length === 0 ? '<p>(no rules – always PASS)</p>' :
        '<ul>' + n.rules.map(r => '<li>' + sourceTextLink(r.description, r.sourcePath) + '</li>').join('') + '</ul>';
    }
    if (n.kind === 'OUTCOME') html += '<h3>Cards</h3>' + outcomeCardsHtml(n);
    if (n.kind === 'CONTEXT_UPDATER') {
      const updaterCards = distinctUpdaterCardsHtml(routesInto(n.id));
      if (updaterCards) html += '<h3>Cards</h3>' + updaterCards;
    }
    const node = cy.getElementById(id);
    const inc = node.incomers('edge').map(e => nodeLink(nodeById(e.source().id())));
    const out = node.outgoers('edge').map(e => '<b>' + esc(e.data('label')) + '</b> → ' + nodeLink(nodeById(e.target().id())));
    if (inc.length) html += '<h3>Reached from</h3><ul>' + inc.map(s => '<li>' + s + '</li>').join('') + '</ul>';
    if (out.length) html += '<h3>Leads to</h3><ul>' + out.map(s => '<li>' + s + '</li>').join('') + '</ul>';
    panelContent.innerHTML = html;
  }

  function highlightPathsTo(node) {
    const path = node.predecessors().union(node);
    cy.elements().addClass('faded');
    path.removeClass('faded');
  }

  function clearHighlight() {
    cy.elements().removeClass('faded onpath sim-pass sim-fail');
    cy.$(':selected').unselect();
  }

  function selectNode(node) {
    clearHighlight();
    node.select();
    highlightPathsTo(node);
    showNode(node.id());
  }

  const normalizeSearch = text => (text ?? '')
    .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
    .toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();

  function findTreeMatches(nodes, query) {
    const words = query.split(' ');
    return nodes.filter(node => {
      const fields = [node.title, cy.getElementById(node.id).data('label'), node.id,
        ...node.rules.flatMap(rule => [rule.description, rule.failureReason, rule.className])];
      return fields.some(field => {
        const text = normalizeSearch(field);
        return text.includes(query) || words.every(word => text.includes(word));
      });
    });
  }

  function clearSearchHighlight() {
    cy.elements().removeClass('search-match search-faded');
    searchStatus.textContent = '';
  }

  function resetSearch() {
    clearSearchHighlight();
    searchInput.value = '';
  }

  function applySearch() {
    clearSearchHighlight();
    const query = normalizeSearch(searchInput.value);
    if (!query) return;
    const matches = findTreeMatches(currentTree.nodes, query);
    if (!matches.length) {
      searchStatus.textContent = 'No match in this tree.';
      return;
    }
    cy.elements().addClass('search-faded');
    matches.forEach(match => cy.getElementById(match.id).removeClass('search-faded').addClass('search-match'));
    searchStatus.textContent = matches.length + (matches.length === 1 ? ' matching node.' : ' matching nodes.');
  }

  searchInput.addEventListener('input', () => {
    if (!simMode && normalizeSearch(searchInput.value)) {
      clearHighlight();
      showTreeOverview();
    }
    applySearch();
  });

  // ---------- Simulation ----------
  // Mirrors RuleSetNode.eval / RulesEngine.execute: a RuleSet PASSes only if none of its rules FAIL,
  // then follows the PASS/FAIL edge (via its context updater, if any) until an outcome is reached.
  // Rule results are keyed by rule class, so a rule shared by several RuleSets has a single result.
  const simCheckbox = document.getElementById('simulate');
  const failing = new Set();
  let simMode = false;
  let simTarget = null;

  function simulate() {
    const byId = new Map(currentTree.nodes.map(n => [n.id, n]));
    const outEdges = id => currentTree.edges.filter(e => e.from === id);
    const incoming = new Set(currentTree.edges.map(e => e.to));
    const root = currentTree.nodes.find(n => !incoming.has(n.id)) || currentTree.nodes[0];
    const steps = [];
    const pathEdges = [];
    let id = root.id;
    let lastUpdater = null;
    let guard = 0;
    while (id && guard++ < 200) {
      const n = byId.get(id);
      let edge;
      if (n.kind === 'RULE_SET') {
        const failed = n.rules.filter(r => failing.has(r.className));
        const status = failed.length ? 'FAIL' : 'PASS';
        steps.push({ node: n, status: status, failed: failed });
        if (id === simTarget) break;
        const updater = status === 'PASS' ? n.onPass : n.onFail;
        if (updater) lastUpdater = updater;
        edge = outEdges(id).find(e => e.label === status);
      } else if (n.kind === 'CONTEXT_UPDATER') {
        steps.push({ node: n });
        if (id === simTarget) break;
        edge = outEdges(id).find(e => e.label === 'CONTINUE');
      } else {
        steps.push({ node: n });
        break;
      }
      if (!edge) break;
      pathEdges.push(edge);
      id = edge.to;
    }
    return { steps: steps, pathEdges: pathEdges, lastUpdater: lastUpdater };
  }

  function findRuleFailuresForNode(targetId) {
    const nodes = new Map(currentTree.nodes.map(n => [n.id, n]));
    const outgoingEdges = new Map();
    currentTree.edges.forEach(edge => {
      const edges = outgoingEdges.get(edge.from) || [];
      edges.push(edge);
      outgoingEdges.set(edge.from, edges);
    });
    const incoming = new Set(currentTree.edges.map(e => e.to));
    const root = currentTree.nodes.find(n => !incoming.has(n.id)) || currentTree.nodes[0];

    function searchPath(nodeId, passedRules, failureConstraints, visitedNodes) {
      if (visitedNodes.has(nodeId)) return null;
      if (nodeId === targetId) {
        const requiredFailures = new Set([...failing].filter(rule => !passedRules.has(rule)));
        for (const rulesThatCanFail of failureConstraints) {
          if (!rulesThatCanFail.some(rule => requiredFailures.has(rule))) {
            requiredFailures.add(rulesThatCanFail.find(rule => !passedRules.has(rule)));
          }
        }
        return requiredFailures;
      }
      const node = nodes.get(nodeId);
      if (!node) return null;
      const nextVisitedNodes = new Set(visitedNodes).add(nodeId);
      const edges = [...(outgoingEdges.get(nodeId) || [])];
      const preferred = node.rules.some(r => failing.has(r.className)) ? 'FAIL' : 'PASS';
      edges.sort((a, b) => (a.label === preferred ? -1 : 0) - (b.label === preferred ? -1 : 0));
      for (const edge of edges) {
        let nextPassedRules = passedRules;
        let nextFailureConstraints = failureConstraints;
        if (node.kind === 'RULE_SET') {
          const rules = node.rules.map(r => r.className);
          if (edge.label === 'PASS') {
            nextPassedRules = new Set([...passedRules, ...rules]);
          } else if (edge.label === 'FAIL' && rules.length) {
            nextFailureConstraints = [...failureConstraints, rules];
          } else {
            continue;
          }
          if (nextFailureConstraints.some(rulesThatCanFail => rulesThatCanFail.every(rule => nextPassedRules.has(rule)))) continue;
        } else if (node.kind !== 'CONTEXT_UPDATER' || edge.label !== 'CONTINUE') {
          continue;
        }
        const result = searchPath(edge.to, nextPassedRules, nextFailureConstraints, nextVisitedNodes);
        if (result) return result;
      }
      return null;
    }

    return root ? searchPath(root.id, new Set(), [], new Set()) : null;
  }

  function badge(status) {
    if (!status) return '<span class="badge na">not reached</span>';
    return '<span class="badge ' + status.toLowerCase() + '">' + status + '</span>';
  }

  // Updaters whose outcomes all declare failure reasons resolve to the outcome matching the reasons of the rules failed on the path.
  function resolveOutcomes(res) {
    const last = res.steps[res.steps.length - 1];
    if (data.statuses[last.node.id]) return [{ status: last.node.id }];
    const outcomes = res.lastUpdater?.outcomes || [];
    if (outcomes.length < 2 || !outcomes.every(o => o.failureReasons.length)) return outcomes;
    const selectable = new Set(outcomes.flatMap(o => o.failureReasons));
    const failed = new Set(res.steps.flatMap(s => s.failed || []).map(r => r.failureReason).filter(r => selectable.has(r)));
    const matches = outcomes.filter(o => o.failureReasons.length === failed.size && o.failureReasons.every(r => failed.has(r)));
    return matches.length === 1 ? matches : outcomes;
  }

  function resultHtml(res) {
    const last = res.steps[res.steps.length - 1];
    if (!last || last.node.kind !== 'OUTCOME') return '<div class="result">No outcome reached</div>';
    const outcomes = resolveOutcomes(res);
    let html = '<div class="result">';
    if (!outcomes.length) return html + '<p>No status was set, so a card cannot be previewed.</p></div>';
    if (outcomes.length > 1) {
      html;
    }
    const previousRuleSet = res.steps.filter(s => s.node.kind === 'RULE_SET').pop();
    const reasons = (previousRuleSet?.failed || []).map(r => r.failureReason).filter(Boolean);
    return html + outcomes.map(o => outcomePreviewHtml(o, reasons, true)).join('') + '</div>';
  }

  function failureDescription(rules) {
    return 'Failed because ' + rules.map(rule => rule.description.replace(/^FAIL if\s+/i, '')).join('; ');
  }

  function traceStepHtml(step, res) {
    if (step.node.kind === 'RULE_SET') {
      if (step.failed.length) return step.failed.map(rule =>
        '<li>' + sourceTextLink(failureDescription([rule]), rule.sourcePath) + ' ' + badge('FAIL') + '</li>').join('');
      const description = 'Passed because ' + step.node.title.replace(/^PASS if\s+/i, '');
      return '<li>' + sourceTextLink(description, step.node.sourcePath) + ' ' + badge('PASS') + '</li>';
    }
    if (step.node.kind === 'CONTEXT_UPDATER') {
      return '<li class="trace-update">' + nodeStatusHtml(step.node) + ' ' + badge('UPDATE') + '</li>';
    }
    const outcomeCount = resolveOutcomes(res).length;
    return '<li><div class="trace-outcomes"><b>' + (outcomeCount > 1 ? 'Outcomes' : 'Outcome') + '</b>' +
      resultHtml(res) + '</div></li>';
  }

  function renderSim(message = '') {
    const res = simulate();
    const statusById = new Map(res.steps.filter(s => s.status).map(s => [s.node.id, s.status]));

    cy.elements().removeClass('faded onpath sim-pass sim-fail');
    cy.$(':selected').unselect();
    cy.elements().addClass('faded');
    res.steps.forEach(s => cy.getElementById(s.node.id).removeClass('faded').addClass('onpath'));
    res.pathEdges.forEach(e => cy.getElementById('e' + currentTree.edges.indexOf(e)).removeClass('faded').addClass('onpath'));
    statusById.forEach((status, nodeId) => cy.getElementById(nodeId).addClass(status === 'PASS' ? 'sim-pass' : 'sim-fail'));

    let html = (message ? '<p role="status">' + esc(message) + '</p>' : '') +
      '<div class="simulation-actions"><button data-sim="all-pass">Show all PASS</button>' +
      '<button data-sim="all-fail">Show all FAIL</button><button data-sim="copy">Copy link to path</button></div>' +
      '<h2>Selected path</h2><ol class="trace">' +
      res.steps.map(s => traceStepHtml(s, res)).join('') + '</ol>' +
      '<h3>Rules</h3>' +
      '<p>You can change the selected path by clicking on the &#39;Pass&#39; and &#39;Fail&#39; buttons to the left of the rules.</p>';

    currentTree.nodes.filter(n => n.kind === 'RULE_SET').forEach(n => {
      const status = statusById.get(n.id);
      html += '<div class="sim-group ' + (status ? 'visited' : 'skipped') + '" id="sim-' + esc(n.id) + '">' +
        '<h4><span>' + sourceTextLink(n.title, n.sourcePath) + '</span>' + badge(status) + '</h4>';
      if (n.rules.length === 0) html += '<div class="muted" style="font-size:12px">(no rules – always PASS)</div>';
      n.rules.forEach(r => {
        const fail = failing.has(r.className);
        html += '<div class="sim-rule"><button class="' + (fail ? 'fail' : 'pass') + '" data-rule="' + esc(r.className) + '">' +
          (fail ? 'FAIL' : 'PASS') + '</button><span>' +
          (r.sourcePath ? '<a href="' + esc(r.sourcePath) + '" target="_blank" rel="noopener noreferrer">' +
            esc(r.description) + '</a>' : esc(r.description)) + '</span></div>';
      });
      html += '</div>';
    });
    panelContent.innerHTML = html;
    updateUrl();
  }

  function allRuleClasses() {
    return [...new Set(currentTree.nodes.flatMap(n => n.rules.map(r => r.className)))];
  }

  function updateUrl() {
    const params = new URLSearchParams();
    params.set('tree', currentTree.name);
    if (simMode) params.set('sim', '1');
    if (failing.size) params.set('fail', [...failing].sort().join(','));
    if (simMode && simTarget) params.set('target', simTarget);
    history.replaceState(null, '', location.pathname + '#' + params.toString());
  }

  function handleSimulationClick(evt) {
    const ruleBtn = evt.target.closest('[data-rule]');
    if (ruleBtn) {
      const rule = ruleBtn.getAttribute('data-rule');
      if (failing.has(rule)) failing.delete(rule); else failing.add(rule);
      simTarget = null;
      renderSim();
      return;
    }
    const action = evt.target.closest('[data-sim]');
    if (!action) return;
    evt.preventDefault();
    const kind = action.getAttribute('data-sim');
    if (kind === 'all-pass') { simTarget = null; failing.clear(); renderSim(); }
    if (kind === 'all-fail') { simTarget = null; allRuleClasses().forEach(r => failing.add(r)); renderSim(); }
    if (kind === 'copy') {
      navigator.clipboard.writeText(location.href).then(() => { action.textContent = 'Copied!'; });
    }
  }
  panel.addEventListener('click', handleSimulationClick);

  function updateSimMode(on) {
    simMode = on;
    simCheckbox.checked = on;
  }

  function setSimMode(on) {
    updateSimMode(on);
    if (on) {
      renderSim();
    } else {
      simTarget = null;
      clearHighlight();
      showTree(currentTree.name);
      updateUrl();
    }
    applySearch();
  }
  simCheckbox.addEventListener('change', evt => setSimMode(evt.target.checked));

  function scrollToSimulationRule(id) {
    document.getElementById('sim-' + id)?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  cy.on('tap', 'node', evt => {
    if (simMode) {
      const target = evt.target.id();
      const currentPath = simulate().steps.some(step => step.node.id === target);
      const node = nodeById(target);
      if (currentPath) {
        if (node.rules.length) {
          const allFailing = node.rules.every(rule => failing.has(rule.className));
          node.rules.forEach(rule => {
            if (allFailing) failing.delete(rule.className); else failing.add(rule.className);
          });
          simTarget = null;
          renderSim();
        }
      } else {
        const result = findRuleFailuresForNode(target);
        if (!result) {
          renderSim('No consistent simulation path reaches this node.');
          panel.scrollTop = 0;
          return;
        }
        failing.clear();
        result.forEach(rule => failing.add(rule));
        simTarget = null;
        renderSim();
      }
      scrollToSimulationRule(target);
      return;
    }
    resetSearch();
    selectNode(evt.target);
  });
  cy.on('tap', evt => {
    if (evt.target === cy && !simMode) { resetSearch(); clearHighlight(); }
  });

  document.getElementById('fit').addEventListener('click', () => cy.fit(undefined, 30));
  document.getElementById('return-home').addEventListener('click', goHome);
  document.getElementById('reset').addEventListener('click', () => {
    resetSearch();
    if (simMode) setSimMode(false); else clearHighlight();
  });
  togglePanelButton.addEventListener('click', () => {
    const expanded = panel.classList.toggle('expanded');
    togglePanelButton.setAttribute('aria-expanded', String(expanded));
    togglePanelButton.textContent = expanded ? 'Narrow panel' : 'Expand panel';
  });

  function openTree(name) {
    document.body.classList.remove('home');
    cy.resize();
    failing.clear();
    resetSearch();
    updateSimMode(false);
    clearHighlight();
    showTree(name);
    const tree = data.trees.find(t => t.name === name);
    const heading = name === 'CAS2' ? 'Short-term accommodation (CAS2)' :
      (name === 'CAS1' || name === 'CAS3') && tree.fullName ? tree.fullName + ' (' + name + ')' :
        name + (tree.fullName ? ' – ' + tree.fullName : '');
    const hasContextUpdaters = tree.nodes.some(node => node.kind === 'CONTEXT_UPDATER');
    treeHeading.innerHTML = '<h1>' + esc(heading) + '</h1>' +
      (tree.description ? '<p class="muted">' + esc(tree.description) + '</p>' : '') +
      '<h3>How to read this graph</h3>' +
      '<p>There are ' + (hasContextUpdaters ? '3' : '2') + ' types of nodes:</p>' +
      '<ul><li>Blue nodes are <strong>rule sets</strong>. Select a rule set to see details of its rules, as well as the previous and next rule sets.</li>' +
      '<li>Nodes with green borders are <strong>outcomes</strong> for the selected rule sets.</li>' +
      (hasContextUpdaters ? '<li>Nodes with yellow borders <strong>update the current status</strong> before evaluation continues.</li>' : '') + '</ul>' +
      '<p>Where available, status labels and fill colours match the UI status card tags.</p>' +
      '<p>When a node is selected, the panel below shows a link to the corresponding rules in GitHub.</p>';
    treeExplanation.innerHTML = tree.explanation ?
      (tree.explanation.scenarioChangeDate ? '<p class="explanation-warning"><strong>This Explanation may be out of date.</strong> ' +
        'The scenario CSVs were last changed on ' + esc(tree.explanation.scenarioChangeDate) +
        ', after the Explanation date.</p>' : '') +
      '<details><summary>Architecture decision record (' + esc(tree.explanation.date) + ')</summary><div class="explanation-content">' +
        tree.explanation.html + '</div></details>' :
      '<p class="muted">No architecture decision record is available for this tree.</p>';
    treeSelect.value = name;
    document.title = heading + ' – Eligibility rules graph';
    updateUrl();
  }

  function goHome() {
    resetSearch();
    updateSimMode(false);
    failing.clear();
    document.body.classList.add('home');
    document.title = 'Eligibility rules graphs';
    history.replaceState(null, '', location.pathname);
  }

  document.getElementById('tree-cards').innerHTML = orderedTrees.map(t => {
    return '<button class="tree-card" data-tree="' + esc(t.name) + '"><h2>' + esc(t.name) + '</h2>' +
      '<p class="full-name">' + esc(t.fullName) + '</p><p>' + esc(t.description) + '</p>' +
      (t.explanation?.scenarioChangeDate ? '<p class="explanation-warning"><strong>This Explanation may be out of date.</strong></p>' : '') +
      '<p class="muted">' + t.nodes.filter(n => n.kind === 'RULE_SET').length + ' rule sets, ' +
      t.nodes.filter(n => n.kind === 'OUTCOME').length + ' outcomes</p></button>';
  }).join('');
  document.getElementById('tree-cards').addEventListener('click', evt => {
    const card = evt.target.closest('[data-tree]');
    if (card) openTree(card.getAttribute('data-tree'));
  });
  orderedTrees.forEach(t => treeSelect.add(new Option(t.name + (t.fullName ? ' – ' + t.fullName : ''), t.name)));
  treeSelect.addEventListener('change', evt => openTree(evt.target.value));

  const params = new URLSearchParams(location.hash ? location.hash.substring(1) : location.search);
  const initial = params.get('tree');
  if (data.trees.some(t => t.name === initial)) {
    openTree(initial);
    (params.get('fail') || '').split(',').filter(Boolean).forEach(r => failing.add(r));
    if (params.get('sim') === '1') setSimMode(true); else updateUrl();
  } else {
    goHome();
  }
</script>
</body>
</html>
  """.trimIndent()
}
