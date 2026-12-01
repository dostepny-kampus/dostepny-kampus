/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.style.BARRIER_NO_FLOOR_DP
import io.github.dostepnykampus.feature.map.style.BARRIER_SIGN_DP
import io.github.dostepnykampus.feature.map.style.MapImages
import io.github.dostepnykampus.feature.map.style.barrierNoFloorImage
import io.github.dostepnykampus.feature.map.style.barrierSignImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Obrazy barier dla mapy V1: znak każdej uciążliwości, bez słowa obok. Wymagania: US1.3, NFR-21 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarrierImagesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: V1, bariera jako znak uciążliwości bez słowa obok. Wymagania: US1.3, NFR-21 */
    @Test
    fun drawsOnlySigns() {
        val images = barrierImages(images())

        assertEquals("same znaki, bez obrazów słów", signNames().toSet(), images.keys)
        val signs = Severity.entries.map { images.getValue(barrierSignImage(it)) }
        assertEquals(listOf(SIGN_PX), signs.map { it.width }.distinct())
        assertFalse(signs.first().sameAs(signs.last()))
    }

    /**
     * Wiersz: V1 z planem, znak bariery bez piętra ma dopisek „?”, więc jest innym obrazem niż zwykły.
     *
     * Wymagania: US16.1, BR-14, NFR-21
     */
    @Test
    fun marksUnknownFloorSign() {
        val images = barrierImages(images())

        Severity.entries.forEach { severity ->
            val unknown = images.getValue(barrierNoFloorImage(severity))
            assertEquals("bok znaku z „?”", BARRIER_NO_FLOOR_DP * 2, unknown.width)
            assertFalse(
                "znak z „?” różni się od znaku bez „?”",
                unknown.sameAs(images.getValue(barrierSignImage(severity))),
            )
        }
    }

    private fun signNames(): List<String> =
        Severity.entries.flatMap {
            listOf(barrierSignImage(it), barrierNoFloorImage(it))
        }

    private fun images(): MapImages {
        var colors: MapColors? = null
        compose.setContent { DostepnyKampusTheme { colors = DostepnyKampusTheme.mapColors } }
        compose.waitForIdle()
        return MapImages(colors = checkNotNull(colors), density = DENSITY, labelSize = LABEL_PX)
    }

    private companion object {
        const val DENSITY = 2f
        const val LABEL_PX = 28f
        const val SIGN_PX = BARRIER_SIGN_DP * 2
    }
}
