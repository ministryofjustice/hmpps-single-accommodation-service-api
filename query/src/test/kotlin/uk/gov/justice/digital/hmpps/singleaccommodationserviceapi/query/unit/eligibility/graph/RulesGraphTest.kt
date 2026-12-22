package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.graph

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1StartContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoActiveApplicationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CrsNotLiveRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1TreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DefaultRuleSetEvaluator
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.GraphEdge
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.GraphNodeKind
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RulesGraphHtmlRenderer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RulesGraphMarkdownRenderer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RulesGraphWalker
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.TreeExplanation
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.loadScenarioChangeDates
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.loadTreeExplanations
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildEligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.StubContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.StubRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.StubRuleSet
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

class RulesGraphTest {

  private val engine = RulesEngine(DefaultRuleSetEvaluator())
  private val treeInfo = buildEligibilityTreeInfo(id = "CAS1")
  private val builder = DecisionTreeBuilder<DomainData, EligibilityTreeResultStatus>(engine, treeInfo)
  private val cas1Builder = DecisionTreeBuilder<DomainData, Cas1TreeStatus>(engine, treeInfo)

  @Nested
  inner class TreeExplanationTests {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `uses the declared date for the matching tree and renders markdown safely`() {
      Files.writeString(
        directory.resolve("cas1-tree-explanation.md"),
        """
          # Latest
          Date: 2026-11-22

          | A | B |
          |---|---|
          | 1 | 2 |

          <script>alert(1)</script>
        """.trimIndent(),
      )
      Files.writeString(directory.resolve("cas2-tree-explanation.md"), "# CAS2\nDate: 2026-01-01")
      val root = builder.confirmed()
      val graphs = listOf("CAS1", "CAS2", "CAS3").map { RulesGraphWalker().walk(it, root) }

      val html = RulesGraphHtmlRenderer.render(graphs, loadTreeExplanations(directory))
      val json = html.substringAfter("""<script type="application/json" id="graph-data">""").substringBefore(
        "</script>",
      )
      val trees = JsonMapper.builder().build().readTree(json)["trees"]

      assertThat(trees[0]["explanation"]["date"].asText()).isEqualTo("2026-11-22")
      assertThat(trees[0]["explanation"]["html"].asText())
        .contains("<h1>Latest</h1>", "<table>", "&lt;script&gt;alert(1)&lt;/script&gt;")
        .doesNotContain("<script>")
      assertThat(trees[1]["explanation"]["html"].asText()).contains("<h1>CAS2</h1>")
      assertThat(trees[2]["explanation"].isNull).isTrue()
      assertThat(html).contains(
        """<div id="tree-explanation" class="explanation"></div><div id="panel-content"></div>""",
        "No architecture decision record is available for this tree.",
        "treeExplanation.innerHTML = tree.explanation ?",
      )
    }

    @Test
    fun `renders the master ADR safely in an expandable section beneath the tree cards`() {
      val graphs = listOf(RulesGraphWalker().walk("CAS1", builder.confirmed()))
      val markdown = """
        # Master ADR

        | A | B |
        |---|---|
        | 1 | 2 |

        <script>alert(1)</script>
      """.trimIndent()
      val html = RulesGraphHtmlRenderer.render(graphs, emptyMap(), masterAdr = markdown)
      val json = html.substringAfter("""<script type="application/json" id="graph-data">""").substringBefore(
        "</script>",
      )
      val adr = JsonMapper.builder().build().readTree(json)["masterAdr"].asText()

      assertThat(adr).contains("<h1>Master ADR</h1>", "<table>", "&lt;script&gt;alert(1)&lt;/script&gt;")
        .doesNotContain("<script>")
      assertThat(html).contains(
        """<div id="internal-tree-cards"></div>
  </div>
  <div id="master-explanation" class="explanation"></div>""",
        "<details><summary>Architecture decision record</summary><div class=\"explanation-content\">",
      )
    }

    @Test
    fun `rejects invalid Explanation dates and dated filenames`() {
      Files.writeString(directory.resolve("cas1-tree-explanation.md"), "Date: 2026-02-30")
      assertThatThrownBy { loadTreeExplanations(directory) }.isInstanceOf(IllegalArgumentException::class.java)

      Files.writeString(directory.resolve("cas1-tree-explanation.md"), "Date: 2026-01-01")
      Files.writeString(directory.resolve("cas2-tree-explanation-2026-01-02.md"), "Date: 2026-01-01")
      assertThatThrownBy { loadTreeExplanations(directory) }
        .isInstanceOf(IllegalArgumentException::class.java)
        .hasMessageContaining("Invalid tree explanation filename")
    }

    @Test
    fun `compares the latest matching committed CSV change with each Explanation date`() {
      git("init", "--quiet")
      git("config", "user.name", "Graph test")
      git("config", "user.email", "graph-test@example.com")
      val resources = Files.createDirectories(directory.resolve("query/src/test/resources"))
      Files.writeString(resources.resolve("cas1-eligibility-scenarios.csv"), "original")
      Files.writeString(resources.resolve("cas2-eligibility-scenarios.csv"), "original")
      git("add", ".")
      commit("2026-01-01")
      Files.writeString(resources.resolve("cas1-application-scenarios.csv"), "application")
      git("add", ".")
      commit("2026-01-03")
      Files.writeString(resources.resolve("cas2-eligibility-scenarios.csv"), "uncommitted")

      val dates = loadScenarioChangeDates(directory, setOf("CAS1", "CAS2", "CAS3"))
      assertThat(dates).containsExactlyInAnyOrderEntriesOf(
        mapOf("CAS1" to LocalDate.parse("2026-01-03"), "CAS2" to LocalDate.parse("2026-01-01")),
      )

      val graphs = listOf("CAS1", "CAS2", "CAS3").map { RulesGraphWalker().walk(it, builder.confirmed()) }
      val explanations = mapOf(
        "CAS1" to TreeExplanation(LocalDate.parse("2026-01-02"), "# CAS1"),
        "CAS2" to TreeExplanation(LocalDate.parse("2026-01-01"), "# CAS2"),
      )
      val html = RulesGraphHtmlRenderer.render(graphs, explanations, dates)
      val json = html.substringAfter("""<script type="application/json" id="graph-data">""").substringBefore(
        "</script>",
      )
      val trees = JsonMapper.builder().build().readTree(json)["trees"]
      assertThat(trees[0]["explanation"]["scenarioChangeDate"].asText()).isEqualTo("2026-01-03")
      assertThat(trees[1]["explanation"]["scenarioChangeDate"].isNull).isTrue()
      assertThat(trees[2]["explanation"].isNull).isTrue()
      assertThat(html).contains("This Explanation may be out of date.", "after the Explanation date.")

      val newerExplanation = RulesGraphHtmlRenderer.render(
        graphs,
        mapOf("CAS1" to TreeExplanation(LocalDate.parse("2026-01-04"), "# CAS1")),
        dates,
      )
      val newerJson =
        newerExplanation.substringAfter("""<script type="application/json" id="graph-data">""").substringBefore(
          "</script>",
        )
      val explanation =
        JsonMapper.builder().build().readTree(newerJson)["trees"][0]["explanation"]
      assertThat(explanation["scenarioChangeDate"].isNull).isTrue()
    }

    @Test
    fun `fetches history for shallow checkouts before comparing scenario dates`() {
      git("init", "--quiet")
      git("config", "user.name", "Graph test")
      git("config", "user.email", "graph-test@example.com")
      val resources = Files.createDirectories(directory.resolve("query/src/test/resources"))
      Files.writeString(resources.resolve("cas1-eligibility-scenarios.csv"), "original")
      git("add", ".")
      commit("2026-01-01")
      Files.writeString(directory.resolve("unrelated.txt"), "unrelated")
      git("add", ".")
      commit("2026-01-03")

      val clone = directory.resolve("shallow-clone")
      git("clone", "--quiet", "--depth=1", directory.toUri().toString(), clone.toString())
      assertThat(loadScenarioChangeDates(clone, setOf("CAS1")))
        .containsEntry("CAS1", LocalDate.parse("2026-01-01"))
    }

    private fun commit(date: String) {
      git("commit", "--quiet", "-m", "Scenario change", date = "${date}T12:00:00Z")
    }

    private fun git(vararg args: String, date: String? = null) {
      val command = ProcessBuilder(listOf("git", "-C", directory.toString()) + args).redirectErrorStream(true)
      if (date != null) {
        command.environment()["GIT_AUTHOR_DATE"] = date
        command.environment()["GIT_COMMITTER_DATE"] = date
      }
      val process = command.start()
      val output = process.inputStream.bufferedReader().use { it.readText() }
      check(process.waitFor() == 0) { "Git failed: $output" }
    }
  }

