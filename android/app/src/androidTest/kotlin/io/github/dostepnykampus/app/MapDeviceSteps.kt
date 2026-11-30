/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import dagger.hilt.android.EntryPointAccessors
import io.github.dostepnykampus.app.navigation.AppScreen
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import java.util.concurrent.atomic.AtomicReference

/** Reguła Compose z [MainActivity] dla testów mapy na urządzeniu. */
internal typealias MainComposeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** Czas oczekiwania na gotową mapę i węzły ekranu w testach na urządzeniu. */
internal const val MAP_READY_TIMEOUT_MS = 30_000L

/**
 * Pokazuje w aplikacji V1 ze stanem [state] i skupieniem [focus], z prawdziwym MapLibre, bez sieci i bez widoku modelu.
 *
 * Wymagania: US1.1
 */
internal fun MainComposeRule.showMap(state: CampusMapUiState, focus: MapFocus?) {
    activityRule.scenario.onActivity { activity ->
        val roles = EntryPointAccessors.fromActivity<MainActivityEntryPoint>(activity).roles()
        activity.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = roles, onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) {
                        CampusMapScreen(
                            state = state,
                            onListChange = {},
                            onSearch = {},
                            onBuildingClick = {},
                            focus = focus,
                        )
                    } else {
                        AppScreen(route)
                    }
                }
            }
        }
    }
}

/** Mapa MapLibre na ekranie, gdy jej styl jest w pełni wczytany. */
internal fun MainComposeRule.awaitReadyMap(): MapLibreMap {
    val mapRef = AtomicReference<MapLibreMap?>(null)
    waitUntil(MAP_READY_TIMEOUT_MS) {
        runOnUiThread { attachedMapView()?.getMapAsync(mapRef::set) }
        mapRef.get()?.let { map -> runOnUiThread { map.style?.isFullyLoaded == true } } == true
    }
    waitForIdle()
    return requireNotNull(mapRef.get())
}

/** Widok MapLibre przyczepiony do okna i o niezerowym rozmiarze; `null`, dopóki go nie ma. Wywołanie na wątku UI. */
internal fun MainComposeRule.attachedMapView(): MapView? =
    findAttachedMapView(activity.findViewById(android.R.id.content))

/** Czy na ekranie jest węzeł pasujący do [matcher]. */
internal fun MainComposeRule.nodeExists(matcher: SemanticsMatcher): Boolean =
    onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

/** Widok MapLibre pod [root] przyczepiony do okna i o niezerowym rozmiarze; `null`, gdy go nie ma. */
internal fun findAttachedMapView(root: View): MapView? {
    val group = root as? ViewGroup
    return when {
        root is MapView && root.isAttachedToWindow && root.width > 0 && root.height > 0 -> root
        group == null -> null
        else -> (0 until group.childCount).firstNotNullOfOrNull { findAttachedMapView(group.getChildAt(it)) }
    }
}
