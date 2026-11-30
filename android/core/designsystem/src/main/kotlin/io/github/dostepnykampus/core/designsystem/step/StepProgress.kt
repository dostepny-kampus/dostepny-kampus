/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.step

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia

/** Znacznik testowy odcinka paska wykonanego kroku. */
public const val STEP_DONE_TAG: String = "krok-wykonany"

/** Znacznik testowy odcinka paska kroku jeszcze przed osobą. */
public const val STEP_AHEAD_TAG: String = "krok-przed"

/**
 * Napis [label], np. „Krok 2 z 3”, i pod nim pasek z [count] odcinków. Odcinki do kroku [step] (od 1) są
 * wypełnione, pozostałe mają tylko obrys, więc stan nie zależy od samego koloru. Napis i pasek są jednym
 * elementem dla TalkBack: czyta [label] z postępem.
 *
 * Tokeny: napis `labelLarge` pogrubiony, odcinek wysokości [Odstepy.s] w kształcie kapsuły z obrysem
 * [Obramowania.pole], odstępy [Odstepy.s].
 *
 * Wymagania: US4.1, US5.1, NFR-18, NFR-21
 */
@Composable
public fun StepProgress(step: Int, count: Int, label: String, modifier: Modifier = Modifier) {
    val progress = ProgressBarRangeInfo(current = step.toFloat(), range = 0f..count.toFloat(), steps = count - 1)
    Column(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { progressBarRangeInfo = progress },
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = Typografia.wyroznienieWaga)
        Row(horizontalArrangement = Arrangement.spacedBy(Odstepy.s)) {
            repeat(count) { index ->
                val isDone = index < step
                val color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                val segment = Modifier.weight(1f).height(Odstepy.s).border(Obramowania.pole, color, CircleShape)
                Box(
                    modifier =
                        if (isDone) {
                            segment.background(color, CircleShape).testTag(STEP_DONE_TAG)
                        } else {
                            segment.testTag(STEP_AHEAD_TAG)
                        },
                )
            }
        }
    }
}
