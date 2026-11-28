/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dostepnykampus.feature.voice.VoiceDialogSession
import io.github.dostepnykampus.feature.voice.VoiceScreenState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Model widoku ekranu dialogu głosowego: uruchamia [VoiceDialogSession] z [newSession] i wystawia jej stan
 * w [state]. Jedna rozmowa naraz; zamknięcie ekranu przerywa nagrywanie i rozpoznawanie.
 *
 * TODO(#1536): wstrzykiwanie sesji przez Hilt.
 *
 * Wymagania: US4.3
 *
 * @param newSession nowa sesja, która każdą zmianę stanu oddaje podanej funkcji
 */
internal class VoiceDialogViewModel(private val newSession: ((VoiceScreenState) -> Unit) -> VoiceDialogSession) :
    ViewModel() {
    private val current = MutableStateFlow<VoiceScreenState>(VoiceScreenState.Listening)
    private var conversation: Job? = null

    /** Stan ekranu: słucham, rozpoznaję, pytanie, aparat albo koniec rozmowy. */
    val state: StateFlow<VoiceScreenState> = current.asStateFlow()

    /** Zaczyna rozmowę; gdy jedna już trwa, nic nie robi. */
    fun start() {
        if (conversation?.isActive == true) return
        conversation = viewModelScope.launch { newSession { current.value = it }.run() }
    }

    /** Przerywa trwającą rozmowę, np. po „Wpisz zamiast mówić”. */
    fun stop() {
        conversation?.cancel()
    }
}
