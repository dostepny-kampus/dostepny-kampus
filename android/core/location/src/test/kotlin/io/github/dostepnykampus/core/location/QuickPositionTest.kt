/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.location

import android.Manifest
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

/** Pozycja i włącznik lokalizacji zgłoszenia szybkiego w Robolectric. Wymagania: US4.1, NFR-23, NFR-27 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class QuickPositionTest {
    private val app = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(LocationManager::class.java)

    @Before
    fun grantLocation() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    /** Dostawca łączony wystarcza: sieć i GPS nie dostają nasłuchu, a odczyt łączony trafia do przepływu. */
    @Test
    fun usesFusedWhenPresent() =
        runTest {
            shadowOf(manager).setProviderEnabled(LocationManager.FUSED_PROVIDER, true)
            val fixes = collectFixes()
            shadowOf(manager).simulateLocation(LocationManager.FUSED_PROVIDER, location(accuracy = 17f))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("odczyt łączony w przepływie", listOf(17.0), fixes.map { it.accuracyMeters })
            assertEquals("nasłuch tylko łączonego", listOf(1, 0, 0), requestCounts())
        }

    /** Bez dostawcy łączonego odczyty idą z sieci i z GPS, oba do jednego przepływu. */
    @Test
    fun mergesNetworkAndGpsAlone() =
        runTest {
            shadowOf(manager).removeProvider(LocationManager.FUSED_PROVIDER)
            val fixes = collectFixes()
            shadowOf(manager).simulateLocation(LocationManager.NETWORK_PROVIDER, location(accuracy = 17f))
            shadowOf(manager).simulateLocation(LocationManager.GPS_PROVIDER, location(accuracy = 4f))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("odczyty z sieci i GPS", listOf(17.0, 4.0), fixes.map { it.accuracyMeters })
            assertEquals("nasłuch sieci i GPS", listOf(0, 1, 1), requestCounts())
        }

    /** Włącznik idzie za lokalizacją w systemie, nie za samym GPS. */
    @Test
    fun switchFollowsLocation() =
        runTest {
            shadowOf(manager).setLocationEnabled(false)
            val states = mutableListOf<Boolean>()
            val collecting =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    QuickLocationSwitch(app).isEnabled().collect { states += it }
                }
            shadowOf(manager).setLocationEnabled(true)
            ShadowLooper.idleMainLooper()
            shadowOf(manager).setLocationEnabled(false)
            ShadowLooper.idleMainLooper()
            collecting.cancel()
            assertEquals("stany za lokalizacją systemu", listOf(false, true, false), states)
        }

    private fun requestCounts(): List<Int> =
        listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .map { shadowOf(manager).getLocationRequests(it).size }

    private fun TestScope.collectFixes(): List<PositionFix> {
        val fixes = mutableListOf<PositionFix>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            QuickPositionFixes(app).fixes().collect { fixes += it }
        }
        return fixes
    }

    private fun location(accuracy: Float): Location =
        Location(LocationManager.GPS_PROVIDER).apply {
            longitude = 17.06
            latitude = 51.11
            elapsedRealtimeNanos = 12_345_000_000L
            time = System.currentTimeMillis()
            this.accuracy = accuracy
        }
}
