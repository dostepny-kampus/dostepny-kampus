/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.campus.SelectedEntrance
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Styl mapy przy zaznaczonym budynku: syntetyczny katalog „Budynek testowy” i „Budynek obok” (nie dane PWr)
 * z wejściem każdego budynku i jednym wejściem wspólnym.
 *
 * Wymagania: US1.4, US2.1, US2.8
 */
class CampusMapSelectionStyleTest {
    private val at = GeoPoint(longitude = 0.25, latitude = 0.5)
    private val catalog =
        BuildingCatalog(
            buildings = listOf(building("A-1", name = "Budynek testowy"), building("A-2", name = "Budynek obok")),
            entrances =
                listOf("w1" to "A-1", "w2" to "A-2", "w3" to "A-1", "w3" to "A-2").map { (id, symbol) ->
                    entrance(id = id, symbol = symbol)
                },
            attribution = "",
        )
    private val colors =
        MapStyleColors(
            land = "#E8EDEE",
            building = "#BFE0EC",
            buildingOutline = "#004E5E",
            selectedOutline = "#001F27",
        )
    private val data = campusMapData(catalog)
    private val levelFill = """["case",["==",["get","detailed"],true],"#BFE0EC","#BFE0EC"]"""

    /** Wiersz: V2, „Mapa nad małą kartą”: zaznaczony budynek ma barwę PWr, sąsiednie są przygaszone. */
    @Test
    fun dimsNeighbours() {
        val look = selectionLook(data, data.selection(building = "A-1"))
        assertEquals(listOf(false, true), look.dimmed, "przygaszony tylko kontur A-2")
    }

    /**
     * Przygaszony budynek zostaje w swojej barwie: barwa tła i konturu nie zależy od stanu obiektu, a krycie to to
     * samo wyrażenie stanu przy każdym zaznaczeniu. Zaznaczenie nie wymaga więc nowego układu kafelków i budynki nie
     * są przez chwilę czarne ani szare. Wymagania: US2.8, NFR-16, NFR-56
     */
    @Test
    fun keepsColoursOnSelection() {
        val plan = """["boolean",["feature-state","$UNDER_PLAN_STATE"],false]"""
        val state = """["boolean",["feature-state","$DIMMED_STATE"],false]"""
        listOf(style(), style(building = "A-1")).forEach { style ->
            val fill = style.layer(BUILDINGS_LAYER)
            assertEquals(levelFill, fill.paint("fill-color"), "Barwa tła zależy od przygaszenia")
            assertEquals("""["case",$plan,0.0,$state,0.4,1.0]""", fill.paint("fill-opacity"), "Krycie tła")
            val outline = style.layer("kontury")
            assertEquals("\"#004E5E\"", outline.paint("line-color"), "Barwa konturu zależy od przygaszenia")
            assertEquals("""["case",$plan,0.0,$state,0.7,1.0]""", outline.paint("line-opacity"), "Krycie konturu")
        }
    }

    /** Wiersz: V2, „Mapa nad małą kartą”: sąsiednie budynki zachowują podpisy symboli, więc da się je wybrać. */
    @Test
    fun keepsNeighbourLabels() {
        val filter = style(building = "A-1").layer("podpisy").getValue("filter")
        val shown =
            data.labels.filter { passes(filter = filter, properties = JsonObject(mapOf(LABEL to JsonPrimitive(it)))) }
        assertEquals(listOf("A-1", "A-2"), shown)
    }

    /** Wiersz: V2, „Mapa nad małą kartą”: znaki wejść ma tylko zaznaczony budynek, także wejście wspólne. */
    @Test
    fun marksSelectedOnly() {
        val style = style(building = "A-1")
        val filter = style.layer(ENTRANCES_LAYER).getValue("filter")
        assertEquals("""["case",["any",["in","A-1",["get","symbols"]]],true,false]""", filter.toString())
        val symbols = style.entrances().associate { it.text("id") to it.getValue("symbols").toString() }
        val expected = mapOf("w1" to """["A-1"]""", "w2" to """["A-2"]""", "w3" to """["A-1","A-2"]""")
        assertEquals(expected, symbols)
    }

    /**
     * Wiersz: V1, bez zaznaczonego budynku, także po zamknięciu karty, żaden budynek nie jest przygaszony
     * i wszystkie wejścia mają znak.
     */
    @Test
    fun marksAllWithoutSelection() {
        assertEquals(listOf(false, false), selectionLook(data, data.selection()).dimmed)
        assertEquals("""["!",false]""", style().layer(ENTRANCES_LAYER).getValue("filter").toString())
    }

