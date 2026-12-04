/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.building.BuildingFloors
import io.github.dostepnykampus.core.location.PositionFix
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.feature.capture.navigation.ReportPlace
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import io.github.dostepnykampus.feature.capture.report.ReportSaver
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/**
 * Ekran V4: krok 2 przekazuje grupę i piętro dalej, a potwierdzenie prowadzi do mapy.
 *
 * Wymagania: US4.1, US4.4, US4.5
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class QuickReportScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private val next = mutableListOf<ReportRoute>()
    private var toMap = 0
    private var backs = 0
    private val shown = mutableStateOf(ReportRoute())
    private val saved = mutableListOf<SubmissionContent>()
    private val sent = mutableListOf<Boolean>()
    private val actions =
        QuickReportActions(
            onNext = { next.add(it) },
            onSent = { sent.add(it) },
            onBack = { backs++ },
            onBackToMap = { toMap++ },
        )
    private val atGroup = ReportRoute(step = ReportStep.GROUP, photoId = "zdjecie-1", photoPath = "/zdjecie-1.jpg")

    /** Pozycja nieznana (odbiornik bez odczytu): pytanie o piętro jak w budynku podstawowym. Wymagania: BR-14 */
    @Test
    fun goesToStepThreeWithFloor() {
        show(atGroup)
        compose.onNodeWithText("Krok 2 z 3").assertIsDisplayed()
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Parter").performClick()
        val expected = atGroup.copy(group = BarrierGroup.TOILETS, floorNumber = 0, isFloorAsked = true)
        assertEquals(listOf(expected), next)
    }

    /**
     * Wiersz: V4 krok 2, „Nie wiem” → krok 3 bez piętra, z odnotowanym pytaniem o piętro. Budynek zgłoszenia
     * ustala serwer z konturu, więc ten krok sprawdzają testy serwera.
     * Scenariusz (częściowo): zgloszenie-szybkie.feature: Odpowiedź „Nie wiem” zostawia piętro puste i pozwala
     *   wysłać zgłoszenie
     *
     * Wymagania: US4.5
     */
    @Test
    fun goesToStepThreeUnknownFloor() {
        show(atGroup)
        compose.onNodeWithText("Schody i windy").performClick()
        compose.onNodeWithText("Nie wiem").performClick()
        assertEquals(listOf(atGroup.copy(group = BarrierGroup.VERTICAL_CIRCULATION, isFloorAsked = true)), next)
    }

    /** Wiersz: V4 krok 2, pozycja poza konturem → bez pytania o piętro, zgłoszenie bez piętra. Wymagania: BR-14 */
    @Test
    fun skipsFloorOutside() {
        show(atGroup, positions = PositionSource { flowOf(PositionFix(OUTSIDE, ACCURACY, 0L)) })
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Na którym piętrze?").assertDoesNotExist()
        assertEquals(listOf(atGroup.copy(group = BarrierGroup.TOILETS)), next)
        val position = QuickPosition(point = OUTSIDE, accuracyMeters = ACCURACY, isInBuilding = false)
        val sent = next.single()
        val report = requireNotNull(sent.quickReport())
        assertNull(report.content(position).floor)
    }

    /** Wiersz: V4 krok 2, pozycja w konturze → pytanie o piętro. Wymagania: BR-14 */
    @Test
    fun asksFloorInside() {
        show(atGroup, positions = PositionSource { flowOf(PositionFix(INSIDE, ACCURACY, 0L)) })
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Na którym piętrze?").assertIsDisplayed()
        assertEquals(emptyList<ReportRoute>(), next)
    }

    /**
     * Pozycja w konturze A-1: nad pytaniem o piętro napis z budynkiem.
     * Scenariusz: zgloszenie-szybkie.feature: Pytanie o piętro podaje budynek z bieżącej pozycji
     *
     * Wymagania: US4.5, BR-14
     */
    @Test
    fun showsBuildingAboveFloors() {
        show(atGroup, positions = PositionSource { flowOf(PositionFix(INSIDE, ACCURACY, 0L)) })
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Budynek A-1").assertIsDisplayed()
        compose.onNodeWithText("Na którym piętrze?").assertIsDisplayed()
    }

    /** Pozycja nieznana: pytanie o piętro bez napisu z budynkiem. Wymagania: BR-14 */
    @Test
    fun omitsBuildingWhenUnknown() {
        show(atGroup)
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Na którym piętrze?").assertIsDisplayed()
        compose.onNodeWithText("Budynek", substring = true).assertDoesNotExist()
    }

    /** Wiersz: V4 krok 2 w budynku szczegółowym, piętro z danych PWr do kroku 3. Wymagania: US4.5 */
    @Test
    fun passesDetailedFloor() {
        val plan = FloorList(source = "PWr", floors = listOf(Floor(id = "A-1/p-1", label = "Piwnica", order = -1)))
        show(
            atGroup,
            positions = PositionSource { flowOf(PositionFix(INSIDE, ACCURACY, 0L)) },
            floors = { symbol -> plan.takeIf { symbol == "A-1" } },
        )
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Piwnica").performClick()
        val chosen = atGroup.copy(group = BarrierGroup.TOILETS, floorId = "A-1/p-1", floorLabel = "Piwnica")
        assertEquals(listOf(chosen.copy(isFloorAsked = true)), next)
    }

    @Test
    fun goesToStepThreeWithoutFloor() {
        show(atGroup)
        compose.onNodeWithText("Coś innego").performClick()
        assertEquals(listOf(atGroup.copy(group = BarrierGroup.OTHER)), next)
    }

    /** Wiersz: V4, po „Wyślij” potwierdzenie dostaje fokus, więc TalkBack czyta je od razu. Wymagania: NFR-18 */
    @Test
    fun focusesConfirmation() {
        show(ReportRoute(step = ReportStep.SENT))
        compose.onNodeWithText("Dziękujemy", substring = true).assertIsFocused()
    }

    @Test
    fun returnsToMapAfterConfirm() {
        show(ReportRoute(step = ReportStep.SENT))
        compose.onNodeWithText("Wróć do mapy").performClick()
        assertEquals(1, toMap)
    }

    /**
     * Wiersz: V4 potwierdzenie z siecią → zgłoszenie trafi do weryfikacji, bez listy zgłoszeń i statusów.
     * Scenariusz: zgloszenie-szybkie.feature: Potwierdzenie po wysłaniu bez dalszego statusu
     *
     * Wymagania: US4.4
     */
    @Test
    fun confirmsSentWithoutStatus() {
        show(ReportRoute(step = ReportStep.SENT))
        compose.onNodeWithText("Sprawdzimy zdjęcie", substring = true).assertIsDisplayed()
        val statuses = listOf("Moje zgłoszenia", "Wysłane", "W weryfikacji")
        statuses.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    /**
     * Wiersz: V4 krok 1 ze zdjęciem, „Wstecz” → potwierdzenie rezygnacji; zdjęcie znika po potwierdzeniu.
     * Scenariusz (częściowo): zgloszenie-szybkie-powrot.feature: Powrót między krokami nie usuwa zdjęcia ani grupy
     *   barier
     *
     * Wymagania: US4.8
     */
    @Test
    fun leavesAfterConfirm() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        show(ReportRoute(step = ReportStep.PHOTO, photoId = "zdjecie-1", photoPath = photo.path))
        compose.onNodeWithText("Wstecz").performClick()
        compose.onNodeWithText("Wróć do zdjęcia").performClick()
        compose.onNodeWithText("Krok 1 z 3").assertIsDisplayed()
        assertEquals(0, backs)
        assertTrue("zdjęcie zostaje w telefonie", photo.exists())
        compose.onNodeWithText("Wstecz").performClick()
        compose.onNodeWithText("Tak, zrezygnuj").performClick()
        assertEquals(1, backs)
        assertFalse(photo.exists())
    }

    /**
     * Wiersz: V4 krok 1 po powrocie z kroku 2 pokazuje zrobione zdjęcie i nadal pozwala przejść dalej.
     * Scenariusz (częściowo): zgloszenie-szybkie-powrot.feature: Powrót między krokami nie usuwa zdjęcia ani grupy
     *   barier
     *
     * Wymagania: US4.8
     */
    @Test
    fun showsPhotoOnReturnToStepOne() {
        val photo = folder.newFile("zdjecie-1.jpg")
        photo.outputStream().use { out ->
            Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        show(ReportRoute(step = ReportStep.PHOTO, photoId = "zdjecie-1", photoPath = photo.path))
        val preview = hasContentDescription("Zrobione zdjęcie 1 z 1")
        compose.waitUntil(timeoutMillis = PREVIEW_MS) { compose.onAllNodes(preview).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(preview).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Dalej").assertIsEnabled()
    }

    /**
     * Wiersz: V4 krok 2 po ponownym przejściu dalej pokazuje grupę „Toalety” wybraną wcześniej.
     * Scenariusz (częściowo): zgloszenie-szybkie-powrot.feature: Powrót między krokami nie usuwa zdjęcia ani grupy
     *   barier
     *
     * Wymagania: US4.8
     */
    @Test
    fun keepsToiletsOnReturnToStepTwo() {
        show(atGroup.copy(group = BarrierGroup.TOILETS))
        compose.onNodeWithText("Krok 2 z 3").assertIsDisplayed()
        compose.onNodeWithText("Toalety").assertIsSelected()
    }

    /** Wiersz: V4 krok 1 po „Zgłoś barierę przy wejściu”, napis z wejściem. Wymagania: US4.6 */
    @Test
    fun showsEntranceLine() {
        show(ReportRoute(entranceId = "node/6"))
        compose.onNodeWithText("Wejście: „G”").assertIsDisplayed()
        compose.onNodeWithText("Zrób zdjęcie").assertIsDisplayed()
    }

    /**
     * Wiersz: V4 brak sieci → „Zapisaliśmy zdjęcie w telefonie…” z późniejszym sprawdzeniem i „Wróć do mapy”.
     * Scenariusz: zgloszenie-szybkie.feature: Potwierdzenie bez sieci mówi o późniejszej wysyłce
     *
     * Wymagania: US4.2, US4.4
     */
    @Test
    fun confirmsSavedOffline() {
        show(ReportRoute(step = ReportStep.SENT, isSavedOffline = true))
        val saved =
            "Zapisaliśmy zdjęcie w telefonie. Wyślemy je sami, gdy wróci internet. " +
                "Potem sprawdzimy zdjęcie, a jeśli bariera się potwierdzi, pokażemy ją na mapie."
        compose.onNodeWithText(saved).assertIsDisplayed()
        compose.onNodeWithText("Dziękujemy", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Wróć do mapy").performClick()
        assertEquals(1, toMap)
    }

    /**
     * Wiersz: V4 brak sieci → nad potwierdzeniem linia „Bez internetu” z dniem pobrania danych mapy, jak na V1.
     *
     * Wymagania: US9.1, NFR-10, US4.2
     */
    @Test
    fun showsOfflineLineOnSaved() {
        val synced = Instant.parse("2026-10-27T09:00:00Z")
        val barriers =
            object : AcceptedBarriers {
                override suspend fun barriers(): List<AcceptedBarrier> = emptyList()

                override fun syncedAt(): Instant = synced
            }
        val send = quickSendModel(positions = PositionSource { flowOf() }, saver = { _, _, _ -> })
        shown.value = ReportRoute(step = ReportStep.SENT, isSavedOffline = true)
        compose.showQuickReport(route = shown, actions = actions, send = send, barriers = barriers)

        val line = compose.onNodeWithText("Bez internetu · dane z 27.10.2026").fetchSemanticsNode().boundsInRoot
        val saved = compose.onNodeWithText("Zapisaliśmy", substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue("linia nad potwierdzeniem", line.bottom <= saved.top)
    }

    /**
     * Wiersz: V4 brak pozycji → „Zrezygnuj” pyta o rezygnację, zdjęcie zostaje do decyzji, potem mapa.
     *
     * Wymagania: UC7
     */
    @Test
    fun givesUpWithoutPosition() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        show(atSend(photo.path))
        compose.onNodeWithText("Telefon nie ustalił", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Zrezygnuj").performClick()
        compose.onNodeWithText("Wróć do zdjęcia").performClick()
        compose.onNodeWithText("Spróbuj ponownie").assertIsDisplayed()
        assertTrue("zdjęcie zostaje w telefonie", photo.exists())
        compose.onNodeWithText("Zrezygnuj").performClick()
        compose.onNodeWithText("Tak, zrezygnuj").performClick()
        assertEquals(1, toMap)
        assertFalse(photo.exists())
    }

    /**
     * Wiersz: V4 krok 1 bez wybranego wejścia → bez napisu o wejściu.
     * Scenariusz (częściowo): zgloszenie-szybkie.feature: Odnośnik w wierszu kilku wejść bez danych bierze miejsce
     *   z bieżącej pozycji
     *
     * Wymagania: US4.6
     */
    @Test
    fun opensStepOneWithoutEntrance() {
        show(ReportRoute())
        compose.onNodeWithText("Wejście", substring = true).assertDoesNotExist()
    }

    /**
     * Wiersz: V4 po „Zgłoś barierę przy wejściu” → bez zgody na lokalizację, bez odbiornika pozycji i bez pytania
     *   o piętro.
     * Scenariusz (częściowo): zgloszenie-szybkie.feature: Zgłoszenie przy wejściu ma miejsce w punkcie wybranego
     *   wejścia
     *
     * Wymagania: US4.6, BR-8
     */
    @Test
    fun skipsLocationAtEntrance() {
        var isListened = false
        val atEntrance = atGroup.copy(entranceId = "node/6")
        show(atEntrance, positions = PositionSource { flow { isListened = true } }, isLocationGranted = false)
        compose.onNodeWithText("Toalety").performClick()
        compose.onNodeWithText("Na którym piętrze?").assertDoesNotExist()
        assertEquals(listOf(atEntrance.copy(group = BarrierGroup.TOILETS)), next)
        assertFalse(isListened)
    }

    /**
     * Wiersz: V4 po przycisku zgłoszenia w arkuszu toalety → napis obiektu w kroku 1, bez zgody na lokalizację,
     *   bez odbiornika pozycji i bez pytania o piętro w kroku 2.
     * Scenariusz (częściowo, przykład: arkusz toalety): zgloszenie-szybkie.feature: Zgłoszenie przy obiekcie
     *   planu ma miejsce w punkcie obiektu i piętro planu
     *
     * Wymagania: US4.6, BR-8, BR-14
     */
    @Test
    fun reportsAtPlanObject() {
        var isListened = false
        val place =
            ReportPlace(
                category = RoomCategory.ACCESSIBLE_TOILET,
                buildingSymbol = "A-1",
                floorId = "A-1/p0",
                floorLabel = "Parter",
                latitude = 51.1105,
                longitude = 17.0605,
            )
        val positions = PositionSource { flow { isListened = true } }
        show(ReportRoute(place = place), positions = positions, isLocationGranted = false)
        compose.onNodeWithText("Toaleta dostosowana: Budynek A-1, parter").assertIsDisplayed()
        compose.onNodeWithText("Zrób zdjęcie").assertIsDisplayed()
        assertFalse(isListened)
    }

    /** Wiersz: V4 krok 3 przy wejściu → napis o wejściu zamiast zdania o miejscu, „Wyślij” czynne. Wymagania: US4.6 */
    @Test
    fun sendsAtEntrance() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        show(atSend(photo.path).copy(entranceId = "node/6"), isLocationGranted = false)
        compose.onNodeWithText("Wejście: „G”").assertIsDisplayed()
        compose.onNodeWithText("Wyślij").assertIsEnabled()
    }

    /**
     * Bez pozycji „Wyślij” nic nie wysyła, a komunikat mówi, co zrobić; zdjęcie i grupa „Coś innego” zostają.
     * Scenariusz: zgloszenie-szybkie.feature: Bez bieżącej pozycji zgłoszenie czeka na ponowną próbę
     *
     * Wymagania: UC7, US4.1
     */
    @Test
    fun keepsReportWithoutPosition() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        show(atSend(photo.path).copy(group = BarrierGroup.OTHER))
        compose.onNodeWithText("Telefon nie ustalił, gdzie jesteś.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Podejdź do okna", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Wyślij").assertDoesNotExist()
        compose.onNodeWithText("Spróbuj ponownie").assertIsDisplayed()
        compose.onNodeWithText("Dziękujemy", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Coś innego").assertIsDisplayed()
        assertTrue("zdjęcie zostaje w telefonie", photo.exists())
        assertTrue("zgłoszenie nie zapisuje się w telefonie", saved.isEmpty())
        assertTrue("zgłoszenie nie zostaje wysłane", sent.isEmpty())
    }

    /**
     * Pozycja ustalona przy „Spróbuj ponownie” wysyła zgłoszenie z tym samym zdjęciem, grupą „Coś innego” i pozycją;
     * po wysłaniu ekran potwierdza, że zgłoszenie trafi do weryfikacji.
     * Scenariusz: zgloszenie-szybkie.feature: Pozycja ustalona przy ponownej próbie pozwala
     *   wysłać zgłoszenie
     *
     * Wymagania: UC7, US4.1
     */
    @Test
    fun sendsAfterRetryWithPosition() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        var isFixed = false
        val positions =
            PositionSource {
                if (isFixed) {
                    flowOf(PositionFix(INSIDE, ACCURACY, 0L))
                } else {
                    flow { throw SecurityException("brak zgody") }
                }
            }
        show(atSend(photo.path).copy(group = BarrierGroup.OTHER), positions = positions)
        compose.onNodeWithText("Telefon nie ustalił", substring = true).assertIsDisplayed()
        isFixed = true
        compose.onNodeWithText("Spróbuj ponownie").performClick()
        compose.waitUntil(timeoutMillis = PREVIEW_MS) {
            compose.onAllNodes(hasText("Wyślij")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Wyślij").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = PREVIEW_MS) { sent.isNotEmpty() }
        assertEquals("wysłane przy sieci", listOf(false), sent)
        val content = saved.single()
        assertEquals("to samo zdjęcie", listOf("zdjecie-1"), content.photoIds)
        assertEquals("ta sama grupa", BarrierGroup.OTHER, content.barrierGroup)
        assertEquals("pozycja z ponownej próby", INSIDE, content.location)
        compose.runOnIdle { shown.value = ReportRoute(step = ReportStep.SENT, isSavedOffline = sent.single()) }
        compose.onNodeWithText("Sprawdzimy zdjęcie", substring = true).assertIsDisplayed()
    }

    /**
     * Bez zdjęcia albo bez grupy barier krok 3 nie ma zgłoszenia: „Wyślij” się nie pojawia i nic nie zostaje wysłane.
     * Scenariusz: zgloszenie-szybkie.feature: Zgłoszenia szybkiego nie da się wysłać bez zdjęcia albo grupy barier
     *
     * Wymagania: US4.1, US4.3
     */
    @Test
    fun refusesSendWithoutPhotoOrGroup() {
        val photo = folder.newFile("zdjecie-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val withoutPhoto = atSend(photo.path).copy(photoId = null, photoPath = null)
        val withoutGroup = atSend(photo.path).copy(group = null)
        show(withoutPhoto)
        compose.onNodeWithText("Wyślij").assertDoesNotExist()
        compose.runOnIdle { shown.value = withoutGroup }
        compose.onNodeWithText("Wyślij").assertDoesNotExist()
        assertTrue("zgłoszenie nie zapisuje się w telefonie", saved.isEmpty())
        assertTrue("zgłoszenie nie zostaje wysłane", sent.isEmpty())
    }

    /**
     * Bez zgody na lokalizację krok 1 pyta o zgodę zamiast otwierać aparat.
     * Scenariusz (częściowo): zgloszenie-szybkie.feature: Bez zgody na lokalizację aparat się nie otwiera
     *
     * Wymagania: US4.1, NFR-27
     */
    @Test
    fun asksLocationBeforeCamera() {
        show(ReportRoute(step = ReportStep.PHOTO), isLocationGranted = false)
        compose.onNodeWithText("Pozwól na lokalizację").assertIsDisplayed()
        compose.onNodeWithText("Zrób zdjęcie").assertDoesNotExist()
    }

    /**
     * Pozycja poza terenem PWr ustalona przed zdjęciem: komunikat zamiast aparatu, „Spróbuj ponownie” i powrót do mapy.
     * Scenariusz: zgloszenie-szybkie.feature: Poza terenem PWr aplikacja mówi o tym przed zdjęciem
     *
     * Wymagania: US4.9, BR-G5
     */
    @Test
    fun refusesPhotoOutsideGrounds() {
        val beyond = PositionSource { flowOf(PositionFix(BEYOND, ACCURACY, 0L)) }
        show(ReportRoute(step = ReportStep.PHOTO), positions = beyond)
        compose.onNodeWithText("Jesteś poza terenem PWr", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Zrób zdjęcie").assertDoesNotExist()
        compose.onNodeWithText("Spróbuj ponownie").assertIsDisplayed()
        compose.onNodeWithText("Wróć do mapy").performClick()
        assertEquals(1, toMap)
    }

    /** Przy „Brak pozycji” przycisk mapy otwiera ją, a „Wstecz” wraca. Wymagania: NFR-23, US4.9 */
    @Test
    fun showsMapButtonWhenNoFix() {
        openPlacePicker()
        compose.onNodeWithContentDescription("Mapa kampusu PWr", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Wstecz").performClick()
        compose.onNodeWithText("Wybierz miejsce na mapie").assertIsDisplayed()
    }

    /** Przy pozycji poza terenem PWr jest przycisk wyboru miejsca na mapie. Wymagania: NFR-23, US4.9 */
    @Test
    fun showsMapButtonOutside() {
        show(atSend("/brak/z2.jpg"), PositionSource { flowOf(PositionFix(BEYOND, ACCURACY, 0L)) })
        compose.onNodeWithText("Wybierz miejsce na mapie").assertIsDisplayed()
    }

    /**
     * Zatwierdzenie przesuniętej mapy przekazuje punkt do modelu widoku.
     * Scenariusz: zgloszenie-szybkie.feature: Bez pozycji po 10 s osoba wybiera miejsce na mapie i wysyła zgłoszenie
     * Wymagania: US4.1, NFR-23, NFR-53
     */
    @Test
    fun picksPointOnMapAndSends() {
        openPlacePicker()
        compose.onNodeWithContentDescription("Przesuń mapę w górę").performClick()
        val dirs = listOf("dół", "lewo", "prawo")
        dirs.forEach { compose.onNodeWithContentDescription("Przesuń mapę w $it").assertIsDisplayed() }
        compose.onNodeWithText("Zatwierdź miejsce").performClick()
        compose.onNodeWithText("Wyślij").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = PREVIEW_MS) { sent.isNotEmpty() }
        assertTrue("punkt na północ od A-1", saved.single().location.latitude > INSIDE.latitude)
        assertEquals("wysłane w sieci", listOf(false), sent)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w390dp-h850dp-xhdpi")
    fun drawsLightPlacePicker() {
        openPlacePicker()
        compose.onRoot().captureRoboImage()
    }

    private fun openPlacePicker() {
        show(atSend("/brak/z1.jpg").copy(group = BarrierGroup.OTHER))
        compose.onNodeWithText("Wybierz miejsce na mapie").performClick()
    }

    private fun show(
        route: ReportRoute,
        positions: PositionSource = PositionSource { flow { throw SecurityException("brak zgody") } },
        floors: BuildingFloors = BuildingFloors { null },
        isLocationGranted: Boolean = true,
    ) {
        shown.value = route
        val app = ApplicationProvider.getApplicationContext<Application>()
        if (isLocationGranted) shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val saver = ReportSaver { content, _, _ -> saved.add(content) }
        val send = quickSendModel(positions = positions, saver = saver, floors = floors)
        compose.showQuickReport(route = shown, actions = actions, send = send)
    }

    private fun atSend(path: String) =
        ReportRoute(step = ReportStep.SEND, photoId = "zdjecie-1", photoPath = path, group = BarrierGroup.TOILETS)

    private companion object {
        const val JPEG_QUALITY = 90
        const val PREVIEW_MS = 5_000L
        const val ACCURACY = 6.0
        val INSIDE = GeoPoint(longitude = 17.0605, latitude = 51.1105)
        val OUTSIDE = GeoPoint(longitude = 17.059, latitude = 51.109)
        val BEYOND = GeoPoint(longitude = 17.10, latitude = 51.20)
    }
}
