/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.database

import androidx.room.Room
import io.github.dostepnykampus.core.database.room.FloorPlanDao
import io.github.dostepnykampus.core.database.room.FloorPlanEntity
import io.github.dostepnykampus.core.database.room.FloorRoomEntity
import io.github.dostepnykampus.core.database.room.FloorRoomFact
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Kopia planów pięter w bazie Room: plan budynku zastępowany w całości. Wymagania: US16.1, NFR-10 */
@RunWith(RobolectricTestRunner::class)
class FloorPlanDaoTest {
    @Test
    fun readsSavedFloorsInOrder() =
        stored { dao ->
            val rooms = listOf(room("2"), room("1"), room(id = "3", floor = "P1"))
            dao.replace("C-13", listOf(plan("P1"), plan("P0")), rooms)
            assertEquals(
                "piętra po kolei i sale piętra P0",
                listOf(listOf(plan("P0"), plan("P1")), listOf(room("1"), room("2"))),
                listOf(dao.floors("C-13"), dao.roomsOf("P0")),
            )
        }

    @Test
    fun replacesWholeBuildingPlan() =
        stored { dao ->
            dao.replace("A-1", listOf(plan(floor = "P1", building = "A-1")), emptyList())
            dao.replace("C-13", listOf(plan("P0"), plan("P1")), listOf(room("1"), room(id = "3", floor = "P1")))
            dao.replace("C-13", listOf(plan("P0")), listOf(room("4")))

            assertEquals(
                "plan budynku zastąpiony w całości, inny budynek bez zmian",
                listOf(null, emptyList<FloorRoomEntity>(), listOf(room("4")), plan(floor = "P1", building = "A-1")),
                listOf(dao.planOf("P1"), dao.roomsOf("P1"), dao.roomsOf("P0"), dao.planOf("P1", building = "A-1")),
            )
        }

    @Test
    fun readsRoomFactsForBuilding() =
        stored { dao ->
            dao.replace(
                building = "A-1",
                plans = listOf(plan(floor = "P0", building = "A-1")),
                rooms = listOf(room(id = "9", building = "A-1")),
            )
            val rooms =
                listOf(
                    room(id = "2", floor = "P0", category = "CORRIDOR", function = "Korytarz"),
                    room(id = "1", floor = "P0", category = "ELEVATOR", function = "Winda").copy(liftFloorsJson = LIFT),
                    room(id = "3", floor = "P1", category = "CLASSROOM", function = "Sala"),
                )
            dao.replace("C-13", listOf(plan("P0"), plan("P1")), rooms)
            assertEquals(
                "sale budynku bez geometrii po piętrach i identyfikatorach, z numerem i piętrami windy",
                listOf(
                    fact(floor = "P0", id = "1", number = "101", category = "ELEVATOR", lift = LIFT),
                    fact(floor = "P0", id = "2", number = null, category = "CORRIDOR", lift = null),
                    fact(floor = "P1", id = "3", number = "103", category = "CLASSROOM", lift = null),
                ),
                dao.roomFacts("C-13"),
            )
        }

    private fun fact(floor: String, id: String, number: String?, category: String, lift: String?) =
        FloorRoomFact(
            floor = floor,
            id = id,
            number = number,
            category = category,
            function = FUNCTIONS.getValue(category),
            labelLongitude = 17.05,
            labelLatitude = 51.1,
            liftFloorsJson = lift,
        )

    private fun stored(check: suspend (FloorPlanDao) -> Unit) {
        val database =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), DkDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            runTest { check(database.floorPlans()) }
        } finally {
            database.close()
        }
    }

    private suspend fun FloorPlanDao.planOf(floor: String, building: String = "C-13") =
        plan(building = building, floor = floor)

    private suspend fun FloorPlanDao.roomsOf(floor: String) = rooms(building = "C-13", floor = floor)

    private fun plan(floor: String, building: String = "C-13"): FloorPlanEntity =
        FloorPlanEntity(
            building = building,
            floor = floor,
            label = "Piętro $floor",
            order = floor.drop(1).toInt(),
            source = "Politechnika Wrocławska",
            outlineJson = SQUARE,
            syncedAt = 42,
        )

    private fun room(
        id: String,
        floor: String = "P0",
        building: String = "C-13",
        category: String = "ELEVATOR",
        function: String = "Winda",
    ): FloorRoomEntity =
        FloorRoomEntity(
            building = building,
            floor = floor,
            id = id,
            number = if (id == "2") null else "10$id",
            function = function,
            category = category,
            geometryJson = SQUARE,
            labelLongitude = 17.05,
            labelLatitude = 51.1,
            isLabelled = id != "2",
        )
}

private val FUNCTIONS = mapOf("ELEVATOR" to "Winda", "CORRIDOR" to "Korytarz", "CLASSROOM" to "Sala")

private const val LIFT = """["P0","P1"]"""

private const val SQUARE = """{"type":"MultiPolygon","coordinates":[[[[0,0],[1,0],[1,1],[0,0]]]]}"""
