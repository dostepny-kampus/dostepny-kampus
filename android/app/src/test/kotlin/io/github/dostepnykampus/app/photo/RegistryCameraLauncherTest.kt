/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.photo

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Aparat przez rejestr wyników aktywności: zdjęcie, rezygnacja i telefon bez aparatu. */
@RunWith(RobolectricTestRunner::class)
class RegistryCameraLauncherTest {
    private val file = File("zdjecie-1.jpg")

    @Test
    fun takenAndCancelled() =
        runTest {
            mapOf(true to CameraOutcome.TAKEN, false to CameraOutcome.CANCELLED).forEach { (isTaken, outcome) ->
                val registry = AnsweringRegistry(isTaken)
                val launcher = RegistryCameraLauncher(registry) { Uri.fromFile(it) }

                assertEquals("Wynik aparatu: $isTaken", outcome, launcher.takePicture(file))
                assertEquals("Aparat dostał adres pliku", listOf(Uri.fromFile(file)), registry.inputs)
                launcher.unregister()
            }
        }

    @Test
    fun phoneWithoutCamera() =
        runTest {
            val launcher = RegistryCameraLauncher(AnsweringRegistry(isTaken = null)) { Uri.fromFile(it) }

            assertEquals("Telefon bez aparatu", CameraOutcome.UNAVAILABLE, launcher.takePicture(file))
        }

    /** Rejestr, który od razu oddaje wynik [isTaken]; `null` to telefon bez aplikacji aparatu. */
    private class AnsweringRegistry(private val isTaken: Boolean?) : ActivityResultRegistry() {
        val inputs = mutableListOf<Any?>()

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            inputs += input
            dispatchResult(requestCode, isTaken ?: throw ActivityNotFoundException())
        }
    }
}
