/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Plan piętra w stylu mapy V1: obiekty pięter, kolory grup funkcji z tokenów i filtr piętra. Wymagania: US16.1 */
class MapStylePlanTest {
    @Test
    fun marksFeaturesWithFloor() {
        val features = planFeatures(mapOf("P0" to plan(RoomCategory.ELEVATOR, RoomCategory.CORRIDOR), "P1" to EMPTY))
        val parts = features.jsonObject.items("features").map { it.jsonObject.getValue("properties") }

        val expected =
            listOf(
                """{"floor":"P0","kind":"floor"}""",
                """{"floor":"P0","kind":"outline"}""",
                """{"floor":"P0","kind":"room","category":"ELEVATOR","room_id":"0"}""",
                """{"floor":"P0","kind":"room","category":"CORRIDOR","room_id":"1"}""",
                """{"floor":"P0","kind":"sign","image":"znak planu: ELEVATOR","room_id":"0"}""",
            )
        assertEquals(expected, parts.map(JsonElement::toString), "Obiekty planu nie mają piętra i rodzaju")
    }

    @Test
    fun numbersOnlyLabelledRooms() {
        val rooms = plan(RoomCategory.CLASSROOM, RoomCategory.CLASSROOM, RoomCategory.CORRIDOR).rooms
        val labelled = rooms.mapIndexed { index, room -> room.copy(number = "10$index", isLabelled = index != 1) }
        val features = planFeatures(mapOf("P0" to plan().copy(rooms = labelled)))
        val parts = features.jsonObject.items("features").map { it.jsonObject }
        val numbers = parts.filter { it.part("properties").text("kind") == "number" }

        val images = numbers.map { it.part("properties").text("image") }
        assertEquals(listOf("sala: 100", "sala: 102"), images, "Numer dostała sala bez podpisu albo bez numeru")
        assertEquals("Point", numbers.first().part("geometry").text("type"), "Numer sali nie stoi w punkcie podpisu")
        val layer = layers().getValue(PLAN_NUMBERS_LAYER)
        assertEquals(19.0, layer.getValue("minzoom").jsonPrimitive.double, "Numery sal widać przed powiększeniem 19")
        assertEquals(planFilter(floor = null, kind = "number"), layer.getValue("filter"), "Numery widać bez piętra")
    }

    @Test
    fun signsLiftToiletAndStairs() {
        val categories = RoomCategory.entries.toTypedArray()
        val features = planFeatures(mapOf("P0" to plan(*categories))).jsonObject.items("features")
        val signs = features.map { it.jsonObject.part("properties") }.filter { it.text("kind") == "sign" }

        val expected =
            listOf(RoomCategory.STAIRCASE, RoomCategory.ELEVATOR, RoomCategory.ACCESSIBLE_TOILET).map(::planSignImage)
        assertEquals(expected, signs.map { it.text("image") }, "Znak ma pomieszczenie bez znaku albo go brakuje")
        val layer = layers().getValue(PLAN_SIGNS_LAYER)
        assertEquals(planFilter(floor = null, kind = "sign"), layer.getValue("filter"), "Znaki planu widać bez piętra")
    }

    /** Znak planu rośnie z powiększeniem: 20 dp przy 17, 24 dp przy 18, 28 dp od 19, liniowo między progami. */
    @Test
    fun growsSignsWithZoom() {
        val layout = layers().getValue(PLAN_SIGNS_LAYER).part("layout")
        val size = """["interpolate",["linear"],["zoom"],17.0,${20.0 / 28},18.0,${24.0 / 28},19.0,1.0]"""
        assertEquals(size, layout.getValue("icon-size").toString(), "Rozmiar znaku planu nie zależy od powiększenia")
        assertEquals(28.0, PLAN_SIGN_DP, "Obraz znaku planu nie ma największego rozmiaru")
    }

