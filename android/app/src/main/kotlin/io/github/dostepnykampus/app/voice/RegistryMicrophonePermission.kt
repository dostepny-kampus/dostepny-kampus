/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import io.github.dostepnykampus.feature.voice.MicrophonePermission
import kotlinx.coroutines.CompletableDeferred

/**
 * [MicrophonePermission] nad uprawnieniem `RECORD_AUDIO` i systemową prośbą przez rejestr wyników aktywności.
 * [request] wywołuje się w wątku interfejsu; [unregister] zwalnia wpis, gdy aktywność znika.
 *
 * TODO(#1494): prośba z przycisku mikrofonu na V4.
 *
 * @param context kontekst do sprawdzenia uprawnienia
 * @param registry rejestr wyników aktywności
 */
internal class RegistryMicrophonePermission(
    private val context: Context,
    registry: ActivityResultRegistry,
) : MicrophonePermission {
    private var pending: CompletableDeferred<Boolean>? = null

    private val launcher =
        registry.register(KEY, ActivityResultContracts.RequestPermission()) { isGranted ->
            pending?.complete(isGranted)
        }

    override fun isGranted(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override suspend fun request(): Boolean {
        val answer = CompletableDeferred<Boolean>().also { pending = it }
        launcher.launch(Manifest.permission.RECORD_AUDIO)
        return answer.await()
    }

    /** Usuwa prośbę o mikrofon z rejestru. */
    fun unregister() {
        launcher.unregister()
    }

    private companion object {
        const val KEY = "mikrofon-dialogu"
    }
}
