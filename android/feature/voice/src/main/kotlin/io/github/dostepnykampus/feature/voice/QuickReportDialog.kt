/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup

/**
 * Ramka zgłoszenia szybkiego: sloty wypełniane z wypowiedzi osoby.
 * Pozycja przychodzi z V4 bez pytania, więc nie jest slotem dialogu.
 *
 * Wymagania: NFR-27
 *
 * @property barrierGroup grupa barier; `null`, dopóki osoba jej nie podała
 */
data class QuickReportFrame(val barrierGroup: BarrierGroup? = null)

/**
 * Stan dialogu zgłoszenia szybkiego. Przejścia są czystymi funkcjami: [startQuickReport] i [answer].
 *
 * Wymagania: US4.3
 */
sealed interface QuickReportDialog {
    /** Sloty wypełnione do tej pory. */
    val frame: QuickReportFrame

    /** Odpowiedź, którą dialog wypowiada w tym stanie. */
    val prompt: DialogPrompt

    /** Dialog pyta o grupę barier, bo pierwsza wypowiedź jej nie zawierała. */
    data class AskingBarrierGroup(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.ASK_BARRIER_GROUP
    }

    /**
     * Grupa barier jest wypełniona.
     *
     * TODO(#1523): następny krok to pytanie o zdjęcie.
     */
    data class BarrierGroupFilled(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.BARRIER_GROUP_FILLED
    }
}

/** Rozpoczyna dialog od pierwszej wypowiedzi [text]; grupa podana w niej pomija pytanie o grupę. */
fun startQuickReport(text: String): QuickReportDialog = fill(frame = QuickReportFrame(), text = text)

/**
 * Przejście po odpowiedzi [text]. Odpowiedź bez jednej grupy zostawia pytanie o grupę.
 *
 * TODO(#1525): pytanie innymi słowami i przejście do V4 po nieudanych próbach.
 */
fun QuickReportDialog.answer(text: String): QuickReportDialog =
    when (this) {
        is QuickReportDialog.AskingBarrierGroup -> fill(frame = frame, text = text)
        is QuickReportDialog.BarrierGroupFilled -> this
    }

private fun fill(frame: QuickReportFrame, text: String): QuickReportDialog {
    val filled = frame.copy(barrierGroup = frame.barrierGroup ?: recognizeBarrierGroup(text))
    return if (filled.barrierGroup == null) {
        QuickReportDialog.AskingBarrierGroup(filled)
    } else {
        QuickReportDialog.BarrierGroupFilled(filled)
    }
}