    /** Winda i toaleta dostosowana mają pierwszeństwo przed schodami: niższy klucz kolejności. */
    @Test
    fun putsLiftAndToiletAboveStairs() {
        val layout = layers().getValue(PLAN_SIGNS_LAYER).part("layout")
        val stairs = planSignImage(RoomCategory.STAIRCASE)
        val order = """["case",["==",["get","image"],"$stairs"],1,0]"""
        assertEquals(order, layout.getValue("symbol-sort-key").toString(), "Schody nie ustępują windzie i toalecie")
    }

    @Test
    fun colorsRoomsByCategory() {
        val layers = layers()
        val fill = layers.paint(PLAN_ROOMS_LAYER).items("fill-color")
        val colors = RoomCategory.entries.associateWith { colorOf(fill, it) }

        val expected =
            mapOf(
                RoomCategory.CLASSROOM to "#D2EAF3",
                RoomCategory.LECTURE_HALL to "#D2EAF3",
                RoomCategory.CORRIDOR to "#FFFFFF",
                RoomCategory.STAIRCASE to "#E1E6E8",
                RoomCategory.ELEVATOR to "#A7C0C9",
                RoomCategory.ACCESSIBLE_TOILET to "#F2F5F6",
                RoomCategory.TOILET to "#F2F5F6",
                RoomCategory.OFFICE to "#E1E6E8",
                RoomCategory.OTHER to "#E1E6E8",
            )
        assertEquals(expected, colors, "Kolor grupy funkcji nie pochodzi z tokenów")
        val outline = layers.paint(PLAN_OUTLINE_LAYER).text("line-color")
        assertEquals("#004E5E", outline, "Ściana piętra nie ma barwy konturu budynku z planem")
    }

    /** Ściana piętra to jedna linia 2,4 dp. Wymagania: US16.1, NFR-21 */
    @Test
    fun drawsOneFloorWall() {
        val paint = layers().paint(PLAN_OUTLINE_LAYER)
        val width = paint.getValue("line-width").jsonPrimitive
        assertEquals(2.4, width.double, "Ściana piętra nie ma 2,4 dp")
    }

    @Test
    fun drawsHolesLikeRoomWalls() {
        val hole = RING.map { it.copy(latitude = it.latitude / 4 + 0.1, longitude = it.longitude / 4 + 0.1) }
        val area = GeoMultiPolygon(listOf(GeoPolygon(listOf(RING, hole))))
        val features = planFeatures(mapOf("P0" to plan().copy(floorOutline = area))).jsonObject.items("features")
        val shapes =
            features.map { it.jsonObject }.associate { feature ->
                feature.part("properties").text("kind") to feature.part("geometry")
            }
        val ground = shapes.getValue("floor").items("coordinates")
        val outline = shapes.getValue("outline")
        val outerStart = outline.items("coordinates").first().jsonArray
        val holeGeometry = shapes.getValue("hole")
        val holeStart = holeGeometry.items("coordinates").first().jsonArray

        assertEquals(2, ground.single().jsonArray.size, "Tło zachowuje otwór")
        assertEquals("LineString", outline.text("type"), "Obrys to tylko zewnętrzny pierścień")
        assertEquals(0.0, outerStart.first().jsonPrimitive.double, "Początek pierścienia zewnętrznego")
        assertEquals(0.1, holeStart.first().jsonPrimitive.double, "Początek pierścienia otworu")
        val layers = layers()
        val holeLayer = layers.getValue(PLAN_HOLES_LAYER)
        assertEquals(layers.paint(PLAN_WALLS_LAYER), holeLayer.part("paint"), "Ściana otworu ma styl pomieszczenia")
        assertEquals(planFilter(floor = null, kind = "hole"), holeLayer.getValue("filter"), "Otwory ukryte bez piętra")
    }