    /** Wiersz: V1, bez zaznaczonego budynku znaki wejść od powiększenia 17, a zaznaczony budynek ma je zawsze. */
    @Test
    fun showsMarksFromZoom17() {
        assertEquals("17.0", style().layer(ENTRANCES_LAYER).getValue("minzoom").toString())
        assertEquals("0.0", style(building = "A-1").layer(ENTRANCES_LAYER).getValue("minzoom").toString())
    }

    /** Wiersz: V1, zaznaczone wejście: pozostałe wejścia i budynki zostają jak bez zaznaczenia. */
    @Test
    fun keepsAllMarksWhenChosen() {
        val pin = SelectedEntrance(id = "w1", location = at, label = "Wejście dostosowane", buildingSymbol = "A-1")
        val style = style(building = "A-1", entrance = pin)
        assertEquals("""["!",false]""", style.layer(ENTRANCES_LAYER).getValue("filter").toString())
        assertEquals(listOf(false, false), selectionLook(data, data.selection("A-1", pin)).dimmed)
    }

    /**
     * Zaznaczenie pokazane w gotowym stylu daje ten sam styl co styl zbudowany z zaznaczeniem, więc zmiana
     * budynku, wejścia, bariery albo piętra planu nie wymaga nowego stylu, a mapa wygląda tak samo. Dane planu są
     * już w gotowym stylu z innym piętrem. Wymagania: US1.1, US1.5, US3.3, US16.1
     */
    @Test
    fun selectsOnReadyStyle() {
        val chosen = SelectedEntrance(id = "w1", location = at, label = "Główne", buildingSymbol = "A-1")
        val selections =
            listOf(
                data.selection(),
                data.selection(building = "A-1"),
                data.selection(building = "A-2", entrance = chosen),
                data.selection().copy(barrier = "b1"),
                data.selection().copy(plan = plan()),
                data.selection(building = "A-1").copy(plan = plan()),
            )
        selections.forEach { selection ->
            val shown = MapSelection(bounds = selection.bounds, plan = selection.plan?.copy(floor = "P9"))
            val ready = JsonStyle(campusMapStyle(data, shown, colors))
            val look = selectionLook(data, selection)
            ready.showSelection(look)
            assertEquals(Json.parseToJsonElement(campusMapStyle(data, selection, colors)), ready.json, "$selection")
            assertEquals(look.dimmed, data.outlines.indices.map { ready.dimmed[it] }, "$selection")
            assertEquals(look.underPlan, data.outlines.indices.map { ready.underPlan[it] }, "$selection")
        }
    }

    /** Zaznaczenie wysyła tylko zmienione stany konturów względem tego samego stylu. */
    @Test
    fun sendsOnlyChangedContourStates() {
        val target = RecordingStyleTarget()
        val sent = SelectionStyleState()
        target.showSelection(selectionLook(data, data.selection()), sent = sent)
        assertEquals(4, target.states.size, "Pierwszy styl dostaje oba stany obu konturów")
        target.states.clear()
        target.showSelection(selectionLook(data, data.selection(building = "A-1")), sent = sent)
        val changed = listOf(Triple(1, DIMMED_STATE, true))
        assertEquals(changed, target.states, "Drugie zaznaczenie wysyła tylko zmieniony stan")
    }

    @Test
    fun updatesPlanOnFloorChange() {
        val target = RecordingStyleTarget()
        val sent = SelectionStyleState()
        val campus = data.selection()
        val selected = data.selection(building = "A-1")
        val floor = selected.copy(plan = plan())
        target.showSelection(selectionLook(data, campus), sent = sent)
        target.filteredLayers.clear()
        target.sources.clear()

        target.showSelection(selectionLook(data, selected), sent = sent)

        assertTrue(SELECTED_LAYER in target.filteredLayers)
        assertFalse(PLAN_ROOMS_LAYER in target.filteredLayers)
        assertFalse(ROOM_STEPS_SOURCE in target.sources)

        target.showSelection(selectionLook(data, floor), sent = sent)
        assertEquals(1, target.filteredLayers.count { it == PLAN_ROOMS_LAYER })

        target.showSelection(selectionLook(data, selected), sent = sent)
        assertEquals(2, target.filteredLayers.count { it == PLAN_ROOMS_LAYER })
    }

