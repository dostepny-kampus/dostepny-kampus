/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val INTERVAL_MILLIS = 1_000L

private const val NANOS_IN_MILLI = 1_000_000L

private const val MAX_LAST_KNOWN_AGE_NANOS = 120_000_000_000L

/**
 * Odczyty z odbiornika GNSS telefonu dla pomiaru na ekranie C1.
 *
 * Bierze tylko dostawcę GPS z systemowego [LocationManager], bez pozycji z sieci, więc każdy odczyt pochodzi z
 * satelitów, a stan satelitów da się czytać z tego samego odbiornika (`GnssStatus`, ADR-0001). Nasłuch trwa, dopóki
 * ktoś zbiera przepływ, i znika razem z nim, więc lokalizacja działa tylko przy otwartym ekranie. Bez
 * zgody na dokładną lokalizację przepływ kończy się [SecurityException]; o zgodę prosi ekran.
 * Odczyt przychodzi co sekundę, bo ekran C1 odświeża dokładność co najwyżej co 1 s.
 *
 * Wymagania: US6.1, NFR-27, NFR-2
 */
internal class GnssPositionFixes(private val context: Context) : PositionSource {
    /** Odczyty od teraz, aż do przerwania zbierania; czas odczytu z zegara monotonicznego telefonu. */
    override fun fixes(): Flow<PositionFix> = context.fixesFrom { listOf(LocationManager.GPS_PROVIDER) }
}

/**
 * Odczyty od dostawców wskazanych przez [providersOf], scalone w jeden przepływ, co sekundę. Nasłuch znika razem ze
 * zbieraniem; bez zgody na dokładną lokalizację przepływ kończy się [SecurityException]. Z [fresh] przepływ zaczyna
 * od najnowszej znanej pozycji nie starszej niż 2 minuty i prosi system o wysoką dokładność.
 */
internal fun Context.fixesFrom(
    fresh: Boolean = false,
    providersOf: (LocationManager) -> List<String>,
): Flow<PositionFix> =
    callbackFlow {
        val manager = getSystemService(LocationManager::class.java)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val providers = providersOf(manager)
            if (fresh) providers.newestLastKnown(manager)?.let { trySend(it.toFix()) }
            val listener = LocationListenerCompat { location -> trySend(location.toFix()) }
            val quality =
                if (fresh) {
                    LocationRequestCompat.QUALITY_HIGH_ACCURACY
                } else {
                    LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY
                }
            val request = LocationRequestCompat.Builder(INTERVAL_MILLIS).setQuality(quality).build()
            providers.forEach { provider ->
                if (fresh) {
                    LocationManagerCompat.requestLocationUpdates(
                        manager,
                        provider,
                        request,
                        ContextCompat.getMainExecutor(this@fixesFrom),
                        listener,
                    )
                } else {
                    manager.requestLocationUpdates(provider, INTERVAL_MILLIS, 0f, listener, Looper.getMainLooper())
                }
            }
            awaitClose { LocationManagerCompat.removeUpdates(manager, listener) }
        } else {
            close(SecurityException("Brak zgody na dokładną lokalizację"))
        }
    }

private fun List<String>.newestLastKnown(manager: LocationManager): Location? {
    val now = SystemClock.elapsedRealtimeNanos()
    return mapNotNull { provider -> lastKnown(manager, provider) }
        .filter { now - it.elapsedRealtimeNanos <= MAX_LAST_KNOWN_AGE_NANOS }
        .maxByOrNull { it.elapsedRealtimeNanos }
}

private fun lastKnown(manager: LocationManager, provider: String): Location? =
    try {
        manager.getLastKnownLocation(provider)
    } catch (_: SecurityException) {
        null
    }

/** Odczyt bez promienia ufności dostaje dokładność NaN, którą uśrednianie pomija. */
internal fun Location.toFix(): PositionFix =
    PositionFix(
        point = GeoPoint(longitude = longitude, latitude = latitude),
        accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else Double.NaN,
        elapsedMillis = elapsedRealtimeNanos / NANOS_IN_MILLI,
    )
