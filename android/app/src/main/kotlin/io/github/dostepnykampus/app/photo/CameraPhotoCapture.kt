/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.photo

import android.content.Context
import io.github.dostepnykampus.core.data.photo.PhotoCapture
import io.github.dostepnykampus.core.data.photo.PhotoFailure
import io.github.dostepnykampus.core.data.photo.PhotoRequest
import io.github.dostepnykampus.core.data.photo.PhotoResult
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.feature.capture.photo.photoFile
import io.github.dostepnykampus.feature.capture.photo.shrinkPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext

/** Wynik aplikacji aparatu, która zapisuje zdjęcie do wskazanego pliku. */
internal enum class CameraOutcome {
    /** Zdjęcie zapisane w pliku. */
    TAKEN,

    /** Osoba zamknęła aparat bez zdjęcia. */
    CANCELLED,

    /** Telefon nie ma aplikacji aparatu. */
    UNAVAILABLE,
}

/** Aplikacja aparatu otwierana z zapisem do pliku. */
internal fun interface CameraLauncher {
    /** Otwiera aparat z zapisem do [file] i czeka na wynik. */
    suspend fun takePicture(file: File): CameraOutcome
}

/**
 * [PhotoCapture] nad aparatem z `feature/capture`: plik w katalogu zdjęć zgłoszeń, przekodowanie jak na C2.
 * Bez gotowego zdjęcia, także po anulowaniu korutyny, plik próby jest usuwany.
 *
 * TODO(#1536): wiązanie w grafie Hilt dla ekranu dialogu.
 *
 * @param camera aplikacja aparatu
 * @param fileFor plik zdjęcia o identyfikatorze z żądania
 * @param transcode przekodowanie pliku z aparatu; `false`, gdy plik nie jest obrazem
 * @param workContext wątek przekodowania
 */
internal class CameraPhotoCapture(
    private val camera: CameraLauncher,
    private val fileFor: (String) -> File,
    private val transcode: (File) -> Boolean,
    private val workContext: CoroutineContext = Dispatchers.IO,
) : PhotoCapture {
    /** Aparat z plikami zdjęć w pamięci aplikacji [context]. */
    constructor(context: Context, camera: CameraLauncher) : this(
        camera = camera,
        fileFor = { id -> photoFile(filesDir = context.filesDir, id = id) },
        transcode = ::shrinkPhoto,
    )

    override suspend fun capture(request: PhotoRequest): PhotoResult {
        val file = fileFor(request.photoId)
        val result =
            try {
                resultOf(request = request, file = file)
            } catch (cancelled: CancellationException) {
                file.delete()
                throw cancelled
            }
        if (result !is PhotoResult.Ready) file.delete()
        return result
    }

    private suspend fun resultOf(request: PhotoRequest, file: File): PhotoResult =
        when (camera.takePicture(file)) {
            CameraOutcome.TAKEN -> transcoded(request = request, file = file)
            CameraOutcome.CANCELLED -> PhotoResult.Cancelled(request)
            CameraOutcome.UNAVAILABLE -> PhotoResult.Failed(request = request, reason = PhotoFailure.UNAVAILABLE)
        }

    private suspend fun transcoded(request: PhotoRequest, file: File): PhotoResult =
        if (withContext(workContext) { transcode(file) }) {
            PhotoResult.Ready(request = request, photo = PendingPhotoDraft(photoId = request.photoId, path = file.path))
        } else {
            PhotoResult.Failed(request = request, reason = PhotoFailure.PROCESSING)
        }
}
