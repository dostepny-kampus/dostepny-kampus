/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.path

import io.github.dostepnykampus.core.data.cache.FakeServerCopyDao
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.cache.ACCESSIBLE_PATHS_COPY
import io.github.dostepnykampus.core.database.cache.ServerCopyEntity
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.coroutines.EmptyCoroutineContext

/** Ścieżki dostosowane i pochylnie z serwera z kopią w bazie na czas bez sieci. Wymagania: US1.4, NFR-10, NFR-11 */
class AccessiblePathsTest {
    private val dao = FakeServerCopyDao()

    @Test
    fun savesServerPathsAsCopy() =
        runBlocking {
            val online = source { ServerReply.Ok(NETWORK) }.network()

            assertEquals(NETWORK, online, "odcinki i pochylnie z odpowiedzi serwera")
            assertEquals(SYNCED, dao.rows[ACCESSIBLE_PATHS_COPY]?.syncedAt, "chwila pobrania zapisana z kopią")
        }

    @Test
    fun givesCopyWhenServerFails() =
        runBlocking {
            source { ServerReply.Ok(NETWORK) }.network()

            assertEquals(
                List(2) { NETWORK },
                listOf(source { ServerReply.Offline }.network(), source { ServerReply.Fault(code = 500) }.network()),
                "bez sieci i przy błędzie serwera odcinki i pochylnie z kopii",
            )
        }

    @Test
    fun givesEmptyWithoutCopy() =
        runBlocking {
            assertEquals(PathNetwork.EMPTY, source { ServerReply.Offline }.network(), "brak kopii")
        }

    @Test
    fun givesEmptyForBrokenCopy() =
        runBlocking {
            dao.save(ServerCopyEntity(key = ACCESSIBLE_PATHS_COPY, documentJson = "[{\"id\":", syncedAt = SYNCED))

            assertEquals(PathNetwork.EMPTY, source { ServerReply.Offline }.network(), "zepsuta kopia")
        }

    @Test
    fun replacesCopyWithEmptyReply() =
        runBlocking {
            source { ServerReply.Ok(NETWORK) }.network()
            source { ServerReply.Ok(PathNetwork.EMPTY) }.network()

            assertEquals(PathNetwork.EMPTY, source { ServerReply.Offline }.network(), "pusta kopia")
        }

    @Test
    fun givesEmptyForCopyWithoutRamps() =
        runBlocking {
            val paths = """[{"id":"p-1","line":[{"longitude":17.06,"latitude":51.107}]}]"""
            dao.save(ServerCopyEntity(key = ACCESSIBLE_PATHS_COPY, documentJson = paths, syncedAt = SYNCED))

            assertEquals(PathNetwork.EMPTY, source { ServerReply.Offline }.network(), "kopia sprzed pochylni")
        }

    private fun source(server: suspend () -> ServerReply<PathNetwork>) =
        ServerAccessiblePaths(copy = pathCopy(dao, EmptyCoroutineContext), server = server) { SYNCED }

    private companion object {
        const val SYNCED = 42L
        val PATH =
            AccessiblePath(
                id = "p-1",
                line =
                    listOf(
                        GeoPoint(longitude = 17.06, latitude = 51.107),
                        GeoPoint(longitude = 17.061, latitude = 51.108),
                    ),
            )
        val NETWORK =
            PathNetwork(
                paths = listOf(PATH),
                ramps = listOf(Ramp(id = "7", location = GeoPoint(longitude = 17.062, latitude = 51.109))),
            )
    }
}