    /** Zmiana piętra aktualizuje tylko warstwy planu i filtr barier, bez stanów konturów, wejścia i układu. */
    @Test
    fun skipsUnchangedOnFloorChange() {
        val target = RecordingStyleTarget()
        val sent = SelectionStyleState()
        val chosen = SelectedEntrance(id = "w1", location = at, label = "Główne", buildingSymbol = "A-1")
        val floor0 = data.selection(building = "A-1", entrance = chosen).copy(plan = plan(floor = "P0"))
        val floor1 = data.selection(building = "A-1", entrance = chosen).copy(plan = plan(floor = "P1"))
        target.showSelection(selectionLook(data, floor0), sent = sent)
        target.states.clear()
        target.sources.clear()
        target.filteredLayers.clear()
        target.layoutLayers.clear()
        target.minZoomLayers.clear()

        target.showSelection(selectionLook(data, floor1), sent = sent)

        assertEquals(
            emptyList<Triple<Int, String, Boolean>>(),
            target.states,
            "Zmiana piętra nie wysyła ponownie stanów konturów",
        )
        assertFalse(CHOSEN_SOURCE in target.sources, "Zmiana piętra nie wysyła ponownie danych wyjścia")
        assertFalse(SELECTED_LAYER in target.filteredLayers, "Zmiana piętra nie ustawia filtra wybranego budynku")
        assertFalse(ENTRANCES_LAYER in target.filteredLayers, "Zmiana piętra nie ustawia filtra wejść")
        assertEquals(emptyList<String>(), target.layoutLayers, "Zmiana piętra nie zmienia układu wejścia ani barier")
        assertEquals(emptyList<String>(), target.minZoomLayers, "Zmiana piętra nie zmienia powiększenia wejść")
        assertTrue(BARRIERS_LAYER in target.filteredLayers, "Zmiana piętra aktualizuje filtr barier")
        assertTrue(SELECTED_PLAN_LAYER in target.filteredLayers, "Zmiana piętra aktualizuje filtr wybranego planu")
        assertTrue(PLAN_ROOMS_LAYER in target.filteredLayers, "Zmiana piętra aktualizuje warstwy planu")
    }

    /** Kolejne przejścia między budynkiem, piętrami i wejściem dają ten sam styl co styl zbudowany od nowa. */
    @Test
    fun matchesStyleAcrossTransitions() {
        val chosen = SelectedEntrance(id = "w1", location = at, label = "Główne", buildingSymbol = "A-1")
        val start = data.selection()
        val ready = JsonStyle(campusMapStyle(data, start, colors))
        val sent = SelectionStyleState()
        ready.showSelection(selectionLook(data, start), sent = sent)
        var shownFloors = start.plan?.rooms.orEmpty()
        val buildingRooms = mapOf("P0" to floorRooms(), "P1" to floorRooms())
        val onP0 = data.selection(building = "A-1").copy(plan = plan(floor = "P0", rooms = buildingRooms))
        val onP1 = data.selection(building = "A-1").copy(plan = plan(floor = "P1", rooms = buildingRooms))
        val entranceP1 =
            data.selection(building = "A-1", entrance = chosen).copy(plan = plan(floor = "P1", rooms = buildingRooms))
        val entranceP0 =
            data.selection(building = "A-1", entrance = chosen).copy(plan = plan(floor = "P0", rooms = buildingRooms))
        val steps = listOf(data.selection(building = "A-1"), onP0, onP1, entranceP1, entranceP0, data.selection())
        steps.forEach { selection ->
            val floors = selection.plan?.rooms.orEmpty()
            if (floors != shownFloors) {
                ready.data(source = PLAN_SOURCE, geoJson = geoJsonText(PLAN_SOURCE) { planFeatures(floors) })
                shownFloors = floors
            }
            val look = selectionLook(data, selection)
            ready.showSelection(look, sent = sent)
            assertEquals(Json.parseToJsonElement(campusMapStyle(data, selection, colors)), ready.json, "$selection")
            assertEquals(look.dimmed, data.outlines.indices.map { ready.dimmed[it] }, "Przygaszenie dla $selection")
            assertEquals(look.underPlan, data.outlines.indices.map { ready.underPlan[it] }, "Plan dla $selection")
        }
    }

    /** Po wczytaniu nowego stylu wszystkie stany konturów wysyłane są od nowa. */
    @Test
    fun sendsAllStatesOnNewStyle() {
        val look = selectionLook(data, data.selection(building = "A-1"))
        val sent = SelectionStyleState()
        RecordingStyleTarget().showSelection(look, sent = sent)
        val fresh = RecordingStyleTarget()
        fresh.showSelection(look, sent = SelectionStyleState())
        val all =
            listOf(
                Triple(0, DIMMED_STATE, false),
                Triple(1, DIMMED_STATE, true),
                Triple(0, UNDER_PLAN_STATE, false),
                Triple(1, UNDER_PLAN_STATE, false),
            )
        assertEquals(all, fresh.states, "Nowy styl dostaje wszystkie stany konturów")
    }

