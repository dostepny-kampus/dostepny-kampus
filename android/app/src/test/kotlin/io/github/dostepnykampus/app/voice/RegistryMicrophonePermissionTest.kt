/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.Manifest
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import io.github.dostepnykampus.feature.voice.speech.VoiceStart
import io.github.dostepnykampus.feature.voice.speech.startVoice
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Uprawnienie do mikrofonu w systemie: przyznane wcześniej, przyznane po prośbie i odmowa. */
@RunWith(RobolectricTestRunner::class)
class RegistryMicrophonePermissionTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun grantedEarlier() {
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

        val permission = RegistryMicrophonePermission(app, AnsweringRegistry(isGranted = false))

        assertTrue("Dostęp przyznany wcześniej", permission.isGranted())
    }

    @Test
    fun grantedAfterRequest() =
        runTest {
            shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO)
            val registry = AnsweringRegistry(isGranted = true)
            val permission = RegistryMicrophonePermission(app, registry)

            assertFalse("Bez dostępu przed prośbą", permission.isGranted())
            assertEquals("Po przyznaniu dialog słucha", VoiceStart.LISTEN, startVoice(permission))
            assertEquals("System pyta o mikrofon", listOf(Manifest.permission.RECORD_AUDIO), registry.inputs)
            permission.unregister()
        }

    @Test
    fun deniedRequest() =
        runTest {
            shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO)
            val permission = RegistryMicrophonePermission(app, AnsweringRegistry(isGranted = false))

            assertEquals("Odmowa prowadzi do V4 bez głosu", VoiceStart.FORM_WITHOUT_VOICE, startVoice(permission))
        }

    /** Rejestr, który od razu oddaje odpowiedź osoby [isGranted] na prośbę o uprawnienie. */
    private class AnsweringRegistry(private val isGranted: Boolean) : ActivityResultRegistry() {
        val inputs = mutableListOf<Any?>()

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            inputs += input
            dispatchResult(requestCode, isGranted)
        }
    }
}
