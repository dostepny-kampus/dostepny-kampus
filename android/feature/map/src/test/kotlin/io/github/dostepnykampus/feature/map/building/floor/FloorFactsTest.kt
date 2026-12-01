/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import io.github.dostepnykampus.core.data.room.RoomSummary
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.campus.PLAN_SIGN_TITLES
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Fakty o piętrach karty budynku z planów PWr: winda, toaleta dostosowana i opisy pięter.
 *
 * Wymagania: US16.3, US2.3
 */
class FloorFactsTest {
    @Test
    fun findsElevatorOnEveryFloor() {
        val facts = floorFacts(FLOORS, mapOf("P1" to plan(LIFT), "P0" to plan(LIFT), "P-1" to plan(LIFT)))
        assertEquals(
            FloorPresence(floors = listOf(one("Piwnica"), one("Parter"), one("1 piętro")), missing = emptyList()),
            facts.elevator,
            "Winda na każdym piętrze nie dała wszystkich pięter od najniższego bez braków",
        )
    }

    @Test
    fun countsToiletsOnSomeFloors() {
        val facts = floorFacts(FLOORS, mapOf("P-1" to plan(TOILET), "P1" to plan(TOILET, TOILET)))
        assertEquals(
            FloorPresence(floors = listOf(one("Piwnica"), Counted("1 piętro", 2)), missing = listOf("Parter")),
            facts.toilet,
            "Toaleta dostosowana na części pięter nie dała liczby i pięter bez niej",
        )
    }

    @Test
    fun dropsElevatorMissingFromPlans() {
        val facts = floorFacts(FLOORS, mapOf("P0" to plan(TOILET)))
        assertEquals(null, facts.elevator, "Budynek bez windy w planach dostał wiersz windy")
    }

    @Test
    fun describesByCommonFunction() {
        val facts = floorFacts(FLOORS, mapOf("P0" to plan(room("Portiernia"), room("Sala"), room("Sala"), CORRIDOR)))
        assertEquals(
            listOf(Counted("Sala", 2), one("Portiernia")),
            facts.floors.single { it.floor.id == "P0" }.functions,
            "Opis piętra nie zaczyna od najczęstszej funkcji albo zawiera korytarz",
        )
    }

    @Test
    fun skipsFloorWithoutFunctions() {
        val facts = floorFacts(FLOORS, mapOf("P1" to plan(LIFT, TOILET)))
        assertEquals(
            listOf(emptyList<Counted>(), emptyList(), emptyList()),
            facts.floors.map { it.functions },
            "Piętro z samą windą i toaletą albo bez planu dostało opis",
        )
    }

    /**
     * Znaki piętra idą w kolejności rodzajów znaków planu: windy, toalety dostosowane, schody; winda ma swoje piętra
     * od najniższego, które jadą po kolei.
     *
     * Wymagania: US16.1, US16.3
     */
    @Test
    fun listsPlanSignsInKindOrder() {
        val stairs = listOf(sign("s1", RoomCategory.STAIRCASE), sign("s2", RoomCategory.STAIRCASE))
        val lift = sign("w1", RoomCategory.ELEVATOR).copy(liftFloors = listOf("P1", "P-1", "P0", "P9"))
        val rooms = plan(stairs[0], sign("wc", RoomCategory.ACCESSIBLE_TOILET), CORRIDOR, stairs[1], lift)
        val signs = signsOn("P0", rooms)
        assertEquals(
            listOf("w1", "wc", "s1", "s2") to LiftStops(listOf("Piwnica", "Parter", FIRST), isEveryFloor = true),
            signs.map { it.room } to signs.first().lift,
            "Znaki piętra nie idą w kolejności rodzajów albo winda nie ma swoich pięter po kolei",
        )
    }

    /** Winda, która omija piętro pośrodku, nie jedzie po kolei. Wymagania: US16.1 */
    @Test
    fun marksLiftSkippingFloor() {
        val lift = sign("w1", RoomCategory.ELEVATOR).copy(liftFloors = listOf("P-1", "P1"))
        assertEquals(
            LiftStops(listOf("Piwnica", FIRST), isEveryFloor = false),
            signsOn("P0", plan(lift)).single().lift,
            "Winda omijająca parter dostała zakres pięter",
        )
    }

