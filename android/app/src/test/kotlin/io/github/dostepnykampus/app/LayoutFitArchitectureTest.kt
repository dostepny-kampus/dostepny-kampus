/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Układ ekranu zależy od skali czcionki i orientacji tylko przez tryb układu z `core:designsystem`; moduły funkcji
 * i `app` nie porównują skali czcionki, progu dużej czcionki ani orientacji same.
 *
 * Wymagania: NFR-20, NFR-22
 */
class LayoutFitArchitectureTest {
    @Test
    fun keepsLayoutChecksInDesign() {
        assertEquals(emptySet<String>(), ownLayoutChecks(Konsist.scopeFromProduction().files), LAYOUT_HINT)
    }

    @Test
    fun rejectsOwnLayoutCheck(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "uklad").apply { mkdirs() }
        val samples =
            mapOf(
                "Scale" to listOf("feature.map", "val big = density.fontScale >= 1.5f"),
                "Limit" to listOf("feature.map", "val big = scale > LARGE_FONT_SCALE"),
                "Turn" to listOf("feature.map", "val flat = o == Configuration.ORIENTATION_LANDSCAPE"),
                "Label" to listOf("feature.map", "val size = density.fontScale.coerceAtMost(1.4f)"),
                "Fit" to listOf("core.designsystem.layout", "val big = fontScale >= LARGE_FONT_SCALE"),
            )
        samples.forEach { (name, parts) ->
            val (pack, body) = parts
            File(directory, "$name.kt").writeText("package $BASE.$pack${System.lineSeparator()}$body")
        }
        val found = ownLayoutChecks(Konsist.scopeFromExternalDirectory(directory.absolutePath).files)
        assertEquals(setOf("Scale", "Limit", "Turn"), found, "tylko porównania poza systemem projektowym")
    }

    private fun ownLayoutChecks(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { DESIGN_PACKAGE.containsMatchIn(it.text) }
            .filter { file -> LAYOUT_CHECKS.any { it.containsMatchIn(file.text) } }
            .map { it.name }
            .toSet()

    private companion object {
        const val BASE = "io.github.dostepnykampus"
        const val LAYOUT_HINT = "Układ od czcionki albo orientacji: currentLayoutFit() z core:designsystem"
        val DESIGN_PACKAGE = Regex("""^package\s+$BASE\.core\.designsystem""", RegexOption.MULTILINE)
        val LAYOUT_CHECKS =
            listOf(
                Regex("""fontScale\s*(>=|<=|>|<)"""),
                Regex("""\bLARGE_FONT_SCALE\b"""),
                Regex("""ORIENTATION_(LANDSCAPE|PORTRAIT)"""),
            )
    }
}