    /** Ściany pomieszczeń mają 0,75 dp przy powiększeniu 17 i rosną liniowo do 1,5 dp przy 20. Wymagania: US16.1 */
    @Test
    fun growsRoomWallsWithZoom() {
        val width = layers().paint(PLAN_WALLS_LAYER).getValue("line-width").toString()
        val expected = """["interpolate",["linear"],["zoom"],17.0,0.75,20.0,1.5]"""
        assertEquals(expected, width, "Grubość ścian pomieszczeń nie zależy od powiększenia")
    }

    /** Pod pomieszczeniami leży ściana piętra w barwie korytarza, więc szczeliny nie pokazują podkładu. */
    @Test
    fun fillsFloorUnderRooms() {
        val layers = layers()
        val floor = layers.getValue(PLAN_FLOOR_LAYER)
        assertEquals("#FFFFFF", layers.paint(PLAN_FLOOR_LAYER).text("fill-color"), "Tło piętra nie ma barwy korytarza")
        assertEquals(planFilter(floor = null, kind = "floor"), floor.getValue("filter"), "Tło piętra bez piętra")
        val order = planLayers(TOKENS).map { it.text("id") }
        assertEquals(0, order.indexOf(PLAN_FLOOR_LAYER), "Tło piętra nie leży pod pomieszczeniami")
    }

    @Test
    fun hidesPlanUntilFloorChosen() {
        val hidden = planFilter(floor = null, kind = "room")
        val layers = layers()

        val filters = listOf(PLAN_ROOMS_LAYER, PLAN_WALLS_LAYER).map { layers.getValue(it).getValue("filter") }
        assertEquals(listOf(hidden, hidden), filters, "Plan widać bez wybranego piętra")
    }

    @Test
    fun showsChosenFloorOfPlan() {
        val rooms = mapOf("P1" to plan(RoomCategory.OTHER))
        val plan = ShownPlan(building = "A", floors = emptyList(), floor = "P1", rooms = rooms)
        val style = style(plan)
        val layers = style.items("layers").associate { it.jsonObject.text("id") to it.jsonObject }

        val shown = listOf(PLAN_ROOMS_LAYER, PLAN_OUTLINE_LAYER, PLAN_FLOOR_LAYER)
        val filters = shown.map { layers.getValue(it).getValue("filter") }
        val sources = style.getValue("sources").jsonObject
        val source = sources.getValue(PLAN_SOURCE).jsonObject.getValue("data")
        val outline = planFilter(floor = "P1", kind = "outline")
        assertEquals(
            listOf(planFilter(floor = "P1", kind = "room"), outline, planFilter(floor = "P1", kind = "floor"), 3),
            filters + source.jsonObject.items("features").size,
            "Plan nie pokazuje wybranego piętra z jego obiektami",
        )
    }

    /**
     * Wiersz: wyróżniona sala ma nad ścianami wypełnienie `p_wybrana` i kontur `p_wybrana_kontur` grubszy od ściany
     * piętra, więc widać ją nie tylko po kolorze.
     * Scenariusz (częściowo): szukanie-sali.feature:
     *   Wyszukanie sali po budynku i numerze w różnym zapisie
     */
    @Test
    fun outlinesChosenRoom() {
        val layers = planLayers(TOKENS, floor = "P1", room = "7")
        val ids = layers.map { it.text("id") }
        val byId = layers.associateBy { it.text("id") }
        val outline = byId.paint(PLAN_CHOSEN_OUTLINE_LAYER)
        assertEquals(
            listOf(ids.indexOf(PLAN_HOLES_LAYER) + 1, "#8FD3EA", "#001F27", true),
            listOf(
                ids.indexOf(PLAN_CHOSEN_LAYER),
                byId.paint(PLAN_CHOSEN_LAYER).text("fill-color"),
                outline.text("line-color"),
                outline.getValue("line-width").jsonPrimitive.double > 2.4,
            ),
            "Wyróżnienie sali nie leży nad ścianami albo nie ma barw i grubego konturu",
        )
    }