    /** Punktem znaku jest najbliższa sala z numerem, a nie sala bez numeru ani inny znak. Wymagania: US16.1 */
    @Test
    fun findsNearestNumberedRoom() {
        val rooms =
            plan(
                sign("w1", RoomCategory.ELEVATOR).placedAt(east = 0.0),
                numbered(number = null, east = 0.00001),
                sign("wc", RoomCategory.ACCESSIBLE_TOILET).copy(number = "WC").placedAt(east = -0.00002),
                numbered(number = "105", east = 0.0001),
                numbered(number = "120", east = 0.001),
            )
        assertEquals(
            SignLandmark.NumberedRoom("105"),
            signsOn("P0", rooms).first().landmark,
            "Znak nie dostał najbliższej sali z numerem",
        )
    }

    /** Dwa znaki z tą samą najbliższą salą: dalszy bierze następną najbliższą salę. Wymagania: US16.1 */
    @Test
    fun givesFartherSignNextRoom() {
        val rooms =
            plan(
                sign("s1", RoomCategory.STAIRCASE).placedAt(east = 0.0),
                sign("s2", RoomCategory.STAIRCASE).placedAt(east = 0.0002),
                numbered(number = "105", east = 0.00005),
                numbered(number = "120", east = 0.001),
            )
        assertEquals(
            listOf(SignLandmark.NumberedRoom("105"), SignLandmark.NumberedRoom("120")),
            signsOn("P0", rooms).map { it.landmark },
            "Dalszy znak nie dostał następnej sali",
        )
    }

    /**
     * Piętro bez sali z numerem bierze najbliższe wejście z nazwą na tym piętrze; bez takiego wejścia znak zostaje bez
     * punktu orientacyjnego.
     *
     * Wymagania: US16.1, NFR-19
     */
    @Test
    fun fallsBackToNearestEntrance() {
        val facts = floorFacts(FLOORS, mapOf("P0" to plan(sign("s1", RoomCategory.STAIRCASE)), "P1" to plan(LIFT)))
        val entrances =
            listOf(
                entrance(name = "Wejście Cesarskie", floor = "P0", east = 0.001),
                entrance(name = "Wejście od strony północnej", floor = "P0", east = 0.0001),
                entrance(name = "Wejście z piwnicy", floor = "P-1", east = 0.0),
                entrance(name = null, floor = "P0", east = 0.0),
            )
        assertEquals(
            listOf(SignLandmark.NamedEntrance("Wejście od strony północnej"), null),
            facts.withEntrances(entrances).floors.flatMap { described -> described.signs.map { it.landmark } },
            "Znak bez sali nie dostał najbliższego wejścia na swoim piętrze albo znak bez wejścia coś dostał",
        )
    }

    /** Każdy rodzaj znaku planu ma znak piętra, a pomieszczenie innej grupy go nie ma. Wymagania: US16.1 */
    @Test
    fun signsFollowPlanSignKinds() {
        val rooms = RoomCategory.entries.map { sign(id = it.name, category = it) }
        val facts = floorFacts(FLOORS, mapOf("P1" to plan(*rooms.toTypedArray())))
        val signs = facts.floors.single { it.floor.id == "P1" }.signs
        assertEquals(
            PLAN_SIGN_TITLES.map { (category, title) -> category.name to title },
            signs.map { it.room to it.title },
            "Znaki piętra nie pochodzą z rodzajów znaków planu",
        )
    }

    /** Sale piętra idą po liczbie, literze i liczbie po ukośniku, numer bez liczby na końcu. Wymagania: US18.1 */
    @Test
    fun ordersRoomNumbers() {
        val numbers = listOf("38a", "37/10", "Hol", "38", "37/2", "014", "37/1", "38/1", "2")
        val rooms = numbers.mapIndexed { index, number -> numberedRoom(id = "r$index", number = number) }
        val facts = floorFacts(FLOORS, mapOf("P0" to plan(*rooms.toTypedArray())))
        assertEquals(
            listOf("2", "014", "37/1", "37/2", "37/10", "38", "38/1", "38a", "Hol"),
            facts.floors
                .single { it.floor.id == "P0" }
                .rooms
                .map { it.number },
            "Numery sal nie idą w kolejności liczby, litery i liczby po ukośniku",
        )
    }

