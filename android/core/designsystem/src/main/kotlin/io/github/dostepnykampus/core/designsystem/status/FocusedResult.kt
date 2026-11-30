/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.semantics

/**
 * Wynik czynności osoby, który dostaje fokus, więc TalkBack czyta go od razu, także gdy powstał razem z nowym
 * ekranem. Fokus przychodzi przy każdej zmianie [result] i, gdy [isNew], zaraz po pojawieniu się. Do fokusu klawiatury
 * wynik wchodzi dopiero wtedy, gdy nim jest, więc stan pokazany przy otwarciu ekranu nie dodaje kroku.
 *
 * Wymagania: NFR-18
 *
 * @param result wynik, np. stan pozycji po czynności; jego zmiana przenosi fokus
 * @param isNew czy pojawienie się [content] już jest wynikiem, np. ekran po „Wyślij” albo błąd po próbie wysłania
 * @param modifier położenie wyniku wyznacza wołający
 * @param content treść wyniku czytana razem
 */
@Composable
public fun FocusedResult(
    result: Any?,
    isNew: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val last = remember { LastResult(value = if (isNew) Unseen else result) }
    var isResult by remember { mutableStateOf(false) }
    LaunchedEffect(result) {
        if (result != last.value) {
            last.value = result
            isResult = true
            withFrameNanos {}
            focus.requestFocus()
        }
    }
    Box(modifier.focusRequester(focus).semantics(mergeDescendants = true) {}.focusable(enabled = isResult)) {
        content()
    }
}

private object Unseen

private class LastResult(var value: Any?)
