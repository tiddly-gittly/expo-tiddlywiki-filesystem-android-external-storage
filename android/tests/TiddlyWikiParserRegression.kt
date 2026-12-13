package expo.modules.externalstorage

import java.io.File
import java.nio.file.Files
import org.json.JSONArray

/** Standalone JVM regression harness; compile alongside TiddlyWikiParser.kt. */
fun main() {
  val directory = Files.createTempDirectory("tidgi-parser-regression-").toFile()
  val bundle = File(directory, "settings.json")
  bundle.writeText("""[{"title":"$:/language","text":"en"},{"title":"A"},{"title":"B"},{"title":"C"}]""")
  val tidFiles = listOf("One", "Two", "Three").map { title ->
    File(directory, "$title.tid").apply { writeText("title: $title\n\nbody") }
  }
  val inputs = listOf(bundle) + tidFiles
  for (quickLoad in listOf(true, false)) {
    val result = JSONArray(TiddlyWikiParser.batchParseTidFiles(inputs.map { it.path }, quickLoad))
    check(result.length() == 7) { "Four input files must expand to seven tiddlers" }
    for (index in 0 until 4) {
      check(result.getJSONObject(index).getString("_filepath") == bundle.path) { "Expanded item lost provenance" }
    }
    for (index in 4 until 7) {
      check(result.getJSONObject(index).getString("_filepath") == tidFiles[index - 4].path)
    }
  }
  val unreadable = File(directory, "directory.tid").apply { mkdir() }
  val failure = runCatching { TiddlyWikiParser.batchParseTidFiles(listOf(unreadable.path), true) }.exceptionOrNull()
  check(failure is IllegalStateException && failure.message?.contains(unreadable.path) == true) {
    "Unreadable input must fail with its source path rather than silently disappearing"
  }
  println("PASS: expanded source paths in full/quick modes and parser failure propagation")
  println("Fixture directory: ${directory.absolutePath}")
}
