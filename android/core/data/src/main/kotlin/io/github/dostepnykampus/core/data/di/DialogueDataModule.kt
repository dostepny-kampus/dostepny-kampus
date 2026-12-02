/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.data.dialogue.NetworkVoiceDialogue
import io.github.dostepnykampus.core.data.dialogue.VoiceDialogue
import io.github.dostepnykampus.core.network.dialogue.VoiceTurnsApi

/** Repozytorium dialogu głosowego w grafie Hilt aplikacji. */
@Module
@InstallIn(SingletonComponent::class)
internal object DialogueDataModule {
    /** Rozmowa głosowa i tekstowa z silnikiem dialogu na serwerze. Wymagania: US4.2, US4.3 */
    @Provides
    fun voiceDialogue(api: VoiceTurnsApi): VoiceDialogue = NetworkVoiceDialogue(api)
}
