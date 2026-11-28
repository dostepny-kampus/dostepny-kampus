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
 * Kod aplikacji nie używa przycisku tonalnego Material 3: jego kształt ma z tłem kontrast poniżej 3:1. Czynność
 * główna jest wypełniona, a drugorzędna obrysowana (`PinnedButtonKind.Outlined` albo `OutlinedAction`).
 *
 * Wymagania: NFR-16, NFR-21
 */
class TonalButtonArchitectureTest {
    /** Żaden plik produkcyjny nie używa `FilledTonalButton` ani `FilledTonalIconButton`. */
    @Test
    fun hasNoTonalButtons() {
        assertEquals(emptyList<String>(), violations(Konsist.scopeFromProduction().files), HINT)
    }

    /** Plik z przyciskiem tonalnym łamie regułę, także bez importu; przycisk obrysowany nie. */
    @Test
    fun rejectsTonalButton(
        @TempDir fixtures: File,
    ) {
        source(fixtures = fixtures, name = "Tonal", body = "import androidx.compose.material3.FilledTonalButton")
        source(fixtures = fixtures, name = "Icon", body = "val b = androidx.compose.material3.FilledTonalIconButton")
        source(fixtures = fixtures, name = "Outlined", body = "import androidx.compose.material3.OutlinedButton")
        val files = Konsist.scopeFromExternalDirectory(fixtures.absolutePath).files
        assertEquals(listOf("Icon", "Tonal"), violations(files), "Tylko pliki z przyciskiem tonalnym")
    }

    private fun source(fixtures: File, name: String, body: String) {
        File(fixtures, "$name.kt").writeText(
            """
                |package $BASE
                |
                |$body
                |
            """.trimMargin(),
        )
    }

    private fun violations(files: List<KoFileDeclaration>): List<String> =
        files.mapNotNull { file -> file.name.takeIf { TONAL.containsMatchIn(file.text) } }.sorted()

    private companion object {
        const val BASE = "io.github.dostepnykampus"

        const val HINT = "Przycisk tonalny: czynność drugorzędna ma być obrysowana (PinnedButtonKind.Outlined)"

        val TONAL = Regex("""\bFilledTonal(Icon)?Button\b""")
    }
}
