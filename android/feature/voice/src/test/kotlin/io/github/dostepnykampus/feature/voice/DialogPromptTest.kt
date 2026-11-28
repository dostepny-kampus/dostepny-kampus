/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Teksty odpowiedzi dialogu z zasobów modułu. */
class DialogPromptTest {
    @Test
    fun asksForGroupWithExamples() {
        assertEquals(
            "Jaka to bariera? Na przykład drzwi, schody, winda, próg, toaleta albo oznakowanie.",
            startQuickReport("zgłoś barierę").spokenText(),
            "Pytanie o grupę z przykładami słów",
        )
    }

    @Test
    fun confirmsEveryGroupByName() {
        BarrierGroup.entries.forEach { group ->
            val text = QuickReportDialog.BarrierGroupFilled(QuickReportFrame(group)).spokenText()
            assertTrue(text.matches(Regex("""Rozumiem: \p{L}[^{}]+\.""")), "Potwierdzenie grupy $group: $text")
        }
        assertEquals(
            "Rozumiem: wejście i drzwi.",
            startQuickReport("za wąskie drzwi").spokenText(),
            "Nazwa grupy z zasobów",
        )
    }
}
