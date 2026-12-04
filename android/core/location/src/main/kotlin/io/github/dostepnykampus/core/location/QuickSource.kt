/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

package io.github.dostepnykampus.core.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Qualifier

/** Źródło pozycji i włącznik lokalizacji zgłoszenia szybkiego (V4), w odróżnieniu od samego GPS pomiaru C1. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class QuickSource

/**
 * Odczyty pozycji zgłoszenia szybkiego: dostawca łączony ([LocationManager.FUSED_PROVIDER], API 31+), a gdy go brak,
 * sieć i GPS razem. W budynku brak odczytu z satelitów, a system ma pozycję z sieci. Pomiar C1 zostaje przy samym GPS
 * ([GnssPositionFixes], ADR-0001).
 *
 * Wymagania: US4.1, NFR-27
 */
internal class QuickPositionFixes(private val context: Context) : PositionSource {
    /** Odczyty od teraz, aż do przerwania zbierania. */
    override fun fixes(): Flow<PositionFix> = context.fixesFrom(fresh = true, ::quickProviders)
}

/** Dostawcy odczytów zgłoszenia szybkiego: łączony, a bez niego sieć i GPS, jeśli telefon je ma. */
internal fun quickProviders(manager: LocationManager): List<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.hasProvider(LocationManager.FUSED_PROVIDER)) {
        listOf(LocationManager.FUSED_PROVIDER)
    } else {
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).filter { it in manager.allProviders }
    }

/**
 * Włącznik lokalizacji zgłoszenia szybkiego: lokalizacja włączona w systemie, nie sam GPS. Stan od razu, a potem po
 * każdej zmianie dostawców albo trybu lokalizacji.
 *
 * Wymagania: NFR-23, NFR-27
 */
internal class QuickLocationSwitch(private val context: Context) : LocationSwitch {
    /** Stan włącznika od teraz, bez powtórzeń tej samej wartości. */
    override fun isEnabled(): Flow<Boolean> =
        callbackFlow {
            val manager = context.getSystemService(LocationManager::class.java)
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        trySend(manager.isLocationOn())
                    }
                }
            val changes = IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) changes.addAction(LocationManager.MODE_CHANGED_ACTION)
            context.registerReceiver(receiver, changes)
            trySend(manager.isLocationOn())
            awaitClose { context.unregisterReceiver(receiver) }
        }.distinctUntilChanged()
}

internal fun LocationManager.isLocationOn(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        isLocationEnabled
    } else {
        isProviderEnabled(LocationManager.GPS_PROVIDER) || isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