  @Nested
  inner class WalkerTests {
    @Test
    fun `markdown omits a class name for an inline ruleset`() {
      val outcome = builder.confirmed()
      val root = builder.ruleSet("Check eligibility", StubRule("FAIL if example"))
        .onPass(outcome)
        .onFail(outcome)
        .build()

      val markdown = RulesGraphMarkdownRenderer.render(listOf(RulesGraphWalker().walk("EXAMPLE", root)))

      assertThat(markdown).contains("**Check eligibility** (RuleSet)\n")
        .doesNotContain("**Check eligibility** (RuleSet) ``")
    }

    @Test
    fun `both renderers label an empty ruleset with its name and explain why it passes`() {
      val ruleSet = StubRuleSet(rules = emptyList(), name = "Check eligibility")
      val root = builder.ruleSet(ruleSet)
        .onPass(builder.confirmed())
        .onFail(builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE))
        .build()
      val graph = RulesGraphWalker().walk("EXAMPLE", root)

      assertThat(RulesGraphMarkdownRenderer.render(listOf(graph)))
        .contains("<div style='text-align:left'>Check eligibility\n(no rules - always pass)</div>")
      assertThat(RulesGraphHtmlRenderer.render(listOf(graph)))
        .contains(""""label":"Check eligibility\n(no rules - always pass)"""")
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    @Suppress("CyclomaticComplexMethod")
    fun `shared updater has one continuation per destination`(sameDestination: Boolean) {
      val updater = StubContextUpdater()
      val confirmed = builder.confirmed()
      val fail = if (sameDestination) {
        confirmed
      } else {
        builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)
      }
      val root = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("example"))))
        .onPass(confirmed).applyContextUpdaterOnPass(updater)
        .onFail(fail).applyContextUpdaterOnFailure(updater)
        .build()

      val graph = RulesGraphWalker().walk("EXAMPLE", root)
      val updaterNodes = graph.nodes.filter { it.kind == GraphNodeKind.CONTEXT_UPDATER }
      assertThat(updaterNodes).hasSize(if (sameDestination) 1 else 2)
      updaterNodes.forEach { node ->
        val outgoing = graph.edges.filter { it.from == node.id }
        assertThat(outgoing).hasSize(1)
        assertThat(outgoing.single().branchKey).isEqualTo("CONTINUE")
      }
      assertThat(graph.edges.filter { it.to in updaterNodes.map { node -> node.id } }.map { it.branchKey })
        .containsExactlyInAnyOrder("PASS", "FAIL")
      assertThat(graph.edges.filter { it.branchKey == "CONTINUE" }.map { it.to })
        .containsExactlyInAnyOrderElementsOf(
          if (sameDestination) listOf("CAS1_confirmed") else listOf("CAS1_confirmed", "CAS1_NOT_ELIGIBLE"),
        )

      val markdown = RulesGraphMarkdownRenderer.render(listOf(graph))
      val continuationIndexes = graph.edges.withIndex().filter { it.value.branchKey == "CONTINUE" }.map { it.index }
      val linkedIndexes = continuationIndexes.joinToString(",")
      assertThat(markdown).contains("linkStyle $linkedIndexes stroke:#0088ff,stroke-width:2px")
      graph.edges.filter { it.branchKey == "CONTINUE" }.forEach { edge ->
        assertThat(markdown).contains("${edge.from} -->|CONTINUE| ${edge.to}")
      }
      val html = RulesGraphHtmlRenderer.render(listOf(graph))
      assertThat(html).contains("edge[branchKey = \"CONTINUE\"]")
      assertThat(html).contains("'line-color': '#0088ff', 'target-arrow-color': '#0088ff', 'color': '#0088ff'")
      assertThat(html)
        .contains("const currentPath = simulate().steps.some(step => step.node.id === target)")
        .contains("const allFailing = node.rules.every(rule => failing.has(rule.className))")
        .contains("const result = findRuleFailuresForNode(target)")
        .contains("scrollToSimulationRule(target);")
        .contains(
          "renderSim('No consistent simulation path reaches this node.');\n" +
            "          panel.scrollTop = 0;\n          return;",
        )
        .doesNotContain("simTarget = target;")
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `terminal context updater ends its branch as an outcome`(onPass: Boolean) {
      val updater = object : ContextUpdater<DomainData, EligibilityTreeResultStatus>() {
        override val terminalNode = true
        override val description = "Terminal updater"
        override fun toServiceResult(
          context: EvaluationContext<DomainData, EligibilityTreeResultStatus>,
        ) = EligibilityTreeResult(
          serviceStatus = Cas1TreeStatus.NOT_STARTED,
        )
      }
      val hidden = builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)
      val confirmed = builder.confirmed()
      val rootBuilder = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("example"))))
      val root = if (onPass) {
        rootBuilder
          .onPass(hidden).applyContextUpdaterOnPass(updater)
          .onFail(confirmed)
          .build()
      } else {
        rootBuilder
          .onPass(confirmed)
          .onFail(hidden).applyContextUpdaterOnFailure(updater)
          .build()
      }

      val graph = RulesGraphWalker().walk("EXAMPLE", root)

      val updaterNode = graph.nodes.single { it.title == updater.description }
      assertThat(updaterNode.kind).isEqualTo(GraphNodeKind.OUTCOME)

      val markdown = RulesGraphMarkdownRenderer.render(listOf(graph))
      assertThat(markdown).containsPattern("(?m)^ {2}class (.*,)?${updaterNode.id}(,.*)? outcomeNode$")
      assertThat(graph.nodes.map { it.title }).containsExactlyInAnyOrder(
        "ExampleEligibility",
        "Terminal updater",
        "Current status",
      )
      assertThat(graph.edges).containsExactlyInAnyOrder(
        GraphEdge("ExampleEligibility", updaterNode.id, if (onPass) "PASS" else "FAIL"),
        GraphEdge("ExampleEligibility", "CAS1_confirmed", if (onPass) "FAIL" else "PASS"),
      )
    }

    @Test
    fun `walk records PASS and FAIL edges and rules on RuleSet nodes`() {
      val pass = builder.confirmed()
      val fail = builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)
      val root = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("FAIL if example"))))
        .onPass(pass)
        .onFail(fail)
        .build()

      val graph = RulesGraphWalker().walk("EXAMPLE", root)

      assertThat(graph.treeName).isEqualTo("EXAMPLE")
      assertThat(graph.nodes.map { it.title }).containsExactlyInAnyOrder(
        "ExampleEligibility",
        "Current status",
        "Not eligible",
      )
      assertThat(graph.edges.map { "${it.from}->${it.branchKey}->${it.to}" }).containsExactlyInAnyOrder(
        "ExampleEligibility->PASS->CAS1_confirmed",
        "ExampleEligibility->FAIL->CAS1_NOT_ELIGIBLE",
      )
      val ruleSetNode = graph.nodes.single { it.kind == GraphNodeKind.RULE_SET }
      assertThat(ruleSetNode.rules).extracting<String> { it.className }.containsExactly("StubRule")
      assertThat(ruleSetNode.rules).extracting<String> { it.description }.containsExactly("FAIL if example")
    }

    @Test
    fun `walk records source paths from each class package`() {
      val root = cas1Builder
        .ruleSet(
          StubRuleSet(rules = listOf(Cas1NoActiveApplicationRule(), CrsNotLiveRule())),
        )
        .onPass(cas1Builder.confirmed())
        .onFail(cas1Builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE))
        .applyContextUpdaterOnFailure(Cas1StartContextUpdater())
        .build()

      val graph = RulesGraphWalker().walk("EXAMPLE", root)
      val ruleSetNode = graph.nodes.single { it.kind == GraphNodeKind.RULE_SET }

      assertThat(ruleSetNode.rules.map { it.sourcePath }).containsExactly(
        "$RULES_PATH/rules/Cas1NoActiveApplicationRule.kt",
        "$RULES_PATH/rules/CrsNotLiveRule.kt",
      )
      assertThat(ruleSetNode.onFailContextUpdater?.sourcePath).isEqualTo(
        "$RULES_PATH/contextupdaters/Cas1StartContextUpdater.kt",
      )

      val markdown = RulesGraphMarkdownRenderer.render(listOf(graph))
      assertThat(markdown)
        .contains(
          "[`Cas1NoActiveApplicationRule`](<%= github_file_url(" +
            "'query/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/" +
            "query/eligibility/domain/rules/Cas1NoActiveApplicationRule.kt') %>)",
          "[`Cas1StartContextUpdater`](<%= github_file_url(" +
            "'query/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/" +
            "query/eligibility/domain/contextupdaters/Cas1StartContextUpdater.kt') %>)",
          "[`RulesGraphColours`](<%= github_file_url(" +
            "'query/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/" +
            "query/eligibility/graph/RulesGraphColours.kt') %>)",
        )
        .doesNotContain("](../query/src/main/kotlin/")
    }

    @Test
    fun `shared outcome is a single node with two incoming edges`() {
      val confirmed = builder.confirmed()
      val eligibility = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("eligible")), name = "Eligibility"))
        .onPass(confirmed)
        .onFail(builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)).propagateContextOnFailure()
        .build()
      val upcoming = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("upcoming")), name = "Upcoming"))
        .onPass(confirmed)
        .onFail(eligibility).applyContextUpdaterOnFailure(StubContextUpdater())
        .build()

      val graph = RulesGraphWalker().walk("SHARED", upcoming)

      assertThat(graph.nodes.filter { it.title == "Current status" }).hasSize(1)
      val confirmedId = graph.nodes.single { it.title == "Current status" }.id
      assertThat(graph.edges.filter { it.to == confirmedId && it.branchKey == "PASS" }).hasSize(2)
    }

    @Test
    fun `repeated subtree calls with call-site keys are separate nodes linking to the same subtree`() {
      val subtreeInfo = buildEligibilityTreeInfo(id = "CHILD")
      val provider = object : EligibilityTreeProvider<DomainData, Cas1EligibilityTreeStatus> {
        override val treeInfo = subtreeInfo
        override fun tree() = DecisionTreeBuilder<DomainData, Cas1EligibilityTreeStatus>(engine, subtreeInfo)
          .outcome(Cas1EligibilityTreeStatus.ELIGIBLE)
        override fun initialContext(data: DomainData) = EvaluationContext<DomainData, Cas1EligibilityTreeStatus>(data, null)
      }
      val confirmed = builder.confirmed()
      val notEligible = builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)
      fun call(key: String, eligible: DecisionNode<DomainData, EligibilityTreeResultStatus>) = builder
        .subtree(provider, { it }, callSiteKey = key)
        .on(Cas1EligibilityTreeStatus.ELIGIBLE, eligible)
        .on(Cas1EligibilityTreeStatus.NOT_ELIGIBLE, notEligible)
        .build()
      val root = builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("first")), name = "First"))
        .onPass(call("first", confirmed))
        .onFail(call("second", notEligible))
        .build()

      val graph = RulesGraphWalker().walk("REPEATED", root)

      val subtreeNodes = graph.nodes.filter { it.kind == GraphNodeKind.SUBTREE }
      assertThat(subtreeNodes.map { it.id }).containsExactly("subtree_CHILD_first", "subtree_CHILD_second")
      assertThat(subtreeNodes.map { it.subtree }).containsOnly("CHILD")
      assertThat(graph.edges.filter { it.from == "subtree_CHILD_first" && it.branchKey == "ELIGIBLE" }.map { it.to })
        .containsExactly(graph.nodes.single { it.title == "Current status" }.id)
      assertThat(graph.edges.filter { it.from == "subtree_CHILD_second" && it.branchKey == "ELIGIBLE" }.map { it.to })
        .containsExactly(graph.nodes.single { it.kind == GraphNodeKind.OUTCOME && it.title != "Current status" }.id)
    }

    @Test
    fun `missing context updater preserves the earlier status on the path to confirmed`() {
      val confirmed = cas1Builder.confirmed()
      val upcoming = cas1Builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("window")), name = "Upcoming"))
        .onPassAndFail(confirmed)
        .build()

      val root = cas1Builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("initial")), name = "Initial"))
        .onPassAndFail(upcoming)
        .applyContextUpdaterOnPass(Cas1StartContextUpdater())
        .build()

      val graph = RulesGraphWalker().walk("DTR", root)

      val initial = graph.nodes.single { it.title == "Initial" }
      val upcomingNode = graph.nodes.single { it.title == "Upcoming" }
      val simulatedStatus = (upcomingNode.onFailContextUpdater ?: initial.onPassContextUpdater)
        ?.outcomes?.values?.single()?.serviceStatus
      assertThat(simulatedStatus).isEqualTo(Cas1TreeStatus.NOT_STARTED)

      val confirmedId = graph.nodes.single { it.title == "Current status" }.id
      assertThat(graph.edges.filter { it.from == upcomingNode.id }).containsExactlyInAnyOrder(
        GraphEdge(
          upcomingNode.id,
          confirmedId,
          "PASS",
        ),
        GraphEdge(
          upcomingNode.id,
          confirmedId,
          "FAIL",
        ),
      )
    }

    @Test
    fun `add pass context updater node and branch edges`() {
      val confirmed = cas1Builder.confirmed()
      val upcoming = cas1Builder
        .ruleSet(
          StubRuleSet(
            rules =
            listOf(StubRule("window")),
            name = "Upcoming",
          ),
        )
        .applyContextUpdaterOnPass(Cas1StartContextUpdater())
        .onPassAndFail(confirmed)
        .build()

      val graph = RulesGraphWalker().walk("DTR", upcoming)

      val upcomingId = graph.nodes.single { it.title == "Upcoming" }.id
      val contextUpdaterId = graph.nodes.single { it.title == "Set current status to 'Not started'" }.id
      assertThat(graph.nodes.single { it.id == contextUpdaterId }.kind).isEqualTo(GraphNodeKind.CONTEXT_UPDATER)
      val confirmedId = graph.nodes.single { it.title == "Current status" }.id
      assertThat(graph.edges).containsExactlyInAnyOrder(
        GraphEdge(
          upcomingId,
          contextUpdaterId,
          "PASS",
        ),
        GraphEdge(
          contextUpdaterId,
          confirmedId,
          "CONTINUE",
        ),
        GraphEdge(
          upcomingId,
          confirmedId,
          "FAIL",
        ),
      )
    }

    @Test
    fun `add fail context updater node and branch edges`() {
      val confirmed = cas1Builder.confirmed()
      val upcoming = cas1Builder
        .ruleSet(StubRuleSet(rules = listOf(StubRule("window")), name = "Upcoming"))
        .onPassAndFail(confirmed)
        .applyContextUpdaterOnFailure(Cas1StartContextUpdater())
        .build()

      val graph = RulesGraphWalker().walk("DTR", upcoming)

      val upcomingId = graph.nodes.single { it.title == "Upcoming" }.id
      val contextUpdaterId = graph.nodes.single { it.title == "Set current status to 'Not started'" }.id
      assertThat(graph.nodes.single { it.id == contextUpdaterId }.kind).isEqualTo(GraphNodeKind.CONTEXT_UPDATER)
      val confirmedId = graph.nodes.single { it.title == "Current status" }.id
      assertThat(graph.edges).containsExactlyInAnyOrder(
        GraphEdge(
          upcomingId,
          confirmedId,
          "PASS",
        ),
        GraphEdge(
          upcomingId,
          contextUpdaterId,
          "FAIL",
        ),
        GraphEdge(
          contextUpdaterId,
          confirmedId,
          "CONTINUE",
        ),
      )
    }
  }

  private companion object {
    const val RULES_PATH =
      "../query/src/main/kotlin/uk/gov/justice/digital/hmpps/singleaccommodationserviceapi/query/eligibility/domain"
  }
}
