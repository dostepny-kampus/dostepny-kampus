/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

/** `true` po potwierdzeniu, anulowaniu albo przejściu do V4: dialog już nie odpowiada. */
internal fun QuickReportDialog.isFinished(): Boolean =
    this is QuickReportDialog.Confirmed || this is QuickReportDialog.Cancelled || this is QuickReportDialog.ToForm

/** Cisza albo szum: transkrypcja bez liter i cyfr nie jest odpowiedzią. */
internal fun isSilenceOrNoise(text: String): Boolean = normalizeSpeechText(text).none { it.isLetterOrDigit() }

/**
 * Stan po kroku: krok bez postępu (ten sam stan i ramka co [before]) to niezrozumiana odpowiedź, która zwiększa
 * licznik, a po [MAX_MISSES] z rzędu prowadzi do V4.
 */
internal fun QuickReportDialog.missOrProgress(before: QuickReportDialog): QuickReportDialog {
    if (this::class != before::class || frame != before.frame) return this
    val misses = before.misses + 1
    return if (misses >= MAX_MISSES) QuickReportDialog.ToForm(frame) else before.withMisses(misses)
}

private fun QuickReportDialog.withMisses(misses: Int): QuickReportDialog =
    when (this) {
        is QuickReportDialog.AskingBarrierGroup -> copy(misses = misses)
        is QuickReportDialog.PhotoMissing -> copy(misses = misses)
        is QuickReportDialog.Confirming -> copy(misses = misses)
        is QuickReportDialog.AwaitingPhoto -> this
        is QuickReportDialog.Confirmed, is QuickReportDialog.ToForm, is QuickReportDialog.Cancelled -> this
    }
