package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph

import org.springframework.beans.BeansException
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess

const val TECH_DOCS_SOURCE = "tech-docs/source"

fun main(args: Array<String>) {
  if (args.isEmpty()) {
    System.err.println(
      "Usage: generateEligibilityRulesGraph <output-folder> [tree-explanation-folder] [repository-root]",
    )
    exitProcess(1)
  }
  val outputFolder = Path.of(args[0])
  val treeExplanationFolder = args.getOrNull(1)?.let(Path::of) ?: Path.of(
    "$TECH_DOCS_SOURCE/eligibility-rules/treeexplanations",
  )
  val repository = args.getOrNull(2)?.let(Path::of) ?: Path.of(".")

  try {
    bootAndGenerate(
      renderPaths = listOf(
        RenderPath(
          path = outputFolder.resolve("static-rules-graph.html.md.erb"),
          renderer = RulesGraphMarkdownRenderer,
        ),
        RenderPath(
          path = outputFolder.resolve("interactive-rules-graph.html"),
          renderer = RulesGraphRenderer { graphs ->
            val explanations = loadTreeExplanations(treeExplanationFolder)
            val masterAdr = Files.readString(
              repository.resolve("$TECH_DOCS_SOURCE/adrs/0006-rules-engine.html.md.erb"),
            )
            RulesGraphHtmlRenderer.render(
              graphs,
              explanations,
              loadScenarioChangeDates(repository, explanations.keys),
              masterAdr,
            )
          },
        ),
      ),
    )
  } catch (ex: GraphContextStartupException) {
    System.err.println(ex.message)
    exitProcess(1)
  }
}

fun bootAndGenerate(
  renderPaths: List<RenderPath>,
) {
  val context = AnnotationConfigApplicationContext()
  context.environment.setActiveProfiles(ELIGIBILITY_GRAPH_PROFILE)
  context.register(EligibilityRulesGraphConfiguration::class.java)
  try {
    context.refresh()
    val providers = context.getBeansOfType(EligibilityTreeProvider::class.java).values

    renderPaths.forEach {
      val result = EligibilityRulesGraphGenerator.generate(providers, it.renderer)
      writeGenerationResult(result, it.path)
    }
  } catch (ex: BeansException) {
    throw GraphContextStartupException(formatGraphContextFailure(ex), ex)
  } finally {
    context.close()
  }
}

fun writeGenerationResult(result: GenerationResult, target: Path) {
  val tmp = target.resolveSibling("${target.fileName}")
  target.parent?.let { Files.createDirectories(it) }
  Files.writeString(tmp, result.text)
  println("Wrote $target")
}

data class RenderPath(
  val renderer: RulesGraphRenderer,
  val path: Path,
)
