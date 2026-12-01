/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.BuildingPlan
import io.github.dostepnykampus.core.model.room.FloorPlan
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.network.building.BuildingsApi
import io.github.dostepnykampus.core.network.building.PlanReply
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

/**
 * Plan budynku (`getBuildingPlan`) na MockWebServer: plan z `ETag`, zapytanie warunkowe, 304, 404, 429
 * i zła treść.
 *
 * Wymagania: US16.1, NFR-34, NFR-48
 */
class BuildingPlanApiTest {
    @Test
    fun returnsPlanWithTag() {
        val expected =
            PlanReply.Changed(
                plan =
                    BuildingPlan(
                        source = SOURCE,
                        floors =
                            listOf(
                                FloorPlan(
                                    floor = Floor(id = "P0", label = "Parter", order = 0),
                                    rooms =
                                        RoomList(
                                            source = SOURCE,
                                            floorOutline = SQUARE_AREA,
                                            rooms = listOf(ROOM, CORRIDOR),
                                        ),
                                ),
                                FloorPlan(
                                    floor = Floor(id = "P1", label = "1 piętro", order = 1),
                                    rooms =
                                        RoomList(
                                            source = SOURCE,
                                            floorOutline = GeoMultiPolygon(emptyList()),
                                            rooms = emptyList(),
                                        ),
                                ),
                            ),
                    ),
                tag = TAG,
            )
        val response = json(HTTP_OK, PLAN).setHeader(name = "ETag", value = TAG)
        val (result, request) = served(response) { plan(symbol = "C-13", tag = null) }
        assertEquals(ApiResult.Success(expected), result, "plan z piętrami, pomieszczeniami bez numeru i ETag")
        assertEquals("/buildings/C-13/plan", request.path, "adres planu budynku")
        assertNull(request.getHeader("If-None-Match"), "pierwsze pobranie bez zapytania warunkowego")
    }

    @Test
    fun asksConditionallyWithKnownTag() {
        val request = served(notModified()) { plan(symbol = "C-13", tag = TAG) }.second
        assertEquals(TAG, request.getHeader("If-None-Match"), "ETag kopii w If-None-Match")
    }

    @Test
    fun reportsUnchangedOnNotModified() {
        val result = served(notModified()) { plan(symbol = "C-13", tag = TAG) }.first
        assertEquals(ApiResult.Success(PlanReply.Unchanged), result, "304 jako plan bez zmian")
    }

    @Test
    fun keepsPlanWithoutTag() {
        val result = served(json(HTTP_OK, PLAN)) { plan(symbol = "C-13", tag = null) }.first
        val changed = assertInstanceOf(PlanReply.Changed::class.java, (result as ApiResult.Success).value, "plan")
        assertNull(changed.tag, "odpowiedź bez ETag daje plan bez znacznika")
    }

    @Test
    fun mapsMissingBuildingToNotFound() {
        val result = served(json(HTTP_NOT_FOUND, """{"status":404}""")) { plan(symbol = "C-99", tag = null) }.first
        assertEquals(ApiResult.NotFound, result, "404 jako brak budynku")
    }

    @Test
    fun reportsThrottlingAsServerError() {
        val throttled = json(HTTP_TOO_MANY_REQUESTS, """{"status":429}""").setHeader(name = "Retry-After", value = "30")
        val result = served(throttled) { plan(symbol = "C-13", tag = TAG) }.first
        val expected = ApiResult.ServerError(code = HTTP_TOO_MANY_REQUESTS, retryAfterSeconds = 30)
        assertEquals(expected, result, "429 jako błąd serwera do ponowienia po Retry-After")
    }

    @Test
    fun rejectsUnreadablePlan() {
        val body = PLAN.replace(oldValue = "ELEVATOR", newValue = "GARAGE")
        val result = served(json(HTTP_OK, body)) { plan(symbol = "C-13", tag = null) }.first
        val error = assertInstanceOf(ApiResult.ServerError::class.java, result, "nieznana grupa jako błąd serwera")
        assertEquals(HTTP_OK, error.code, "nieczytelna treść przy 200")
        assertInstanceOf(IllegalArgumentException::class.java, error.cause, "przyczyna nieczytelnego planu")
    }

    private fun <T> served(response: MockResponse, call: suspend BuildingsApi.() -> T): Pair<T, RecordedRequest> =
        MockWebServer().use { server ->
            server.enqueue(response)
            server.start()
            val api = BuildingsApi(http = OkHttpClient(), json = Json, baseUrl = server.url("/").toString())
            runBlocking { api.call() } to requireNotNull(server.takeRequest(timeout = 1, unit = TimeUnit.SECONDS))
        }

    private fun notModified(): MockResponse = MockResponse().setResponseCode(HTTP_NOT_MODIFIED)

    private fun json(code: Int, body: String): MockResponse =
        MockResponse().setResponseCode(code).setHeader(name = "Content-Type", value = "application/json").setBody(body)

    private companion object {
        const val HTTP_OK = 200
        const val HTTP_NOT_MODIFIED = 304
        const val HTTP_NOT_FOUND = 404
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val SOURCE = "Politechnika Wrocławska"
        const val TAG = "\"0a1b2c\""
        const val SQUARE = """{"type":"MultiPolygon","coordinates":[[[[0,0],[1,0],[1,1],[0,0]]]]}"""
        const val EMPTY = """{"type":"MultiPolygon","coordinates":[]}"""
        const val POINT = """{"type":"Point","coordinates":[0.5,0.25]}"""
        const val PLAN =
            """{"source":"$SOURCE","floors":[""" +
                """{"id":"P0","label":"Parter","order":0,"floorOutline":$SQUARE,"rooms":[""" +
                """{"id":"1","number":"101","function":"Winda","category":"ELEVATOR",""" +
                """"geometry":$SQUARE,"labelPoint":$POINT,"labelled":true,""" +
                """"liftId":"w1","liftFloors":["P0","P1"]},""" +
                """{"id":"2","function":"Korytarz","category":"CORRIDOR",""" +
                """"geometry":$SQUARE,"labelPoint":$POINT,"labelled":false}]},""" +
                """{"id":"P1","label":"1 piętro","order":1,"floorOutline":$EMPTY,"rooms":[]}]}"""
        val SQUARE_AREA =
            GeoMultiPolygon(
                listOf(
                    GeoPolygon(
                        listOf(
                            listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 0.0).map { (lon, lat) ->
                                GeoPoint(longitude = lon, latitude = lat)
                            },
                        ),
                    ),
                ),
            )
        val ROOM =
            Room(
                id = "1",
                number = "101",
                function = "Winda",
                category = RoomCategory.ELEVATOR,
                geometry = SQUARE_AREA,
                labelPoint = GeoPoint(longitude = 0.5, latitude = 0.25),
                isLabelled = true,
                liftId = "w1",
                liftFloors = listOf("P0", "P1"),
            )
        val CORRIDOR =
            Room(
                id = "2",
                number = null,
                function = "Korytarz",
                category = RoomCategory.CORRIDOR,
                geometry = SQUARE_AREA,
                labelPoint = GeoPoint(longitude = 0.5, latitude = 0.25),
                isLabelled = false,
            )
    }
}
