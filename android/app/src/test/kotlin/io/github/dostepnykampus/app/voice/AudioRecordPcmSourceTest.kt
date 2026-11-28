/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.Manifest
import android.annotation.SuppressLint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Źródło PCM nad `AudioRecord`: bez nagrywania nic nie czyta, a zatrzymanie zwalnia mikrofon. */
@RunWith(RobolectricTestRunner::class)
class AudioRecordPcmSourceTest {
    private val source = AudioRecordPcmSource()
    private val buffer = ShortArray(160)

    @Test
    fun noReadBeforeStart() {
        assertEquals("Bez nagrywania koniec nagrania", -1, source.read(buffer))
        source.stop()
    }

    @SuppressLint("MissingPermission")
    @Test
    fun stopReleasesMicrophone() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        source.start()
        source.stop()

        assertEquals("Po zatrzymaniu źródło nic nie czyta", -1, source.read(buffer))
    }
}
