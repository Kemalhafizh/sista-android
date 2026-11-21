package com.sultanagung1.sista.architecture

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Keeps runtime sources, logs, and comments free of decorative emojis,
 * ASCII box dividers, and leftover phase scaffolding tags.
 */
class CodeCleanlinessTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    private val dividerLine = Regex("""^\s*//\s*[=\-─═]{5,}\s*$""")
    private val faseComment = Regex("""(?://|#)\s*FASE\s+\d+""", RegexOption.IGNORE_CASE)
    private val commentEmDash = Regex("""^\s*(?://|\*).*\s—\s""")

    private fun mainAndDebugKotlinFiles(): List<File> {
        val modules = listOf(File(root, "app")) +
            listOf("core", "feature").flatMap { File(root, it).listFiles()?.toList().orEmpty() }
        return modules.flatMap { mod ->
            listOf("src/main", "src/debug").map { File(mod, it) }.filter { it.isDirectory }
        }.flatMap { dir ->
            dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        }
    }

    private fun hasDecorativeEmoji(line: String): Boolean {
        var i = 0
        while (i < line.length) {
            val cp = line.codePointAt(i)
            val isEmoji = (cp in 0x1F300..0x1FAFF) ||
                (cp in 0x2600..0x26FF) ||
                (cp in 0x2702..0x27B0) ||
                (cp in 0x23F0..0x23FF)
            if (isEmoji) return true
            i += Character.charCount(cp)
        }
        return false
    }

    @Test
    fun mainAndDebugSourcesContainNoDecorativeEmojisOrBanners() {
        val issues = mutableListOf<String>()
        mainAndDebugKotlinFiles().forEach { file ->
            val rel = file.relativeTo(root).invariantSeparatorsPath
            file.readLines().forEachIndexed { idx, line ->
                val lineNo = idx + 1
                if (hasDecorativeEmoji(line)) {
                    issues.add("$rel:$lineNo decorative emoji")
                }
                if (dividerLine.matches(line)) {
                    issues.add("$rel:$lineNo ASCII divider comment")
                }
                if (faseComment.containsMatchIn(line)) {
                    issues.add("$rel:$lineNo leftover FASE tag")
                }
                if (commentEmDash.containsMatchIn(line)) {
                    issues.add("$rel:$lineNo em-dash in comment")
                }
            }
        }
        val gradleProps = File(root, "gradle.properties")
        if (gradleProps.isFile) {
            gradleProps.readLines().forEachIndexed { idx, line ->
                if (faseComment.containsMatchIn(line)) {
                    issues.add("gradle.properties:${idx + 1} leftover FASE tag")
                }
            }
        }
        assertTrue("Source cleanliness violations:\n" + issues.joinToString("\n"), issues.isEmpty())
    }
}
