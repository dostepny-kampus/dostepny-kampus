/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeWithVelocity
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.app.navigation.sheetCard
import io.github.dostepnykampus.feature.map.building.CardMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

private val CardHeight = 120.dp
private val SwipeDown = 500.dp
private const val SWIPE_MILLIS = 600L
private const val BUTTON = "Pokaż wejście na mapie"

/**
 * Przycisk niskiej karty V2 działa po rozwinięciu arkusza i zsunięciu go z powrotem: rzut w dół kończy się na niskiej
 * karcie, a pierwsze dotknięcie przycisku trafia w przycisk, nie zaczyna przeciągania arkusza.
 *
 * Wymagania: US2.1, US2.8, NFR-53
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
internal class SheetTapAfterFlingTest(private val pace: DragPace) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var clicks = 0

    /**
     * Wiersz: rozwinięcie uchwytem → zsunięcie w tempie [pace] → dotknięcie przycisku → jedno kliknięcie.
     * Scenariusz: przegladanie-mapy.feature: Po zsunięciu rozwiniętej karty jej przyciski od razu działają
     */
    @Test
    fun buttonWorksAfterCollapse() {
        compose.openCardOverMap {
            val height = if (sheetCard().mode == CardMode.Compact) CardHeight else 2000.dp
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Button(onClick = { clicks++ }) { Text(text = BUTTON) }
                Spacer(modifier = Modifier.requiredHeight(height))
            }
        }
        val handle = compose.onNodeWithContentDescription(EXPAND_HANDLE)
        handle.performClick()
        compose.waitForIdle()
        handle.performTouchInput {
            val end = center + Offset(x = 0f, y = SwipeDown.toPx())
            if (pace == DragPace.Stopped) {
                swipe(start = center, end = end, durationMillis = SWIPE_MILLIS)
            } else {
                swipeWithVelocity(start = center, end = end, endVelocity = pace.dpPerSecond.dp.toPx())
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText(BUTTON).performClick()
        compose.waitForIdle()
        assertEquals("kliknięcia przycisku po zsunięciu ($pace)", 1, clicks)
    }

    /** Przypadki: trzy tempa zsunięcia. */
    companion object {
        /** Tempo zsunięcia arkusza. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = DragPace.entries.map { arrayOf<Any>(it) }
    }
}
