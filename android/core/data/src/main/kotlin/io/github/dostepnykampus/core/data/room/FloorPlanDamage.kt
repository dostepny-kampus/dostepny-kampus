/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.first

/** Trwałe oznaczenia budynków z nieczytelnymi planami. Wymagania: BR-G3, NFR-48 */
internal class FloorPlanDamage(private val dataStore: DataStore<Preferences>) {
    suspend fun contains(symbol: String): Boolean = symbol in dataStore.data.first()[DAMAGED].orEmpty()

    suspend fun set(symbol: String, isDamaged: Boolean) {
        dataStore.edit { preferences ->
            val symbols = preferences[DAMAGED].orEmpty()
            val wasDamaged = symbol in symbols
            if (wasDamaged != isDamaged) {
                preferences[DAMAGED] = if (isDamaged) symbols + symbol else symbols - symbol
            }
        }
    }
}

/** Magazyn oznaczeń, tworzony raz na proces. */
internal fun floorPlanDamage(context: Context): FloorPlanDamage =
    FloorPlanDamage(PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("plany-pieter") })

private val DAMAGED = stringSetPreferencesKey("uszkodzone")