    /** Ten sam numer kilku pomieszczeń to jedna sala z pierwszym z nich, bez pomieszczeń bez numeru. */
    @Test
    fun keepsOneRoomPerNumber() {
        val rooms =
            plan(
                numberedRoom(id = "a", number = "105"),
                CORRIDOR,
                numberedRoom(id = "b", number = "105"),
                numberedRoom(id = "c", number = " "),
                numberedRoom(id = "d", number = "104"),
            )
        assertEquals(
            listOf(FloorRoom(room = "d", number = "104"), FloorRoom(room = "a", number = "105")),
            floorFacts(FLOORS, mapOf("P1" to rooms)).floors.single { it.floor.id == "P1" }.rooms,
            "Numer kilku pomieszczeń nie jest jedną salą albo lista ma pomieszczenie bez numeru",
        )
    }

    @Test
    fun skipsFloorWithoutNumbers() {
        val facts = floorFacts(FLOORS, mapOf("P0" to plan(LIFT, room("Sala"), CORRIDOR)))
        assertEquals(
            listOf(emptyList<FloorRoom>(), emptyList(), emptyList()),
            facts.floors.map { it.rooms },
            "Piętro bez numerów sal albo bez planu dostało listę sal",
        )
    }

    @Test
    fun matchesFactsFromSummaries() {
        val rooms =
            mapOf(
                "P-1" to plan(TOILET, room("Sala"), numberedRoom(id = "s1", number = "12")),
                "P0" to plan(LIFT, room("Portiernia"), room("Sala"), room("Sala"), CORRIDOR),
                "P1" to plan(TOILET, TOILET),
            )
        val summaries =
            rooms.mapValues { (_, list) ->
                list.rooms.map { room ->
                    RoomSummary(
                        id = room.id,
                        number = room.number,
                        function = room.function,
                        category = room.category,
                        labelPoint = room.labelPoint,
                    )
                }
            }
        assertEquals(
            floorFacts(FLOORS, rooms),
            floorFactsOf(FLOORS, summaries),
            "Fakty z podsumowań różnią się od faktów z pełnych pomieszczeń",
        )
    }

    private fun one(name: String) = Counted(name = name, count = 1)

    private fun signsOn(floor: String, rooms: RoomList): List<FloorSign> =
        floorFacts(FLOORS, mapOf(floor to rooms)).floors.single { it.floor.id == floor }.signs

    private fun Room.placedAt(east: Double): Room =
        copy(labelPoint = GeoPoint(longitude = 17.0 + east, latitude = 51.0))

    private fun numbered(number: String?, east: Double): Room =
        room(function = "Sala ${number ?: east}").copy(number = number).placedAt(east = east)

    private fun entrance(name: String?, floor: String, east: Double): Entrance =
        Entrance(
            id = "e$east",
            buildingSymbol = "C-13",
            name = name,
            isMain = false,
            type = null,
            location = GeoPoint(longitude = 17.0 + east, latitude = 51.0),
            marking = EntranceMarking.ACCESSIBLE,
            floorId = floor,
        )

    private fun plan(vararg rooms: Room) = RoomList(source = SOURCE, floorOutline = NO_OUTLINE, rooms = rooms.toList())

    private companion object {
        const val SOURCE = "Politechnika Wrocławska"
        const val FIRST = "1 piętro"
        val NO_OUTLINE = GeoMultiPolygon(emptyList())
        val FLOORS =
            listOf(
                Floor(id = "P1", label = "1 piętro", order = 1),
                Floor(id = "P-1", label = "Piwnica", order = -1),
                Floor(id = "P0", label = "Parter", order = 0),
            )
        val LIFT = room("Winda", RoomCategory.ELEVATOR)
        val TOILET = room("Toaleta dla niepełnosprawnych", RoomCategory.ACCESSIBLE_TOILET)
        val CORRIDOR = room("Korytarz", RoomCategory.CORRIDOR)

        fun numberedRoom(id: String, number: String) = room("Sala").copy(id = id, number = number)

        fun sign(id: String, category: RoomCategory) = room(function = category.name, category = category).copy(id = id)

        fun room(function: String, category: RoomCategory = RoomCategory.OTHER) =
            Room(
                id = function,
                number = null,
                function = function,
                category = category,
                geometry = NO_OUTLINE,
                labelPoint = GeoPoint(longitude = 17.0, latitude = 51.0),
                isLabelled = false,
            )
    }
}
