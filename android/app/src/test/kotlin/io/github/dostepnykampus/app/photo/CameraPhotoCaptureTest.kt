/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.photo

import io.github.dostepnykampus.core.data.photo.PhotoCapture
import io.github.dostepnykampus.core.data.photo.PhotoFailure
import io.github.dostepnykampus.core.data.photo.PhotoRequest
import io.github.dostepnykampus.core.data.photo.PhotoResult
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** Moduł spoza `feature/capture` dostaje zdjęcie przez kontrakt [PhotoCapture]. */
@OptIn(ExperimentalCoroutinesApi::class)
class CameraPhotoCaptureTest {
    @TempDir
    lateinit var dir: File

    private val request = PhotoRequest(photoId = "zdjecie-1")

    private fun capture(outcome: CameraOutcome, isImage: Boolean = true): PhotoCapture =
        CameraPhotoCapture(
            camera = { file -> outcome.also { if (it == CameraOutcome.TAKEN) file.writeText("jpeg") } },
            fileFor = { id -> File(dir, "$id.jpg").apply { writeText("") } },
            transcode = { isImage },
            workContext = UnconfinedTestDispatcher(),
        )

    @Test
    fun takenPhotoIsReady() =
        runTest {
            val result = capture(CameraOutcome.TAKEN).capture(request)

            val photo = PendingPhotoDraft(photoId = "zdjecie-1", path = File(dir, "zdjecie-1.jpg").path)
            assertEquals(PhotoResult.Ready(request = request, photo = photo), result, "Zdjęcie gotowe przez kontrakt")
            assertTrue(File(photo.path).exists(), "Plik zdjęcia zostaje dla wywołującego")
        }

    @Test
    fun noPhotoDeletesFile() =
        runTest {
            val notImage = capture(CameraOutcome.TAKEN, isImage = false)
            val cases =
                listOf(
                    capture(CameraOutcome.CANCELLED) to PhotoResult.Cancelled(request),
                    capture(CameraOutcome.UNAVAILABLE) to PhotoResult.Failed(request, PhotoFailure.UNAVAILABLE),
                    notImage to PhotoResult.Failed(request, PhotoFailure.PROCESSING),
                )
            cases.forEach { (camera, expected) ->
                assertEquals(expected, camera.capture(request), "Wynik bez zdjęcia: $expected")
                assertFalse(File(dir, "zdjecie-1.jpg").exists(), "Plik próby usunięty: $expected")
            }
        }

    @Test
    fun cancelledCoroutineDeletesFile() =
        runTest {
            val never = CompletableDeferred<CameraOutcome>()
            val camera =
                CameraPhotoCapture(
                    camera = { never.await() },
                    fileFor = { id -> File(dir, "$id.jpg").apply { writeText("") } },
                    transcode = { true },
                )
            val running = async { camera.capture(request) }
            runCurrent()
            running.cancel()
            runCurrent()

            assertTrue(running.isCancelled, "Anulowanie korutyny nie jest rezygnacją osoby")
            assertFalse(File(dir, "zdjecie-1.jpg").exists(), "Plik przerwanej próby usunięty")
        }
}
