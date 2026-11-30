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
 * Lista kart w kolumnach ma jeden układ, `CardGrid` z `core:designsystem`: moduły funkcji i `app` nie budują własnej
 * siatki (`LazyVerticalGrid`, `LazyVerticalStaggeredGrid`, `StaggeredGridCells`). Wolno im wypełniać `CardGrid`
 * funkcjami zakresu siatki, np. `items` z pakietu `staggeredgrid`.
 *
 * Wymagania: NFR-51, NFR-19
 */
class CardGridArchitectureTest {
    @Test
    fun keepsCardGridInDesign() {
        assertEquals(emptySet<String>(), ownGrids(Konsist.scopeFromProduction().files), GRID_HINT)
    }

    @Test
    fun rejectsOwnGrid(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "siatka").apply { mkdirs() }
        val samples =
            mapOf(
                "Staggered" to listOf("feature.map", "import $STAGGERED.LazyVerticalStaggeredGrid"),
                "Cells" to listOf("feature.review", "import $STAGGERED.StaggeredGridCells"),
                "Grid" to listOf("feature.capture", "import $LAZY.grid.LazyVerticalGrid"),
                "Every" to listOf("feature.inspection", "import $STAGGERED.*"),
                "Items" to listOf("feature.map", "import $STAGGERED.items"),
                "Scope" to listOf("feature.review", "import $STAGGERED.LazyStaggeredGridScope"),
                "Design" to listOf("core.designsystem.layout", "import $STAGGERED.LazyVerticalStaggeredGrid"),
            )
        samples.forEach { (name, parts) ->
            val (pack, body) = parts
            File(directory, "$name.kt").writeText("package $BASE.$pack${System.lineSeparator()}$body")
        }
        val found = ownGrids(Konsist.scopeFromExternalDirectory(directory.absolutePath).files)
        val own = setOf("Staggered", "Cells", "Grid", "Every")
        assertEquals(own, found, "tylko własna siatka poza systemem projektowym")
    }

    private fun ownGrids(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { DESIGN_PACKAGE.containsMatchIn(it.text) }
            .filter { file -> GRID_IMPORTS.any { it.containsMatchIn(file.text) } }
            .map { it.name }
            .toSet()

    private companion object {
        const val BASE = "io.github.dostepnykampus"
        const val LAZY = "androidx.compose.foundation.lazy"
        const val STAGGERED = "$LAZY.staggeredgrid"
        const val GRID_HINT = "Lista kart w kolumnach: CardGrid i cardSection z core:designsystem/layout"
        val DESIGN_PACKAGE = Regex("""^package\s+$BASE\.core\.designsystem""", RegexOption.MULTILINE)
        val GRID_IMPORTS =
            listOf(
                Regex("""^import\s+androidx\.compose\.foundation\.lazy\.grid\.""", RegexOption.MULTILINE),
                Regex(
                    """^import\s+androidx\.compose\.foundation\.lazy\.staggeredgrid\.""" +
                        """(\*|LazyVerticalStaggeredGrid|LazyHorizontalStaggeredGrid|StaggeredGridCells)""",
                    RegexOption.MULTILINE,
                ),
            )
    }
}
