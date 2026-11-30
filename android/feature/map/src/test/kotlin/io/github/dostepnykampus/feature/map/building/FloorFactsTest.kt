/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import io.github.dostepnykampus.core.data.room.RoomSummary
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.R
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
     * Znaki piętra idą w kolejności rodzajów znaków planu: windy, toalety dostosowane, schody. Kilka znaków jednego
     * rodzaju ma numery, a winda etykiety swoich pięter od najniższego.
     *
     * Wymagania: US16.1, US16.3
     */
    @Test
    fun listsPlanSignsInKindOrder() {
        val stairs = listOf(sign("s1", RoomCategory.STAIRCASE), sign("s2", RoomCategory.STAIRCASE))
        val lift = sign("w1", RoomCategory.ELEVATOR).copy(liftFloors = listOf("P1", "P-1", "P0", "P9"))
        val rooms = plan(stairs[0], sign("wc", RoomCategory.ACCESSIBLE_TOILET), CORRIDOR, stairs[1], lift)
        assertEquals(
            listOf(
                floorSign(room = "w1", title = R.string.karta_winda, liftFloors = listOf("Piwnica", "Parter", FIRST)),
                floorSign(room = "wc", title = R.string.karta_toaleta),
                floorSign(room = "s1", title = R.string.mapa_plan_schody, number = 1),
                floorSign(room = "s2", title = R.string.mapa_plan_schody, number = 2),
            ),
            floorFacts(FLOORS, mapOf("P0" to rooms)).floors.single { it.floor.id == "P0" }.signs,
            "Znaki piętra nie idą w kolejności rodzajów, bez numerów albo bez pięter windy",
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

    @Test
    fun matchesFactsFromSummaries() {
        val rooms =
            mapOf(
                "P-1" to plan(TOILET, room("Sala")),
                "P0" to plan(LIFT, room("Portiernia"), room("Sala"), room("Sala"), CORRIDOR),
                "P1" to plan(TOILET, TOILET),
            )
        val summaries =
            rooms.mapValues { (_, list) ->
                list.rooms.map {
                    RoomSummary(id = it.id, number = it.number, function = it.function, category = it.category)
                }
            }
        assertEquals(
            floorFacts(FLOORS, rooms),
            floorFactsOf(FLOORS, summaries),
            "Fakty z podsumowań różnią się od faktów z pełnych pomieszczeń",
        )
    }

    private fun one(name: String) = Counted(name = name, count = 1)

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

        fun floorSign(room: String, title: Int, number: Int? = null, liftFloors: List<String> = emptyList()) =
            FloorSign(room = room, title = title, number = number, liftFloors = liftFloors)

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
