/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import android.graphics.PointF
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.BARRIER_SEVERITY
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.ENTRANCE_BARRIER_DP
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.campus.NO_SERVER
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.style.BARRIERS_LAYER
import io.github.dostepnykampus.feature.map.style.BARRIER_SIGN_DP
import io.github.dostepnykampus.feature.map.style.ENTRANCES_LAYER
import io.github.dostepnykampus.feature.map.style.ENTRANCE_MARK_DP
import io.github.dostepnykampus.feature.map.style.MARKS_MIN_ZOOM
import io.github.dostepnykampus.feature.map.style.SelectionLook
import io.github.dostepnykampus.feature.map.style.asStyleText
import io.github.dostepnykampus.feature.map.style.campusMapStyle
import io.github.dostepnykampus.feature.map.style.entranceMarkImage
import io.github.dostepnykampus.feature.map.style.layerById
import io.github.dostepnykampus.feature.map.style.obj
import io.github.dostepnykampus.feature.map.style.selectionLook
import io.github.dostepnykampus.feature.map.style.styleColors
import io.github.dostepnykampus.feature.map.style.text
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Pełna scena mapy V1 dla znaku bariery przy wejściu głównym budynku A-1 na widoku zastępczym mapy, stylu
 * MapLibre i wyborze znaku dotknięciem.
 *
 * Wymagania: US1.5, US2.2, BR-8, NFR-17
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class EntranceBarrierSceneTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var shownData: CampusMapData? = null
    private var shownSelection: MapSelection? = null
    private var touchSign: (TouchSign, String) -> Unit = { _, _ -> }
    private lateinit var viewModel: CampusMapViewModel
    private val fakeMap =
        CampusMapView { data, selection, _, _, _, _, _, _, onSignTouch, modifier ->
            shownData = data
            shownSelection = selection
            touchSign = onSignTouch
            Box(modifier.fillMaxSize())
        }

    /**
     * Scenariusz (przykład: 16): przegladanie-mapy.feature: Znak bariery przy wejściu stoi obok znaku wejścia.
     *
     * Wymagania: US1.5, US2.2, BR-8, NFR-17
     */
    @Test
    fun showsBarrierAtEntranceAtZoom16() {
        val (data, selection) = startScene()
        val look = selectionLook(data, selection)
        val style = styleJson(data, selection)
        assertNull("bez zaznaczonego budynku", selection.building)
        assertTrue("znak wejścia ukryty przy powiększeniu 16", look.entrancesMinZoom > ZOOM_16)
        assertEquals(
            "próg warstwy wejść w stylu powyżej powiększenia 16",
            MARKS_MIN_ZOOM,
            style
                .layerById(ENTRANCES_LAYER)
                .getValue("minzoom")
                .jsonPrimitive
                .double,
            0.0,
        )
        assertEquals(
            "przesunięcie warstwy barier w stylu równe regule obok wejścia",
            look.besideEntrance.signOffset(),
            style.layerById(BARRIERS_LAYER).obj("layout").getValue("icon-offset"),
        )
        val barrierJson = singleBlockingBarrier(data)
        assertFalse(
            "znak bariery przy powiększeniu 16 nie przesuwa się obok wejścia",
            look.besideEntrance.isBeside(zoom = ZOOM_16, building = BUILDING),
        )
        assertEquals(
            "znak bariery przy powiększeniu 16 stoi w punkcie wejścia",
            PointF(0f, 0f),
            mapLibreBarrier(data).signOffset(beside = look.besideEntrance, zoom = ZOOM_16),
        )
        assertEquals(
            "punkt bariery leży w punkcie wejścia",
            listOf(ENTRANCE_POINT.longitude, ENTRANCE_POINT.latitude),
            barrierCoordinates(barrierJson),
        )
        assertEquals(
            "wybór dotykiem trafia barierę przy ukrytym znaku wejścia",
            MapTouch.Sign(TouchSign.BARRIER, BLOCKING_ID),
            touchAt(under = TouchSign.BARRIER, near = listOf(TouchSign.BARRIER)),
        )
        openAndVerifyBarrierSheet()
    }

    /**
     * Scenariusz (przykład: 18): przegladanie-mapy.feature: Znak bariery przy wejściu stoi obok znaku wejścia.
     *
     * Wymagania: US1.5, US2.2, BR-8, NFR-17
     */
    @Test
    fun showsBarrierBesideEntrance() {
        val (data, selection) = startScene()
        val look = selectionLook(data, selection)
        val style = styleJson(data, selection)
        val plainData = campusMapData(checkNotNull(viewModel.uiState.value.catalog))
        val plainStyle = styleJson(plainData, plainData.selection())
        assertNull("bez zaznaczonego budynku", selection.building)
        assertTrue("znak wejścia widoczny przy powiększeniu 18", look.entrancesMinZoom <= ZOOM_18)
        assertEquals(
            "warstwa wejść bez filtra przy braku zaznaczenia",
            """["!",false]""",
            style.layerById(ENTRANCES_LAYER).getValue("filter").toString(),
        )
        assertEquals("wejście ma te same dane co bez barier", plainData.entrances, data.entrances)
        assertEquals(
            "warstwa wejść ma ten sam obraz oznaczenia co bez barier",
            plainStyle.layerById(ENTRANCES_LAYER).obj("layout").getValue("icon-image"),
            style.layerById(ENTRANCES_LAYER).obj("layout").getValue("icon-image"),
        )
        assertEquals(
            "oznaczenie głównego wejścia zostaje niedostępne",
            EntranceMarking.INACCESSIBLE.name,
            entranceMarking(data),
        )
        assertTrue(
            "obraz oznaczenia niedostępnego istnieje w warstwie wejść",
            entranceMarkImage(EntranceMarking.INACCESSIBLE) in
                style
                    .layerById(ENTRANCES_LAYER)
                    .obj("layout")
                    .getValue("icon-image")
                    .toString(),
        )
        assertBarrierBesideWall(data, look)
        assertTouchOnBothSigns()
    }

    private fun assertBarrierBesideWall(data: CampusMapData, look: SelectionLook) {
        val barrierJson = singleBlockingBarrier(data)
        assertEquals(
            "punkt bariery wychodzi z punktu wejścia",
            listOf(ENTRANCE_POINT.longitude, ENTRANCE_POINT.latitude),
            barrierCoordinates(barrierJson),
        )
        assertTrue(
            "znak bariery przy powiększeniu 18 stoi obok znaku wejścia",
            look.besideEntrance.isBeside(zoom = ZOOM_18, building = BUILDING),
        )
        val offset = mapLibreBarrier(data).signOffset(beside = look.besideEntrance, zoom = ZOOM_18)
        assertEquals(
            "przesunięcie na zewnątrz wschodniej ściany równe stykowi obu znaków",
            ENTRANCE_BARRIER_DP.toFloat(),
            offset.x,
            OFFSET_DELTA,
        )
        assertEquals("brak przesunięcia wzdłuż wschodniej ściany", 0f, offset.y, OFFSET_DELTA)
        assertEquals(
            "odstęp środków równy sumie połów obu znaków (oba się stykają)",
            ENTRANCE_MARK_DP / 2.0 + BARRIER_SIGN_DP / 2.0,
            ENTRANCE_BARRIER_DP,
            0.0,
        )
    }

    private fun assertTouchOnBothSigns() {
        val both = listOf(TouchSign.BARRIER, TouchSign.ENTRANCE)
        assertEquals(
            "dotknięcie znaku bariery wybiera barierę",
            MapTouch.Sign(TouchSign.BARRIER, BLOCKING_ID),
            touchAt(under = TouchSign.BARRIER, near = both),
        )
        openAndVerifyBarrierSheet()
        assertEquals(
            "dotknięcie obrazu widocznego znaku wejścia wygrywa z zasięgiem stykającej się bariery",
            MapTouch.Sign(TouchSign.ENTRANCE, ENTRANCE_ID),
            touchAt(under = TouchSign.ENTRANCE, near = both),
        )
        openAndVerifyEntranceSheet()
    }

    private fun touchAt(under: TouchSign, near: List<TouchSign>): MapTouch =
        chooseTouch(
            signsUnder = { sign -> signId(sign).takeIf { sign == under }.orEmpty() },
            signsNear = { sign -> signId(sign).takeIf { sign in near }.orEmpty() },
            outlines = OutlinesQuery(hit = { emptyList() }, near = { emptyList() }),
        )

    private fun signId(sign: TouchSign): List<String> =
        when (sign) {
            TouchSign.BARRIER -> listOf(BLOCKING_ID)

            TouchSign.ENTRANCE -> listOf(ENTRANCE_ID)

            TouchSign.PLAN,
            TouchSign.REMARK,
            TouchSign.RAMP,
            TouchSign.ROOM_STEP,
            TouchSign.ROOM,
            -> emptyList()
        }

    private fun startScene(): Pair<CampusMapData, MapSelection> {
        val repository = BuildingCatalogRepository(ioContext = EmptyCoroutineContext) { CATALOG_JSON }
        val accepted = listOf(HINDRANCE_BARRIER, BLOCKING_BARRIER)
        viewModel =
            CampusMapViewModel(
                repository = repository,
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = NO_SERVER.copy(barriers = { accepted }),
            )
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = fakeMap,
                )
            }
        }
        compose.waitUntil {
            val current = viewModel.uiState.value
            val areBarriersReady = shownData?.let { barrierFeatures(it).size } == 1
            current.catalog != null &&
                current.mapData != null &&
                current.barriers.size == accepted.size &&
                areBarriersReady &&
                shownSelection != null
        }
        compose.waitForIdle()
        return checkNotNull(shownData) to checkNotNull(shownSelection)
    }

    private fun openAndVerifyBarrierSheet() {
        compose.runOnIdle { touchSign(TouchSign.BARRIER, BLOCKING_ID) }
        compose.onNodeWithText("Blokada").assertExists("uciążliwość „Blokada” w arkuszu bariery")
        compose.onNodeWithText("Schody przy wejściu").assertExists("typ bariery w arkuszu bariery")
        compose
            .onNodeWithText("Budynek $BUILDING", useUnmergedTree = true)
            .assertExists("wiersz budynku w arkuszu bariery")
        compose.runOnIdle {
            assertEquals("zaznaczona bariera na mapie", BLOCKING_ID, shownSelection?.barrier)
            assertNull("bez pinezki wejścia przy arkuszu bariery", shownSelection?.entrance)
        }
        compose.onNodeWithText("Zamknij").performClick()
        compose.onNodeWithText("Schody przy wejściu").assertDoesNotExist()
    }

    private fun openAndVerifyEntranceSheet() {
        compose.runOnIdle { touchSign(TouchSign.ENTRANCE, ENTRANCE_ID) }
        compose.onNodeWithText("Wejście").assertExists("nagłówek arkusza wejścia")
        compose
            .onNodeWithText("Budynek $BUILDING", useUnmergedTree = true)
            .assertExists("wiersz budynku w arkuszu wejścia")
        compose.onNodeWithText("Niedostępne, wejście główne").assertExists("oznaczenie głównego wejścia w arkuszu")
        compose.onNodeWithText("Wejście główne").assertExists("nazwa głównego wejścia w arkuszu")
        compose.onNodeWithText("Bariery przy tym wejściu").performScrollTo().assertExists("grupa barier przy wejściu")
        compose.onNodeWithText("Schody przy wejściu").performScrollTo().assertExists("blokada w arkuszu wejścia")
        compose.runOnIdle { assertEquals("zaznaczone wejście w arkuszu", ENTRANCE_ID, shownSelection?.entrance?.id) }
    }

    private fun singleBlockingBarrier(data: CampusMapData): JsonObject {
        val features = barrierFeatures(data)
        assertEquals("kilka barier przy jednym wejściu daje jeden znak", 1, features.size)
        val properties = features.single().obj("properties")
        assertEquals(
            "wybrana najwyższa uciążliwość „Blokada”",
            Severity.BLOCKING.name,
            properties.text(BARRIER_SEVERITY),
        )
        return features.single()
    }

    private fun barrierFeatures(data: CampusMapData): List<JsonObject> =
        data.barriers.jsonObject
            .getValue("features")
            .jsonArray
            .map { it.jsonObject }

    private fun barrierCoordinates(feature: JsonObject): List<Double> =
        feature
            .obj("geometry")
            .getValue("coordinates")
            .jsonArray
            .map { it.jsonPrimitive.double }

    private fun mapLibreBarrier(data: CampusMapData): Feature =
        FeatureCollection
            .fromJson(data.barriers.asStyleText())
            .features()
            .orEmpty()
            .single()

    private fun entranceMarking(data: CampusMapData): String =
        data.entrances.jsonObject
            .getValue("features")
            .jsonArray
            .single()
            .jsonObject
            .obj("properties")
            .text("marking")

    private fun styleJson(data: CampusMapData, selection: MapSelection): JsonObject =
        Json.parseToJsonElement(campusMapStyle(data = data, selection = selection, colors = styleColors())).jsonObject

    private companion object {
        const val BUILDING = "A-1"
        const val ENTRANCE_ID = "node/1"
        const val HINDRANCE_ID = "b-utrudnienie"
        const val BLOCKING_ID = "b-blokada"
        const val ZOOM_16 = 16.0
        const val ZOOM_18 = 18.0
        const val OFFSET_DELTA = 0.1f
        val ENTRANCE_POINT = GeoPoint(longitude = 17.0623, latitude = 51.1075)
        val HINDRANCE_BARRIER =
            AcceptedBarrier(
                id = HINDRANCE_ID,
                location = ENTRANCE_POINT,
                severity = Severity.HINDRANCE,
                type = BarrierType.THRESHOLD,
                buildingSymbol = BUILDING,
                verifiedAt = null,
                entranceId = ENTRANCE_ID,
            )
        val BLOCKING_BARRIER =
            AcceptedBarrier(
                id = BLOCKING_ID,
                location = ENTRANCE_POINT,
                severity = Severity.BLOCKING,
                type = BarrierType.STAIRS_AT_ENTRANCE,
                buildingSymbol = BUILDING,
                verifiedAt = null,
                entranceId = ENTRANCE_ID,
            )
        val CATALOG_JSON =
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["$BUILDING"],""" +
                """"display_name":"Budynek główny","osm_id":"way/1"},""" +
                """"geometry":{"type":"Polygon","coordinates":""" +
                """[[[17.0615,51.1073],[17.0623,51.1073],[17.0623,51.1077],[17.0615,51.1077],[17.0615,51.1073]]]}},""" +
                """{"type":"Feature","properties":{"kind":"entrance","symbols":["$BUILDING"],""" +
                """"osm_id":"$ENTRANCE_ID","entrance":"main","wheelchair":"no","ref":"Wejście główne"},""" +
                """"geometry":{"type":"Point","coordinates":[17.0623,51.1075]}}]}"""
    }
}
