/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.Manifest
import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Krok 3 V4 bez pozycji z telefonu: wybór miejsca na mapie po 10 s, przy „Brak pozycji” i strzałkami. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class QuickPlacePickerTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private val saved = mutableListOf<SubmissionContent>()
    private val sent = mutableListOf<Boolean>()

    /**
     * Po 10 s bez pozycji osoba wybiera miejsce na mapie w konturze budynku i wysyła zgłoszenie z tym miejscem.
     * Scenariusz: zgloszenie-szybkie.feature: Bez pozycji przez 10 s osoba wskazuje miejsce na mapie
     *   i wysyła zgłoszenie
     *
     * Wymagania: US4.1, NFR-23
     */
    @Test
    fun sendsPickedPlace() {
        show(PositionSource { flow { awaitCancellation() } })
        compose.onNodeWithText("Ustalamy, gdzie jesteś…").assertIsDisplayed()
        compose.onNodeWithText("Wybierz miejsce na mapie").assertDoesNotExist()
        compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(OFFER_SECONDS)) }
        compose.onNodeWithText("Wybierz miejsce na mapie").performClick()
        compose.onNodeWithText("Wybierz to miejsce").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MS) { compose.hasNode("Dołączymy miejsce wskazane na mapie.") }
        compose.onNodeWithText("Wyślij").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MS) { sent.isNotEmpty() }
        val content = saved.single()
        assertEquals("to samo zdjęcie", listOf("zdjecie-1"), content.photoIds)
        assertEquals("ta sama grupa", BarrierGroup.TOILETS, content.barrierGroup)
        assertEquals("długość w konturze A-1", CONTOUR_LONGITUDE, content.location.longitude, DELTA)
        assertEquals("szerokość w konturze A-1", CONTOUR_LATITUDE, content.location.latitude, DELTA)
    }

    /** „Brak pozycji” proponuje wybór od razu; strzałka i powiększenie przesuwają znacznik. Wymagania: NFR-53 */
    @Test
    fun movesMarkerWithArrow() {
        show(PositionSource { flow { throw SecurityException("brak zgody") } })
        compose.onNodeWithText("Wybierz miejsce na mapie").performClick()
        repeat(times = 2) { compose.onNodeWithContentDescription("Powiększ").performClick() }
        compose.onNodeWithContentDescription("Przesuń mapę w prawo").performClick()
        compose.onNodeWithText("Wybierz to miejsce").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MS) { compose.hasNode("Dołączymy miejsce wskazane na mapie.") }
        compose.onNodeWithText("Wyślij").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MS) { sent.isNotEmpty() }
        val east = saved.single().location.longitude
        assertTrue("znacznik na wschód od środka A-1", east > CONTOUR_LONGITUDE && east < CONTOUR_EAST_EDGE)
    }

    private fun ComposeContentTestRule.hasNode(text: String): Boolean =
        onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun show(positions: PositionSource) {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val route =
            ReportRoute(
                step = ReportStep.SEND,
                photoId = "zdjecie-1",
                photoPath = photo.path,
                group = BarrierGroup.TOILETS,
            )
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val send = quickSendModel(positions = positions, saver = { content, _, _ -> saved.add(content) })
        val actions = QuickReportActions(onNext = {}, onSent = { sent.add(it) }, onBack = {}, onBackToMap = {})
        compose.showQuickReport(route = mutableStateOf(route), actions = actions, send = send)
    }

    private companion object {
        const val OFFER_SECONDS = 10L
        const val WAIT_MS = 5_000L
        const val DELTA = 1e-9
        const val CONTOUR_LONGITUDE = 17.0605
        const val CONTOUR_LATITUDE = 51.1105
        const val CONTOUR_EAST_EDGE = 17.061
    }
}
