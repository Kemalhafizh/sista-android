package com.sultanagung1.sista.telemetry

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression guard against secret leaks across the entire repository (POF-01).
 * Scans all git-tracked text files (including JSON, YAML, Gradle, Kotlin, Java,
 * XML, and properties) for Google API keys, GitHub tokens, live payment keys,
 * and PEM private keys, and asserts app/google-services.json is never tracked.
 */
class NoHardcodedApiKeysGuardTest {

    private val secretPatterns = listOf(
        "Google API Key" to Regex("""AIza[0-9A-Za-z_\-]{35}"""),
        "GitHub Token" to Regex("""gh[pousr]_[A-Za-z0-9_]{30,}"""),
        "Stripe/Gateway Live Key" to Regex("""sk_live_[A-Za-z0-9]{20,}"""),
        "PEM Private Key" to Regex("""-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"""),
    )

    private val textExtensions = setOf(
        "kt", "kts", "java", "xml", "json", "yml", "yaml", "gradle", "properties", "pro", "sh", "md"
    )

    private fun resolveRepoRoot(): File =
        listOf(File(".."), File(".")).first { File(it, "settings.gradle").exists() }.canonicalFile

    private fun listGitTrackedFiles(repoRoot: File): List<File>? = runCatching {
        val process = ProcessBuilder("git", "ls-files")
            .directory(repoRoot)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor() == 0) {
            output.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { File(repoRoot, it) }
                .filter { it.isFile }
                .toList()
        } else {
            null
        }
    }.getOrNull()

    @Test
    fun sourceCodeHasNoGoogleApiKeys() {
        val repoRoot = resolveRepoRoot()
        val candidateFiles = listGitTrackedFiles(repoRoot)
            ?: repoRoot.walkTopDown()
                .onEnter { it.name != "build" && it.name != ".gradle" && it.name != ".git" }
                .filter { it.isFile && it.name != "google-services.json" }
                .toList()

        val offenders = mutableListOf<String>()
        for (file in candidateFiles) {
            if (file.extension.lowercase() !in textExtensions && !file.name.startsWith(".gitignore")) continue
            val content = runCatching { file.readText() }.getOrNull() ?: continue
            val relPath = file.relativeTo(repoRoot).invariantSeparatorsPath
            for ((label, regex) in secretPatterns) {
                if (regex.containsMatchIn(content)) {
                    offenders += "$relPath ($label)"
                }
            }
        }
        assertTrue(
            "Live secret literal detected in tracked repository files: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun googleServicesJsonIsNotTrackedInGit() {
        val repoRoot = resolveRepoRoot()
        val tracked = listGitTrackedFiles(repoRoot)
            ?.map { it.relativeTo(repoRoot).invariantSeparatorsPath }
            .orEmpty()
        assertTrue(
            "app/google-services.json must NEVER be tracked in git (inject via GOOGLE_SERVICES_JSON_BASE64 in CI)",
            tracked.none { it.endsWith("google-services.json") }
        )
    }

    @Test
    fun telemetrySinkDoesNotBuildFirebaseOptionsByHand() {
        val repoRoot = resolveRepoRoot()
        val sink = File(repoRoot, "core/common/src/main/java/com/sultanagung1/sista/core/telemetry/FirebaseTelemetrySink.kt").readText()
        assertTrue("FirebaseOptions must come from google-services resources", !sink.contains("FirebaseOptions.Builder"))
        assertTrue("Sink must fall back to FirebaseApp.initializeApp(context)", sink.contains("FirebaseApp.initializeApp(context)"))
    }
}
