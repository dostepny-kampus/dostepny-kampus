/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PointF
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.dostepnykampus.app.navigation.AppScreen
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.campus.OUTLINE_NUMBER
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.withBarriers
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE
import org.maplibre.android.maps.MapView
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

/**
 * Sterownik kamery na prawdziwym MapLibre: wynik wyszukiwania z innego terenu to przelot, który kończy się nad
 * budynkiem w granicach nowego terenu. Granice nowego terenu przychodzą w trakcie przelotu, a MapLibre robi skok
 * kamery przy ich ustawieniu, więc test łapie przelot zatrzymany z dala od celu.
 *
 * Wymagania: US1.8, NFR-56, BR-G5
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CameraFlightDeviceTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var catalog: BuildingCatalogRepository

    @Before
    fun injectDependencies() {
        hiltRule.inject()
    }

    /**
     * Wiersz: V1, wynik wyszukiwania „T-16” z terenu „Wittigowo” przy mapie na „Kampusie głównym”: po przelocie
     * środek mapy leży w prostokącie Wittigowa, a kontur T-16 jest w widoku mapy.
     *
     * Wymagania: US1.8, NFR-56, BR-G5
     */
    @Test
    fun flightLandsOnBuilding() {
        val data = runBlocking { campusMapData(catalog.catalog()) }
        val target = data.areas.first { it.name == TARGET_AREA }.bounds
        val outline = requireNotNull(data.outlinesBySymbol[TARGET_BUILDING]) { "Brak konturu $TARGET_BUILDING" }
        dismissHelpIfShown()
        val map = awaitReadyMap()
        val tracker = MoveTracker()
        composeRule.runOnUiThread { tracker.attach(map) }
        try {
            composeRule.onNode(hasSetTextAction()).performTextInput(TARGET_BUILDING)
            val result = hasContentDescription("$TARGET_BUILDING, ", substring = true)
            composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(result) }
            composeRule.onNode(result).performClick()
            composeRule.waitUntil(FLIGHT_TIMEOUT_MS) { tracker.starts.get() > 0 && !tracker.isMoving.get() }
            composeRule.waitUntil(FLIGHT_TIMEOUT_MS) { isSettled(map, tracker) }
            val (center, visible) =
                composeRule.runOnUiThread {
                    requireNotNull(map.cameraPosition.target) to map.projection.visibleRegion.latLngBounds
                }
            val middle =
                LatLng(latitude = (outline.south + outline.north) / 2, longitude = (outline.west + outline.east) / 2)
            val moves = "ruchy kamery: ${tracker.starts.get()}"
            assertTrue("Środek mapy poza terenem $TARGET_AREA: $center, $target, $moves", center.isInside(target))
            assertTrue("$TARGET_BUILDING poza widokiem: $middle, widok $visible, $moves", visible.contains(middle))
        } finally {
            composeRule.runOnUiThread { tracker.detach(map) }
        }
    }

    /** Wiersz: V1 nad konturem budynku podstawowego po powiększeniu do 17. Wymagania: US16.2, BR-G1 */
    @Test
    fun showsMissingPlanOnMap() {
        val symbol = "A-4"
        val verifiedCatalog = runBlocking { catalog.catalog() }.copy(hasServerList = true)
        val data = campusMapData(verifiedCatalog)
        val point = data.labelPointsBySymbol.getValue(symbol)
        val target = LatLng(latitude = point.latitude, longitude = point.longitude)
        val outline = data.outlines.indexOfFirst { symbol in it }
        val focus = MapFocus.Building(symbol, command = 1L)
        showMap(CampusMapUiState(catalog = verifiedCatalog, mapData = data), focus)
        val map = awaitReadyMap()
        val notice = hasText("Nie mamy planu pięter tego budynku.")
        composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(notice) }
        composeRule.onNode(hasContentDescription("Pomniejsz")).performClick()
        composeRule.waitUntil(READY_TIMEOUT_MS) { !nodeExists(notice) }
        composeRule.onNode(hasContentDescription("Powiększ")).performClick()
        composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(notice) }
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            composeRule.runOnUiThread {
                val pixel = map.projection.toScreenLocation(target)
                map.cameraPosition.zoom >= FLOOR_PLAN_ZOOM &&
                    map.queryRenderedFeatures(pixel, BUILDINGS_LAYER).any {
                        it.getNumberProperty(OUTLINE_NUMBER)?.toInt() == outline
                    }
            }
        }
        DeviceEvidence.record("v1-basic-no-floor-plan")
    }

    @Test
    fun barrierShowsBesidePin() {
        val entries = runBlocking { catalog.catalog() }.copy(hasServerList = true)
        val entrance = entries.entrances.first { it.buildingSymbol == "A-1" && it.isForVisitors }
        val barrier =
            AcceptedBarrier(
                id = "bariera-wejscia-test",
                location = entrance.location,
                severity = Severity.HINDRANCE,
                type = BarrierType.STAIRS_AT_ENTRANCE,
                buildingSymbol = entrance.buildingSymbol,
                verifiedAt = null,
                entranceId = entrance.id,
            )
        val barriers = listOf(barrier)
        val data = campusMapData(entries).withBarriers(barriers)
        showMap(
            CampusMapUiState(catalog = entries, mapData = data, barriers = barriers),
            MapFocus.Entrance(id = entrance.id, buildingSymbol = entrance.buildingSymbol),
        )
        composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(hasText("Bariery przy tym wejściu")) }
        val map = awaitReadyMap()
        val location = LatLng(latitude = entrance.location.latitude, longitude = entrance.location.longitude)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            composeRule.runOnUiThread {
                val density = composeRule.activity.resources.displayMetrics.density
                val anchor = map.projection.toScreenLocation(location)
                val sign = PointF(anchor.x + BARRIER_PIN_GAP_DP * density, anchor.y)
                val pin = PointF(anchor.x, anchor.y - PIN_BODY_DP * density)
                map.queryRenderedFeatures(pin, "wejscie_pinezka").isNotEmpty() &&
                    map.queryRenderedFeatures(sign, "bariery").any { it.getStringProperty("id") == barrier.id }
            }
        }
        tapMap(map, location, dx = BARRIER_PIN_GAP_DP)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            nodeExists(hasContentDescription("Zaznaczona bariera:", substring = true))
        }
        composeRule.waitUntil(READY_TIMEOUT_MS) { hasRenderedPin(map, barrierId = barrier.id) }
        recordMap(map, "v1-barrier-selected")

        SystemClock.sleep(ViewConfiguration.getDoubleTapTimeout().toLong() + 1)
        tapMap(map, location)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            nodeExists(hasContentDescription("Zaznaczone wejście:", substring = true)) &&
                hasRenderedPin(map, barrierId = null)
        }
        recordMap(map, "v1-entrance-after-barrier")
    }

    private fun tapMap(map: MapLibreMap, location: LatLng, dx: Float = 0f) {
        composeRule.runOnUiThread {
            val root = composeRule.activity.findViewById<View>(android.R.id.content)
            val view = requireNotNull(findAttachedMapView(root))
            val anchor = map.projection.toScreenLocation(location)
            val x = anchor.x + dx * view.resources.displayMetrics.density
            val time = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, anchor.y, 0)
            val up = MotionEvent.obtain(time, time, MotionEvent.ACTION_UP, x, anchor.y, 0)
            try {
                view.dispatchTouchEvent(down)
                view.dispatchTouchEvent(up)
            } finally {
                down.recycle()
                up.recycle()
            }
        }
    }

    private fun hasRenderedPin(map: MapLibreMap, barrierId: String?): Boolean =
        composeRule.runOnUiThread {
            val root = composeRule.activity.findViewById<View>(android.R.id.content)
            val view = requireNotNull(findAttachedMapView(root))
            val frame = RectF(0f, 0f, view.width.toFloat(), view.height.toFloat())
            map.queryRenderedFeatures(frame, "wejscie_pinezka").any { it.getStringProperty("id") == barrierId }
        }

    private fun recordMap(map: MapLibreMap, label: String) {
        val frame = AtomicReference<Bitmap>()
        composeRule.runOnUiThread { map.snapshot(frame::set) }
        composeRule.waitUntil(READY_TIMEOUT_MS) { frame.get() != null }
        DeviceEvidence.record(label, requireNotNull(frame.get()))
    }

    @Test
    fun capturesBarrierLight() = barrierMockup(Frame("jasny", isDark = false, isLarge = false))

    @Test
    fun capturesBarrierDark() = barrierMockup(Frame("ciemny", isDark = true, isLarge = false))

    @Test
    fun capturesBarrierLarge() = barrierMockup(Frame("jasny-200", isDark = false, isLarge = true))

    @Test
    fun capturesToiletLight() = toiletMockup(Frame("jasny", isDark = false, isLarge = false))

    @Test
    fun capturesToiletDark() = toiletMockup(Frame("ciemny", isDark = true, isLarge = false))

    @Test
    fun capturesToiletLarge() = toiletMockup(Frame("jasny-200", isDark = false, isLarge = true))

    private fun barrierMockup(frame: Frame) = withCaptureViewport(frame) {
        val entries = runBlocking { catalog.catalog() }.copy(hasServerList = true)
        val entrance = entries.entrances.first { it.buildingSymbol == "A-1" && it.isForVisitors }
        val barrier =
            AcceptedBarrier(
                id = "barrier",
                location = entrance.location,
                severity = Severity.BLOCKING,
                type = BarrierType.STAIRS_AT_ENTRANCE,
                buildingSymbol = entrance.buildingSymbol,
                verifiedAt = java.time.Instant.parse("2026-10-14T10:00:00Z"),
                entranceId = entrance.id,
            )
        val barriers = listOf(barrier)
        val data = campusMapData(entries).withBarriers(barriers)
        showMap(
            state = CampusMapUiState(catalog = entries, mapData = data, barriers = barriers, isListSaved = false),
            focus = MapFocus.Entrance(id = entrance.id, buildingSymbol = entrance.buildingSymbol),
            frame = frame,
        )
        val map = awaitReadyMap()
        val point = entrance.location
        val mark = LatLng(point.latitude, point.longitude)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            composeRule.runOnUiThread {
                val px = composeRule.activity.resources.displayMetrics.density
                val anchor = map.projection.toScreenLocation(mark)
                val sign = PointF(anchor.x + BARRIER_PIN_GAP_DP * px, anchor.y)
                map.queryRenderedFeatures(sign, "bariery").any { it.getStringProperty("id") == barrier.id }
            }
        }
        tapMap(map, mark, dx = BARRIER_PIN_GAP_DP)
        composeRule.waitUntil(READY_TIMEOUT_MS) { hasRenderedPin(map, barrierId = barrier.id) }
        placePinAboveSheet(map, mark, frame.isLarge)
        recordFullFrame("m-v1-mapa-bariera-${frame.suffix}")
    }

    private fun toiletMockup(frame: Frame) = withCaptureViewport(frame) {
        val entries = runBlocking { catalog.catalog() }.copy(hasServerList = true, detailed = setOf("A-1"))
        val center = GeoPoint(longitude = 17.0619, latitude = 51.10778)
        val plan = samplePlan(center)
        showMap(
            state = CampusMapUiState(catalog = entries, mapData = campusMapData(entries), isListSaved = false),
            focus = MapFocus.Building(symbol = "A-1", command = 1, floor = plan.floor),
            plan = plan,
            frame = frame,
        )
        val map = awaitReadyMap()
        val mark = LatLng(center.latitude, center.longitude)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            composeRule.runOnUiThread {
                val point = map.projection.toScreenLocation(mark)
                map.queryRenderedFeatures(point, "plan_znaki").isNotEmpty()
            }
        }
        tapMap(map, mark)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            nodeExists(hasContentDescription("Zaznaczona toaleta", substring = true)) &&
                hasRenderedPin(map, barrierId = null)
        }
        placePinAboveSheet(map, mark, frame.isLarge)
        recordFullFrame("m-v1-mapa-plan-toaleta-${frame.suffix}")
    }

    private fun samplePlan(center: GeoPoint): ShownPlan {
        val levels =
            listOf(
                Floor(id = "P3", label = "3 piętro", order = 3),
                Floor(id = "P2", label = "2 piętro", order = 2),
                Floor(id = "P1", label = "1 piętro", order = 1),
                Floor(id = "P0", label = "Parter", order = 0),
            ).sortedBy(Floor::order)
        val source = "Przykładowy plan"
        val toilet = sampleRoom(center, "toaleta", RoomCategory.ACCESSIBLE_TOILET)
        val corridor = sampleRoom(GeoPoint(center.longitude + 0.00009, center.latitude), "korytarz", RoomCategory.CORRIDOR)
        val rooms = RoomList(source, rectangle(center, 0.00023, 0.00010), listOf(toilet, corridor))
        return ShownPlan(building = "A-1", floors = levels, floor = "P2", rooms = mapOf("P2" to rooms))
    }

    private fun sampleRoom(center: GeoPoint, id: String, category: RoomCategory): Room =
        Room(
            id = id,
            number = null,
            function = id,
            category = category,
            geometry = rectangle(center, 0.00004, 0.000025),
            labelPoint = center,
            isLabelled = false,
        )

    private fun rectangle(center: GeoPoint, x: Double, y: Double): GeoPolygon {
        val west = center.longitude - x
        val east = center.longitude + x
        val south = center.latitude - y
        val north = center.latitude + y
        val first = GeoPoint(longitude = west, latitude = south)
        return GeoPolygon(
            listOf(listOf(first, GeoPoint(east, south), GeoPoint(east, north), GeoPoint(west, north), first)),
        )
    }

    private fun placePinAboveSheet(map: MapLibreMap, mark: LatLng, isLarge: Boolean) {
        repeat(if (isLarge) 3 else 1) {
            composeRule.waitForIdle()
            SystemClock.sleep(450)
            composeRule.runOnUiThread {
                val root = composeRule.activity.findViewById<View>(android.R.id.content)
                val view = requireNotNull(findAttachedMapView(root))
                val point = map.projection.toScreenLocation(mark)
                val current = map.cameraPosition
                val center = map.projection.toScreenLocation(current.target ?: mark)
                val y = view.height * if (isLarge) 0.38f else 0.32f
                val target = map.projection.fromScreenLocation(
                    PointF(center.x + point.x - view.width * 0.51f, center.y + point.y - y),
                )
                val update = CameraPosition.Builder(current).target(target).build()
                map.moveCamera(CameraUpdateFactory.newCameraPosition(update))
            }
        }
        composeRule.waitForIdle()
    }

    private fun withCaptureViewport(frame: Frame, capture: () -> Unit) {
        if (android.os.Build.VERSION.SDK_INT != 26) return
        val size = if (frame.isLarge) "460x1270" else "480x1130"
        try {
            DeviceEvidence.shell("wm size $size")
            DeviceEvidence.shell("wm density 160")
            val width = size.substringBefore('x').toInt()
            composeRule.waitUntil(READY_TIMEOUT_MS) {
                composeRule.runOnUiThread {
                    val metrics = composeRule.activity.resources.displayMetrics
                    metrics.widthPixels == width && metrics.densityDpi == 160
                }
            }
            capture()
        } finally {
            DeviceEvidence.shell("wm density reset")
            DeviceEvidence.shell("wm size reset")
        }
    }

    private fun recordFullFrame(label: String) {
        composeRule.waitForIdle()
        SystemClock.sleep(500)
        val frame = AtomicReference<Bitmap>()
        val copyStatus = AtomicInteger(-1)
        composeRule.runOnUiThread {
            val window = composeRule.activity.window
            val decor = window.decorView
            val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(window, bitmap, { status ->
                if (status == PixelCopy.SUCCESS) frame.set(bitmap) else bitmap.recycle()
                copyStatus.set(status)
            }, Handler(Looper.getMainLooper()))
        }
        composeRule.waitUntil(READY_TIMEOUT_MS) { copyStatus.get() != -1 }
        frame.get()?.let { DeviceEvidence.record("$label-window", it) }
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val output = automation.executeShellCommand("screencap -p")
        val bitmap = ParcelFileDescriptor.AutoCloseInputStream(output).use { BitmapFactory.decodeStream(it) }
        DeviceEvidence.record(label, checkNotNull(bitmap) { "Brak zrzutu ekranu z screencap" })
    }

    private data class Frame(val suffix: String, val isDark: Boolean, val isLarge: Boolean)

    private fun showMap(state: CampusMapUiState, focus: MapFocus, plan: ShownPlan? = null, frame: Frame? = null) {
        composeRule.activityRule.scenario.onActivity { activity ->
            val roles = EntryPointAccessors.fromActivity<MainActivityEntryPoint>(activity).roles()
            activity.setContent {
                val density = LocalDensity.current
                val scale = if (frame?.isLarge == true) 2f else density.fontScale
                CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                    DostepnyKampusTheme(darkTheme = frame?.isDark ?: false) {
                    AppShell(firstLaunch = false, roles = roles, onFirstHelpLeft = {}) { route ->
                        if (route is MapRoute) {
                            CampusMapScreen(
                                state = state,
                                onListChange = {},
                                onSearch = {},
                                onBuildingClick = {},
                                focus = focus,
                                plan = plan,
                            )
                        } else {
                            AppScreen(route)
                        }
                    }
                }
                }
            }
        }
    }

    private fun isSettled(map: MapLibreMap, tracker: MoveTracker): Boolean {
        val before = tracker.starts.get()
        val position = composeRule.runOnUiThread { map.cameraPosition.target }
        Thread.sleep(SETTLE_PAUSE_MS)
        val after = composeRule.runOnUiThread { map.cameraPosition.target }
        return !tracker.isMoving.get() && tracker.starts.get() == before && position == after
    }

    private fun dismissHelpIfShown() {
        val skip = hasText(SKIP_HELP_TEXT)
        val area = hasContentDescription(MAIN_AREA_BUTTON_DESCRIPTION)
        composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(skip) || nodeExists(area) }
        if (nodeExists(skip)) composeRule.onNode(skip).performClick()
        composeRule.waitUntil(READY_TIMEOUT_MS) { nodeExists(area) }
    }

    private fun awaitReadyMap(): MapLibreMap {
        val mapRef = AtomicReference<MapLibreMap?>(null)
        composeRule.waitUntil(READY_TIMEOUT_MS) {
            composeRule.runOnUiThread {
                val root = composeRule.activity.findViewById<View>(android.R.id.content)
                findAttachedMapView(root)?.getMapAsync(mapRef::set)
            }
            mapRef.get()?.let { map -> composeRule.runOnUiThread { map.style?.isFullyLoaded == true } } == true
        }
        composeRule.waitForIdle()
        return requireNotNull(mapRef.get())
    }

    private fun findAttachedMapView(root: View): MapView? {
        val group = root as? ViewGroup
        return when {
            root is MapView && root.isAttachedToWindow && root.width > 0 && root.height > 0 -> root
            group == null -> null
            else -> (0 until group.childCount).firstNotNullOfOrNull { findAttachedMapView(group.getChildAt(it)) }
        }
    }

    private fun nodeExists(matcher: SemanticsMatcher): Boolean =
        composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun LatLng.isInside(bounds: CampusBounds): Boolean =
        longitude in bounds.west..bounds.east && latitude in bounds.south..bounds.north

    private class MoveTracker {
        val isMoving = AtomicBoolean(false)
        val starts = AtomicInteger(0)
        private val startListener =
            MapLibreMap.OnCameraMoveStartedListener { reason ->
                isMoving.set(true)
                if (reason != REASON_API_GESTURE) starts.incrementAndGet()
            }
        private val idleListener = MapLibreMap.OnCameraIdleListener { isMoving.set(false) }

        fun attach(map: MapLibreMap) {
            map.addOnCameraMoveStartedListener(startListener)
            map.addOnCameraIdleListener(idleListener)
        }

        fun detach(map: MapLibreMap) {
            map.removeOnCameraMoveStartedListener(startListener)
            map.removeOnCameraIdleListener(idleListener)
        }
    }

    private companion object {
        const val TARGET_BUILDING = "T-16"
        const val TARGET_AREA = "Wittigowo"
        const val BUILDINGS_LAYER = "budynki"
        const val FLOOR_PLAN_ZOOM = 17.0
        const val BARRIER_PIN_GAP_DP = 48f
        const val PIN_BODY_DP = 24f
        const val SKIP_HELP_TEXT = "Pomiń instrukcję"
        const val MAIN_AREA_BUTTON_DESCRIPTION = "Teren: Kampus główny. Zmień teren"
        const val READY_TIMEOUT_MS = 30_000L
        const val FLIGHT_TIMEOUT_MS = 10_000L
        const val SETTLE_PAUSE_MS = 500L
    }
}
