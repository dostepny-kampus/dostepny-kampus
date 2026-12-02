/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.network.BuildConfig
import io.github.dostepnykampus.core.network.dialogue.VoiceTurnsApi
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Singleton

/** Klient HTTP silnika dialogu w grafie Hilt aplikacji. */
@Module
@InstallIn(SingletonComponent::class)
public object DialogueNetworkModule {
    /** Tury dialogu głosowego i tekstowego oraz historia sesji na adresie [BuildConfig.API_BASE_URL]. */
    @Provides
    @Singleton
    public fun voiceTurnsApi(http: OkHttpClient, json: Json): VoiceTurnsApi =
        VoiceTurnsApi(http = http, json = json, baseUrl = BuildConfig.API_BASE_URL)
}
