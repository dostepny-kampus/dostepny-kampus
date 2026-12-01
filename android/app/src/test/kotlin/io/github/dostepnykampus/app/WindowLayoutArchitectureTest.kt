/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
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
 * Rozmiar okna (`LocalWindowInfo`) i sposób pokazania arkusza (`sheetPlacement(`) wolno czytać i liczyć tylko
 * w pakiecie `core.designsystem.layout` oraz w `AppShell`; pozostałe pliki korzystają z `currentWindowLayout()`
 * i `WindowLayout.placement(...)`.
 *
 * Wymagania: NFR-22, NFR-51
 */
class WindowLayoutArchitectureTest {
    @Test
    fun keepsWindowSizeAndSheetPlacementInDesignLayout() {
        assertEquals(emptySet<String>(), forbiddenUsages(Konsist.scopeFromProduction().files), HINT)
    }

    @Test
    fun rejectsWindowSizeOrSheetPlacementOutsideDesignLayout(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "okno").apply { mkdirs() }
        val samples =
            mapOf(
                "MapSheet" to listOf("feature.map", "val size = LocalWindowInfo.current.containerSize"),
                "CustomPlacement" to listOf("feature.map", "val p = sheetPlacement(fit, w, w, false)"),
                "Photo" to listOf("core.designsystem.marking", "val h = LocalWindowInfo.current.containerSize.height"),
                "WindowLayout" to listOf("core.designsystem.layout", "val size = LocalWindowInfo.current.containerSize"),
                "Placement" to listOf("core.designsystem.layout", "val p = sheetPlacement(fit, w, w, false)"),
                "AppShell" to listOf("app", "val size = LocalWindowInfo.current.containerSize"),
            )
        samples.forEach { (name, parts) ->
            val (pack, body) = parts
            File(directory, "$name.kt").writeText("package $BASE.$pack${System.lineSeparator()}$body")
        }
        val found = forbiddenUsages(Konsist.scopeFromExternalDirectory(directory.absolutePath).files)
        assertEquals(
            setOf("MapSheet", "CustomPlacement", "Photo"),
            found,
            "tylko użycia LocalWindowInfo i sheetPlacement( poza core.designsystem.layout i AppShell",
        )
    }

    private fun forbiddenUsages(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { isAllowed(it) }
            .filter { file -> FORBIDDEN.any { it.containsMatchIn(file.text) } }
            .map { it.name }
            .toSet()

    private fun isAllowed(file: KoFileDeclaration): Boolean =
        LAYOUT_PACKAGE.containsMatchIn(file.text) ||
            (APP_PACKAGE.containsMatchIn(file.text) && file.name == "AppShell")

    private companion object {
        const val BASE = "io.github.dostepnykampus"
        const val HINT =
            "Rozmiar okna i tryb arkusza tylko w core.designsystem.layout (currentWindowLayout / placement) i AppShell"
        val LAYOUT_PACKAGE = Regex("""^package\s+$BASE\.core\.designsystem\.layout\b""", RegexOption.MULTILINE)
        val APP_PACKAGE = Regex("""^package\s+$BASE\.app\b""", RegexOption.MULTILINE)
        val FORBIDDEN =
            listOf(
                Regex("""\bLocalWindowInfo\b"""),
                Regex("""\bsheetPlacement\("""),
            )
    }
}
