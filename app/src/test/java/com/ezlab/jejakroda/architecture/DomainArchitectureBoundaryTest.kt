package com.ezlab.jejakroda.architecture

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DomainArchitectureBoundaryTest {

    @Test
    fun domainLayerMustNotImportAndroidOrRoomOrDataOrFeaturePackages() {
        val domainDir = File("src/main/java/com/ezlab/jejakroda/domain")
        assertTrue("Direktori domain harus tersedia: ${domainDir.absolutePath}", domainDir.exists())

        val forbiddenPrefixes = listOf(
            "import android.",
            "import androidx.",
            "import org.koin.",
            "import com.ezlab.jejakroda.data.",
            "import com.ezlab.jejakroda.feature."
        )

        val violations = mutableListOf<String>()
        domainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { index, line ->
                    val trimmed = line.trim()
                    if (forbiddenPrefixes.any { trimmed.startsWith(it) }) {
                        violations += "${file.path}:${index + 1} -> $trimmed"
                    }
                }
            }

        assertTrue(
            "Domain Layer melanggar batas Clean Architecture:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }
}
