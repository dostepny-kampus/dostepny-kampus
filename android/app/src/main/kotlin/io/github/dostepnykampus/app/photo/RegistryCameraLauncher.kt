/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.photo

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CompletableDeferred
import java.io.File

/**
 * [CameraLauncher] przez rejestr wyników aktywności i systemowy kontrakt „zrób zdjęcie”.
 * [takePicture] wywołuje się w wątku interfejsu; [unregister] zwalnia wpis, gdy aktywność znika.
 *
 * @param registry rejestr wyników aktywności
 * @param uriFor adres pliku dla aplikacji aparatu
 */
internal class RegistryCameraLauncher(
    registry: ActivityResultRegistry,
    private val uriFor: (File) -> Uri,
) : CameraLauncher {
    private var pending: CompletableDeferred<Boolean>? = null

    private val launcher =
        registry.register(KEY, ActivityResultContracts.TakePicture()) { isTaken -> pending?.complete(isTaken) }

    override suspend fun takePicture(file: File): CameraOutcome {
        val result = CompletableDeferred<Boolean>().also { pending = it }
        try {
            launcher.launch(uriFor(file))
        } catch (_: ActivityNotFoundException) {
            return CameraOutcome.UNAVAILABLE
        }
        return if (result.await()) CameraOutcome.TAKEN else CameraOutcome.CANCELLED
    }

    /** Usuwa aparat z rejestru. */
    fun unregister() {
        launcher.unregister()
    }

    private companion object {
        const val KEY = "aparat-za-kontraktem"
    }
}
