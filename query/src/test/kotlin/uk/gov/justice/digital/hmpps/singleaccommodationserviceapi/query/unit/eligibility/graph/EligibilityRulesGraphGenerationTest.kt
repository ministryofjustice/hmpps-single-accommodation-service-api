package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.graph

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RenderPath
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RulesGraphHtmlRenderer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.RulesGraphRenderer
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph.bootAndGenerate
import java.io.File

class EligibilityRulesGraphGenerationTest {

  @Test
  fun `standalone graph generation passes all eligibility trees to the renderer`() {
    bootAndGenerate(
      renderPaths = listOf(
        RenderPath(
          path = File.createTempFile("prefix", "suffix").toPath(),
          renderer = RulesGraphRenderer { graphs ->
            assertThat(graphs.map { it.treeName }).containsExactly(
              "CAS1",
              "CAS1_ELIGIBILITY",
              "CAS2",
              "CAS2_ELIGIBILITY",
              "CAS3",
              "CRS",
              "DTR",
              "PA",
              "PPC",
            )
            graphs.forEach { graph ->
              assertThat(graph.nodes).isNotEmpty()
              assertThat(graph.edges).isNotEmpty()
            }
            assertThat(graphs.single { it.treeName == "CAS1" }.nodes.filter { it.subtree == "CAS1_ELIGIBILITY" })
              .allSatisfy { node ->
                assertThat(node.subtreeStatusHasFailureReasons)
                  .containsExactlyInAnyOrderEntriesOf(mapOf("ELIGIBLE" to false, "NOT_ELIGIBLE" to true))
              }
            val html = RulesGraphHtmlRenderer.render(graphs)
            assertThat(html).contains(
              "Choose a service to see its tree and explore its rule sets, context updaters and outcomes",
              "<h2>' + esc(t.name) + '</h2>'",
              "<p class=\"full-name\">' + esc(t.fullName) + '</p>",
              "data-tree=\"' + esc(t.name)",
              "<button id=\"return-home\">Return to all trees</button>",
              "document.getElementById('return-home').addEventListener('click', goHome)",
              "<h3>How to read this graph</h3>",
              "const hasContextUpdaters = tree.nodes.some(node => node.kind === 'CONTEXT_UPDATER')",
              "Purple boxes with a double border are calls to a <strong>subtree</strong>.",
              "<h2>Internal trees</h2>",
              "const internalTrees = orderedTrees.filter(t => t.internal)",
              "if (tapped.kind === 'SUBTREE') { openTree(tapped.subtree); return; }",
              "In <strong>Simulate</strong> mode, its rules are listed with the others, so you can see which rules " +
                "decide its outcome.",
              "const nested = subtree ? simulateTree(subtree).steps : [];",
              "subtreeBranch(subtree, outcomeId) === edge.branchKey ? next(nextState) : null",
              "Subtree call: the rules below decide which outcome it returns.",
              "n.kind === 'SUBTREE' ? treeRuleClasses(treeByName(n.subtree), seen) : n.rules.map(r => r.className)",
              "return subtree ? failureRoutesInto(subtree.name + '_' + outcome, subtree) : [];",
              "return source.subtreeStatusHasFailureReasons[e.branchKey] === false ?",
              "if (data.statuses[n.id]) return failureCardsHtml(n.id, failureRoutesInto(n.id));",
              "filter(s => s.node.kind === 'RULE_SET' && s.status === 'FAIL').pop();",
              "<ul><li>Blue nodes are <strong>rule sets</strong>. Select a rule set to see details of its rules, as " +
                "well as the previous and next rule sets.</li>",
              "<li>Green nodes are <strong>outcomes</strong> for the selected rule sets.</li>",
              "<li>Yellow nodes <strong>update the current status</strong> before evaluation continues.</li>",
              "When a node is selected, the panel below shows a link to the corresponding rules in GitHub.",
              ">Show all PASS</button>",
              ">Show all FAIL</button>",
              ">Copy link to path</button>",
              "<h2>Selected path</h2>",
              "<h3>Rules</h3>",
              "You can change the selected path by clicking on the &#39;Pass&#39; and &#39;Fail&#39; buttons to the " +
                "left of the rules.",
              "(name === 'CAS1' || name === 'CAS3') && tree.fullName ? tree.fullName + ' (' + name + ')'",
              "name === 'CAS2' ? 'Short-term accommodation (CAS2)'",
              """<p class="card-warning">The UI does not recognise this service status. Frontend work is still needed to display it.</p>""",
              """<p class="muted">The UI deliberately shows no card for this outcome.</p>""",
            )
            assertThat(html).doesNotContain("All trees (home page)", "Click a node to see its rules", "<h2>Trace</h2>")
            assertThat(html).doesNotContain("Shown when this rule set fails:", "Shown when these rule sets fail:")
            val json = html.substringAfter("""<script type="application/json" id="graph-data">""").substringBefore(
              "</script>",
            )
            val data = JsonMapper.builder().build().readTree(json)
            val trees = data["trees"].associateBy { it["name"].asText() }
            assertThat(data["statuses"]["CAS1_NOT_STARTED"].has("actionType")).isFalse()
            val statuses = data["statuses"]
            assertThat(statuses["CAS3_CANNOT_START_YET_SUBMIT_DTR"].path("hasFailureReasons").asBoolean()).isTrue()
            assertThat(statuses["DTR_NOT_REQUIRED"].path("hasFailureReasons").asBoolean()).isTrue()
            assertThat(statuses["PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED"].path("hasFailureReasons").asBoolean(true))
              .isFalse()
            val uiFailureReasons = data["uiFailureReasons"].toList().map { it.asText() }
            assertThat(uiFailureReasons).contains("HAS_NEXT_ACCOMMODATION", "INVALID_TIER")
            assertThat(uiFailureReasons).doesNotContain("PPC_ENHANCED_SUPERVISION_REQUIRED")
            val outcomes = trees.values
              .flatMap { it["nodes"].toList() }
              .flatMap { node -> listOf(node["onPass"], node["onFail"]) }
              .filterNot { it.isNull }
              .flatMap { it["outcomes"].toList() }
            assertThat(outcomes).isNotEmpty
            assertThat(outcomes.any { it.has("action") }).isFalse()
            assertThat(trees.getValue("CAS1")["description"].asText())
              .isEqualTo(
                "Works out whether the person is eligible for an Approved Premises (CAS1) placement and where they " +
                  "are in the process, from application and assessment through to placement request and status.",
              )
            val cas1Nodes = trees.getValue("CAS1")["nodes"].toList()
            val titles = cas1Nodes.map { it["title"].asText() }
            assertThat(titles).contains(
              "Placement request not started",
              "Not arrived",
              "Placement cancelled",
              "Placement request rejected",
              "Placement request withdrawn",
              "Placement request submitted",
              "Information requested",
              "Not eligible",
              "Current status",
              "PASS if the CAS1 application status is not 'Pending placement request'",
              "PASS if the CAS1 application status is not 'Requested further information'",
              "Set current status to 'Application rejected'",
              "Not submitted",
              "Set current status to 'Not started'",
            )
            assertThat(titles.count { it == "Placement request not started" }).isEqualTo(2)
            val pending = cas1Nodes.single { it["title"].asText().contains("not 'Pending placement request'") }
            assertThat(pending["label"].asText()).isEqualTo(pending["title"].asText())
            assertThat(pending["sourcePath"].asText()).endsWith("/trees/Cas1TreeProvider.kt")
            val updater = cas1Nodes.single { it["title"].asText() == "Set current status to 'Not started'" }
            assertThat(
              cas1Nodes.flatMap { listOf(it["onPass"], it["onFail"]) }
                .filterNot { it.isNull }.map { it["description"].asText() },
            ).contains(updater["title"].asText())
            assertThat(data["statuses"]["CAS1_NOT_STARTED"]["text"].asText()).isEqualTo("Not started")
            assertThat(data["statuses"]["CAS2_NOT_STARTED"]["text"].asText()).isEqualTo("Not started")
            val cas1EligibilityNodes = trees.getValue("CAS1_ELIGIBILITY")["nodes"].toList()
            assertThat(trees.getValue("CAS1_ELIGIBILITY")["internal"].asBoolean()).isTrue()
            assertThat(cas1EligibilityNodes.filter { it["kind"].asText() == "OUTCOME" }.map { it["title"].asText() })
              .containsExactlyInAnyOrder("ELIGIBLE", "NOT_ELIGIBLE")
            assertThat(cas1EligibilityNodes.map { it["title"].asText() }).contains(
              "PASS if the person is not Male",
              "PASS if the person's tier is A, B or C",
              "PASS if the person's tier is A, B, C or D",
              "PASS if the person is in prison or CAS1",
              "PASS if the person has a ROSH level",
            )
            assertThat(trees.values.filter { it["internal"].asBoolean() }.map { it["name"].asText() })
              .containsExactly("CAS1_ELIGIBILITY", "CAS2_ELIGIBILITY")
            val cas1Subtrees = cas1Nodes.filter { it["title"].asText() == "CAS1 eligibility checks" }
            assertThat(cas1Subtrees.map { it["id"].asText() }).containsExactlyInAnyOrder(
              "subtree_CAS1_ELIGIBILITY_after_ppc_checks",
              "subtree_CAS1_ELIGIBILITY_without_ppc_answers",
            )
            assertThat(cas1Subtrees.map { it["kind"].asText() }).containsOnly("SUBTREE")
            assertThat(cas1Subtrees.map { it["subtree"].asText() }).containsOnly("CAS1_ELIGIBILITY")
            assertThat(data["statuses"].has("ELIGIBLE")).isFalse()
            assertThat(data["statuses"].has("NOT_ELIGIBLE")).isFalse()
            assertThat(trees.getValue("CAS2")["fullName"].asText()).isEqualTo("Short-term accommodation (ISR)")
            assertThat(trees.getValue("CAS2")["description"].asText())
              .isEqualTo(
                "Works out whether the person is eligible for CAS2 (ISR) accommodation and where they are in the " +
                  "process, from application through assessment, offer and arrival.",
              )
            val cas2Nodes = trees.getValue("CAS2")["nodes"].toList()
            val cas2EligibilityNodes = trees.getValue("CAS2_ELIGIBILITY")["nodes"].toList()
            val currentAccommodation = cas2EligibilityNodes.single {
              it["title"].asText() == "PASS if the person is not in CAS2, CAS3 or the community"
            }
            assertThat(currentAccommodation["rulesAreMutuallyExclusive"].asBoolean()).isTrue()
            assertThat(currentAccommodation["sourcePath"].asText()).endsWith("/trees/Cas2EligibilityTreeProvider.kt")
            assertThat(trees.getValue("CAS2_ELIGIBILITY")["internal"].asBoolean()).isTrue()
            assertThat(trees.values.filter { it["internal"].asBoolean() }.map { it["name"].asText() })
              .containsExactly("CAS1_ELIGIBILITY", "CAS2_ELIGIBILITY")
            assertThat(cas2EligibilityNodes.filter { it["kind"].asText() == "OUTCOME" }.map { it["title"].asText() })
              .containsExactlyInAnyOrder("ELIGIBLE", "NOT_ELIGIBLE")
            val cas2Titles = cas2Nodes.map { it["title"].asText() }
            assertThat(cas2Titles).contains(
              "Awaiting arrival",
              "Offer accepted",
              "Place offered",
              "On waiting list",
              "More information needed",
              "Awaiting decision",
              "Not eligible",
              "Current status",
              "PASS if the CAS2 assessment status is 'Awaiting arrival'",
              "PASS if the CAS2 assessment status is 'Offer accepted'",
              "PASS if the CAS2 assessment status is 'Place offered'",
              "PASS if the CAS2 assessment status is 'On waiting list'",
              "PASS if the CAS2 assessment status is 'More information needed'",
              "PASS if the CAS2 assessment status is 'Offer declined'",
              "Set current status to 'Offer declined or withdrawn'",
              "Set current status to 'Cancelled'",
              "Set current status to 'Withdrawn'",
              "Not submitted",
              "Not eligible",
              "PASS if the CAS1 application could not be started",
              "PASS if PPC answers have been submitted",
              "PASS if the PPC outcome does not require enhanced supervision",
            )
            val cas2PpcRequired =
              cas2Nodes.single { it["title"].asText() == "PASS if the CAS1 application could not be started" }
            assertThat(cas2PpcRequired["rules"].single()["description"].asText())
              .isEqualTo("FAIL if the CAS1 status is upcoming, not started or application rejected")
            val cas2PpcAnswers =
              cas2Nodes.single { it["title"].asText() == "PASS if PPC answers have been submitted" }
            val cas2PpcNode = cas2Nodes.single {
              it["title"].asText() == "PASS if the PPC outcome does not require enhanced supervision"
            }
            val subtree = cas2Nodes.single { it["title"].asText() == "CAS2 eligibility checks" }
            val leavingWithin15Days = cas2Nodes.single {
              it["title"].asText() == "PASS if the leaving date is missing or within 15 days of today"
            }
            assertThat(subtree["kind"].asText()).isEqualTo("SUBTREE")
            assertThat(subtree["subtree"].asText()).isEqualTo("CAS2_ELIGIBILITY")
            assertThat(data["statuses"].has("ELIGIBLE")).isFalse()
            assertThat(data["statuses"].has("NOT_ELIGIBLE")).isFalse()
            val cas2Edges = trees.getValue("CAS2")["edges"].toList().map {
              Triple(it["from"].asText(), it["branchKey"].asText(), it["to"].asText())
            }
            assertThat(cas2Edges).contains(
              Triple(cas2PpcRequired["id"].asText(), "FAIL", "CAS2_NOT_ELIGIBLE"),
              Triple(cas2PpcAnswers["id"].asText(), "PASS", cas2PpcNode["id"].asText()),
              Triple(cas2PpcAnswers["id"].asText(), "FAIL", cas2PpcRequired["id"].asText()),
              Triple(cas2PpcNode["id"].asText(), "PASS", subtree["id"].asText()),
              Triple(cas2PpcNode["id"].asText(), "FAIL", "CAS2_NOT_ELIGIBLE"),
              Triple(subtree["id"].asText(), "ELIGIBLE", leavingWithin15Days["id"].asText()),
              Triple(subtree["id"].asText(), "NOT_ELIGIBLE", "CAS2_NOT_ELIGIBLE"),
            )
            assertThat(cas2PpcNode["rules"].single()["failureReason"].asText())
              .isEqualTo("PPC_ENHANCED_SUPERVISION_REQUIRED")
            val cas2Updater =
              cas2Nodes.single { it["title"].asText() == "Set current status to 'Offer declined or withdrawn'" }
            assertThat(
              cas2Nodes.flatMap { listOf(it["onPass"], it["onFail"]) }
                .filterNot { it.isNull }.map { it["description"].asText() },
            ).contains(cas2Updater["title"].asText())
            assertThat(trees.getValue("CAS3")["fullName"].asText()).isEqualTo("Temporary accommodation")
            assertThat(trees.getValue("CAS3")["description"].asText())
              .isEqualTo(
                "Works out whether the person is eligible for CAS3 temporary accommodation and tracks the referral, " +
                  "assessment and bedspace booking status.",
              )
            val cas3Nodes = trees.getValue("CAS3")["nodes"].toList()
            val cas3Titles = cas3Nodes.map { it["title"].asText() }
            assertThat(cas3Titles).contains(
              "Booking confirmed",
              "Bedspace offered",
              "Not arrived",
              "Booking cancelled",
              "Current status",
              "Cannot start yet",
              "Not eligible",
              "PASS if the CAS3 booking status is 'Not arrived'",
              "Set current status to 'Not started'",
              "Not submitted",
              "Set current status to 'Rejected'",
              "Not eligible",
              "PASS if the CAS1 application could not be started",
              "PASS if PPC answers have been submitted",
              "PASS if the PPC outcome does not require enhanced supervision",
            )
            val cas3PpcRequired =
              cas3Nodes.single { it["title"].asText() == "PASS if the CAS1 application could not be started" }
            assertThat(cas3PpcRequired["rules"].single()["description"].asText())
              .isEqualTo("FAIL if the CAS1 status is upcoming, not started or application rejected")
            val cas3PpcAnswers = cas3Nodes.single { it["title"].asText() == "PASS if PPC answers have been submitted" }
            val cas3PpcSupervision = cas3Nodes.single {
              it["title"].asText() == "PASS if the PPC outcome does not require enhanced supervision"
            }
            val cas3FirstEligibilityCheck = cas3Nodes.single { it["title"].asText() == "PASS if the person is in CAS1, CAS2 or prison" }
            val cas3Edges = trees.getValue("CAS3")["edges"].toList().map {
              Triple(it["from"].asText(), it["branchKey"].asText(), it["to"].asText())
            }
            assertThat(cas3Edges).contains(
              Triple(cas3PpcRequired["id"].asText(), "FAIL", "CAS3_NOT_ELIGIBLE"),
              Triple(cas3PpcRequired["id"].asText(), "PASS", cas3FirstEligibilityCheck["id"].asText()),
              Triple(cas3PpcAnswers["id"].asText(), "PASS", cas3PpcSupervision["id"].asText()),
              Triple(cas3PpcAnswers["id"].asText(), "FAIL", cas3PpcRequired["id"].asText()),
              Triple(cas3PpcSupervision["id"].asText(), "PASS", cas3FirstEligibilityCheck["id"].asText()),
              Triple(cas3PpcSupervision["id"].asText(), "FAIL", "CAS3_NOT_ELIGIBLE"),
            )
            assertThat(cas3PpcSupervision["rules"].single()["failureReason"].asText())
              .isEqualTo("PPC_ENHANCED_SUPERVISION_REQUIRED")
            val notArrived =
              cas3Nodes.single { it["title"].asText() == "PASS if the CAS3 booking status is 'Not arrived'" }
            assertThat(notArrived["label"].asText()).isEqualTo(notArrived["title"].asText())
            assertThat(notArrived["rules"].single()["description"].asText()).contains("'Not arrived'")
            val cas3Updater = cas3Nodes.single { it["title"].asText() == "Set current status to 'Rejected'" }
            assertThat(
              cas3Nodes.flatMap { listOf(it["onPass"], it["onFail"]) }
                .filterNot { it.isNull }.map { it["description"].asText() },
            ).contains(cas3Updater["title"].asText())
            assertThat(data["statuses"]["CAS3_NOT_STARTED"]["text"].asText()).isEqualTo("Not started")
            assertThat(data["statuses"]["CAS3_BOOKING_CONFIRMED"]["text"].asText()).isEqualTo("Booking confirmed")
            assertThat(trees.getValue("PA")["fullName"].asText()).isEqualTo("Proposed accommodation")
            assertThat(trees.getValue("PPC")["fullName"].asText()).isEqualTo("Public protection checker")
            assertThat(trees.getValue("PPC")["description"].asText())
              .isEqualTo(
                "Reports whether the public protection checker has been completed and whether a protection need was " +
                  "identified.",
              )
            graphs.forEach { graph -> assertThat(trees.getValue(graph.treeName)["fullName"].isTextual).isTrue() }
            ""
          },
        ),
      ),
    )
  }
}
