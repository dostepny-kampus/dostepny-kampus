/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.area

import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.rememberMapStyle
import io.github.dostepnykampus.feature.map.style.Basemap
import io.github.dostepnykampus.feature.map.style.MapStyleColors
import io.github.dostepnykampus.feature.map.style.campusMapShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Styl mapy wczytywany przy zmianie motywu, a nie terenu: teren z [MapStyleOwner] idzie do stylu przez źródła. */
@RunWith(RobolectricTestRunner::class)
class FlightStyleTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val main = areaOf(CampusBounds(west = 0.0, south = 0.0, east = 0.01, north = 0.01), minZoom = 14.5)
    private val other = areaOf(CampusBounds(west = 0.03, south = 0.0, east = 0.04, north = 0.01), minZoom = 15.0)
    private val night =
        MapStyleColors(land = "#20272B", building = "#BFE0EC", buildingOutline = "#004E5E", selectedOutline = "#001F27")
    private val owner = MapStyleOwner(main)
    private val builds = mutableListOf<String>()
    private val styles = mutableListOf<String?>()
    private val shown = mutableListOf<StyleArea>()

    /** Przelot na inny teren ze zdarzeń sterownika kamery zmienia teren, ale nie wczytuje stylu od nowa. */
    @Test
    fun keepsStyleThroughAreaFlight() {
        show(night)
        compose.runOnIdle {
            owner.started(motion = CameraMotion.FLIGHT, zoom = 16.0)
            owner.area(next = other, zoom = 16.0)
        }
        compose.runOnIdle { owner.rested(zoom = 12.0) }
        compose.runOnIdle {
            assertEquals("pokazany teren po przelocie", other, shown.last())
            assertEquals("styl zbudowany raz", 1, builds.size)
            assertEquals("ten sam styl po przelocie", styles.first(), styles.last())
        }
    }

    /** Zmiana terenu bez przelotu, także z podkładem bez minimalnego powiększenia, nie buduje stylu drugi raz. */
    @Test
    fun keepsStyleOnPlainAreaChange() {
        show(night)
        compose.runOnIdle { owner.area(next = other, zoom = 16.0) }
        compose.runOnIdle { owner.area(next = areaOf(other.area.bounds, minZoom = 0.0), zoom = 16.0) }
        compose.runOnIdle { owner.rested(zoom = 16.0) }
        compose.runOnIdle {
            assertNotEquals("teren się zmienił", main, shown.last())
            assertEquals("styl zbudowany raz", 1, builds.size)
        }
    }

    private fun show(colors: MapStyleColors) {
        compose.setContent {
            val area = owner.shown
            val style =
                rememberMapStyle(selection = area.area, colors = colors, basemap = area.basemap) { box, palette, map ->
                    campusMapShell(selection = box, colors = palette, basemap = map).also(builds::add)
                }
            SideEffect {
                shown += area
                styles += style
            }
        }
    }

    private fun areaOf(bounds: CampusBounds?, minZoom: Double): StyleArea =
        styleAreaOf(selection = MapSelection(bounds = bounds), basemap = Basemap(minZoom = minZoom))
}