    /**
     * Podkład terenu pokazany w gotowym stylu daje ten sam styl co styl zbudowany z nim, więc zmiana terenu
     * nie wczytuje stylu od nowa, a mapa wygląda tak samo. Wymagania: US1.7, NFR-39
     */
    @Test
    fun showsAreaOnReadyStyle() {
        val main = CampusBounds(west = 0.0, south = 0.0, east = 1.0, north = 1.0)
        val other = CampusBounds(west = 2.0, south = 0.0, east = 3.0, north = 1.0)
        val areas =
            listOf(
                MapSelection() to null,
                MapSelection(bounds = main) to Basemap(),
                MapSelection(bounds = other, boundary = building("A-1", name = "").outline) to
                    Basemap(minZoom = 12.0),
            )
        val ready = JsonStyle(styleOf(area = MapSelection(bounds = main), basemap = Basemap()))
        areas.forEach { (area, basemap) ->
            ready.showBasemap(basemap = basemap)
            assertEquals(Json.parseToJsonElement(styleOf(area = area, basemap = basemap)), ready.json, "$area")
        }
    }

    private fun styleOf(area: MapSelection, basemap: Basemap?): String =
        campusMapStyle(data = data, selection = area, colors = colors, basemap = basemap)

    private fun style(building: String? = null, entrance: SelectedEntrance? = null): JsonObject =
        Json.parseToJsonElement(campusMapStyle(data, data.selection(building, entrance), colors)).jsonObject

    private fun JsonObject.layer(id: String): JsonObject =
        getValue("layers").jsonArray.map { it.jsonObject }.single { it.text("id") == id }

    private fun JsonObject.paint(key: String): String = getValue("paint").jsonObject.getValue(key).toString()

    private fun JsonObject.entrances(): List<JsonObject> {
        val sources = getValue("sources").jsonObject
        val data = sources.getValue(ENTRANCES_LAYER).jsonObject.getValue("data")
        val features = data.jsonObject.getValue("features").jsonArray
        return features.map { it.jsonObject.getValue("properties").jsonObject }
    }

    private fun floorRooms(): RoomList =
        RoomList(source = "", floorOutline = building("A-1", name = "").outline, rooms = emptyList())

    private fun plan(
        floor: String = "P0",
        rooms: Map<String, RoomList> = mapOf(floor to floorRooms()),
    ): ShownPlan = ShownPlan(building = "A-1", floors = emptyList(), floor = floor, rooms = rooms)

    private fun building(symbol: String, name: String): Building {
        val shift = symbol.last().digitToInt().toDouble()
        val corner = GeoPoint(longitude = shift, latitude = 0.0)
        val ring = listOf(corner, corner.copy(longitude = shift + 0.5), corner.copy(latitude = 0.5), corner)
        return Building(symbol = symbol, name = name, outline = GeoPolygon(listOf(ring)))
    }

    private fun entrance(id: String, symbol: String) =
        Entrance(
            id = id,
            buildingSymbol = symbol,
            name = null,
            isMain = false,
            type = "yes",
            location = at,
            marking = EntranceMarking.NO_DATA,
        )
}

/** Styl jako JSON, w którym [MapStyleTarget] zmienia pola tak jak widok mapy w stylu MapLibre. */
private class JsonStyle(style: String) : MapStyleTarget {
    var json: JsonObject = Json.parseToJsonElement(style).jsonObject
    val dimmed = mutableMapOf<Int, Boolean>()
    val underPlan = mutableMapOf<Int, Boolean>()

    override fun filter(layer: String, filter: JsonElement) = edit(layer) { it + ("filter" to filter) }

    override fun paint(layer: String, property: String, value: JsonElement) =
        edit(layer) { found ->
            val paint = found.getValue("paint").jsonObject + (property to value)
            found + ("paint" to JsonObject(paint))
        }

    override fun layout(layer: String, property: String, value: JsonElement) =
        edit(layer) { found ->
            val layout = found.getValue("layout").jsonObject + (property to value)
            found + ("layout" to JsonObject(layout))
        }

    override fun state(source: String, feature: Int, key: String, value: Boolean) {
        if (source == BUILDINGS_SOURCE && key == DIMMED_STATE) dimmed[feature] = value
        if (source == BUILDINGS_SOURCE && key == UNDER_PLAN_STATE) underPlan[feature] = value
    }

    override fun minZoom(layer: String, zoom: Double) = edit(layer) { it + ("minzoom" to JsonPrimitive(zoom)) }

    override fun fade(layer: String, opacity: Float, millis: Long) = Unit

    override fun data(source: String, geoJson: String) {
        val sources = json.getValue("sources").jsonObject
        val changed = sources.getValue(source).jsonObject + ("data" to Json.parseToJsonElement(geoJson))
        json = JsonObject(json + ("sources" to JsonObject(sources + (source to JsonObject(changed)))))
    }

    override fun image(name: String, image: Bitmap) = Unit

    private fun edit(layer: String, change: (JsonObject) -> Map<String, JsonElement>) {
        val layers =
            json.getValue("layers").jsonArray.map { element ->
                val found = element.jsonObject
                if (found.getValue("id").jsonPrimitive.content == layer) JsonObject(change(found)) else found
            }
        json = JsonObject(json + ("layers" to JsonArray(layers)))
    }
}