    /** Styl mapy wyróżnia salę z planu, a plan bez sali nie wyróżnia żadnej. Wymagania: US18.1 */
    @Test
    fun showsChosenRoomOfPlan() {
        val rooms = mapOf("P1" to plan(RoomCategory.CLASSROOM))
        val plan = ShownPlan(building = "A", floors = emptyList(), floor = "P1", rooms = rooms, room = "0")
        val filters =
            listOf(plan, plan.copy(room = null)).map { shown ->
                val layers = style(shown).items("layers").associate { it.jsonObject.text("id") to it.jsonObject }
                layers.getValue(PLAN_CHOSEN_LAYER).getValue("filter")
            }
        assertEquals(
            listOf(chosenRoomFilter(floor = "P1", room = "0"), chosenRoomFilter(floor = "P1", room = null)),
            filters,
            "Styl nie wyróżnia sali planu albo wyróżnia ją bez sali w planie",
        )
    }

    /** Filtr wyróżnienia bierze identyfikator sali jako literał, a bez sali nie przepuszcza niczego. */
    @Test
    fun filtersChosenRoomById() {
        val chosen = chosenRoomFilter(floor = "P1", room = """["get","x"]""").jsonArray
        val none = chosenRoomFilter(floor = "P1", room = null).jsonArray
        assertEquals(
            listOf("""["==",["get","room_id"],["literal","[\"get\",\"x\"]"]]""", """["==",["get","room_id"],false]"""),
            listOf(chosen.last().toString(), none.last().toString()),
            "Identyfikator sali nie trafił do filtra jako literał albo filtr bez sali coś przepuszcza",
        )
    }

    private fun layers(): Map<String, JsonObject> =
        style(plan = null).items("layers").associate { it.jsonObject.text("id") to it.jsonObject }

    private fun style(plan: ShownPlan?): JsonObject {
        val colors = styleColors().copy(plan = TOKENS)
        val data = campusMapData(styleCatalog())
        return Json.parseToJsonElement(campusMapStyle(data, data.selection().copy(plan = plan), colors)).jsonObject
    }

    private fun colorOf(match: List<JsonElement>, category: RoomCategory): String {
        val pairs = match.drop(2).dropLast(1).chunked(2)
        val hit = pairs.firstOrNull { (names, _) -> names.jsonArray.any { it.jsonPrimitive.content == category.name } }
        return (hit?.get(1) ?: match.last()).jsonPrimitive.content
    }

    private fun plan(vararg categories: RoomCategory): RoomList =
        RoomList(
            source = "Politechnika Wrocławska",
            floorOutline = SQUARE,
            rooms =
                categories.mapIndexed { index, category ->
                    Room(
                        id = "$index",
                        number = null,
                        function = category.name,
                        category = category,
                        geometry = SQUARE,
                        labelPoint = STYLE_ORIGIN,
                        isLabelled = false,
                    )
                },
        )

    private fun JsonObject.part(key: String): JsonObject = getValue(key).jsonObject

    private fun JsonObject.items(key: String): List<JsonElement> = getValue(key).jsonArray

    private fun Map<String, JsonObject>.paint(layer: String): JsonObject = getValue(layer).getValue("paint").jsonObject

    private companion object {
        val RING =
            listOf(STYLE_ORIGIN, STYLE_ORIGIN.copy(longitude = 1.0), STYLE_ORIGIN.copy(latitude = 1.0), STYLE_ORIGIN)
        val SQUARE = GeoMultiPolygon(listOf(GeoPolygon(listOf(RING))))
        val EMPTY = RoomList(source = "PWr", floorOutline = GeoMultiPolygon(emptyList()), rooms = emptyList())
        val TOKENS =
            PlanColors(
                classroom = "#D2EAF3",
                corridor = "#FFFFFF",
                other = "#E1E6E8",
                elevator = "#A7C0C9",
                toilet = "#F2F5F6",
                wall = "#6A7579",
                floorWall = "#004E5E",
                chosen = "#8FD3EA",
                chosenOutline = "#001F27",
            )
    }
}
