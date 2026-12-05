/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.building.BuildingFloors
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.PositionFix
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import io.github.dostepnykampus.feature.capture.photo.PhotoTranscoder
import io.github.dostepnykampus.feature.capture.report.ReportSaver
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty wzorcowe kroków V4 do galerii ekranów: motyw jasny, ciemny i czcionka 200%. Wymagania: US4.1, NFR-17 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h850dp-xhdpi")
class QuickGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun drawsPhotoStepLight() = capture(ReportRoute())

    @Test
    @Config(qualifiers = "+night")
    fun drawsPhotoStepDark() = capture(ReportRoute())

    @Test
    @Config(fontScale = 2f)
    fun drawsPhotoStepFont200() = capture(ReportRoute())

    @Test
    fun drawsWithPhotoLight() = capture(withPhoto())

    @Test
    @Config(qualifiers = "+night")
    fun drawsWithPhotoDark() = capture(withPhoto())

    @Test
    @Config(fontScale = 2f)
    fun drawsWithPhotoFont200() = capture(withPhoto())

    @Test
    fun drawsFloorLight() = capture(GROUP_ROUTE, here = true, click = "Schody i windy")

    @Test
    @Config(qualifiers = "+night")
    fun drawsFloorDark() = capture(GROUP_ROUTE, here = true, click = "Schody i windy")

    @Test
    @Config(fontScale = 2f)
    fun drawsFloorFont200() = capture(GROUP_ROUTE, here = true, click = "Schody i windy")

    @Test
    fun drawsSendLight() = capture(sendRoute(), here = true)

    @Test
    @Config(qualifiers = "+night")
    fun drawsSendDark() = capture(sendRoute(), here = true)

    @Test
    @Config(fontScale = 2f)
    fun drawsSendFont200() = capture(sendRoute(), here = true)

    @Test
    fun drawsNoPositionLight() = capture(sendRoute(), denied = true)

    @Test
    @Config(qualifiers = "+night")
    fun drawsNoPositionDark() = capture(sendRoute(), denied = true)

    @Test
    @Config(fontScale = 2f)
    fun drawsNoPositionFont200() = capture(sendRoute(), denied = true)

    @Test
    fun drawsGiveUpLight() = capture(withPhoto(), click = "Wstecz")

    @Test
    @Config(qualifiers = "+night")
    fun drawsGiveUpDark() = capture(withPhoto(), click = "Wstecz")

    @Test
    @Config(fontScale = 2f)
    fun drawsGiveUpFont200() = capture(withPhoto(), click = "Wstecz")

    @Test
    fun drawsSentLight() = capture(ReportRoute(step = ReportStep.SENT))

    @Test
    @Config(qualifiers = "+night")
    fun drawsSentDark() = capture(ReportRoute(step = ReportStep.SENT))

    @Test
    @Config(fontScale = 2f)
    fun drawsSentFont200() = capture(ReportRoute(step = ReportStep.SENT))

    @Test
    fun drawsAskLocationLight() = capture(ReportRoute(), grant = null)

    @Test
    @Config(qualifiers = "+night")
    fun drawsAskLocationDark() = capture(ReportRoute(), grant = null)

    @Test
    @Config(fontScale = 2f)
    fun drawsAskLocationFont200() = capture(ReportRoute(), grant = null)

    @Test
    fun drawsAskPreciseLight() = capture(ReportRoute(), grant = Manifest.permission.ACCESS_COARSE_LOCATION)

    @Test
    @Config(qualifiers = "+night")
    fun drawsAskPreciseDark() = capture(ReportRoute(), grant = Manifest.permission.ACCESS_COARSE_LOCATION)

    @Test
    @Config(fontScale = 2f)
    fun drawsAskPreciseFont200() = capture(ReportRoute(), grant = Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun capture(
        route: ReportRoute,
        here: Boolean = false,
        click: String? = null,
        denied: Boolean = false,
        grant: String? = Manifest.permission.ACCESS_FINE_LOCATION,
    ) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val permissions = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        shadowOf(app).denyPermissions(*permissions.toTypedArray())
        grant?.let { shadowOf(app).grantPermissions(it) }
        val positions =
            when {
                here -> PositionSource { flowOf(PositionFix(INSIDE, ACCURACY, 0L)) }
                denied -> PositionSource { flow { throw SecurityException("brak odczytu") } }
                else -> PositionSource { emptyFlow() }
            }
        val actions = QuickReportActions(onNext = {}, onSent = {}, onBack = {}, onBackToMap = {})
        val send = quickSendModel(positions = positions, saver = ReportSaver { _, _, _ -> }, floors = FLOORS)
        val models = QuickReportModels(photoTranscoder = PhotoTranscoder(), send = send)
        compose.setContent {
            DostepnyKampusTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides DeniedResultOwner()) {
                    QuickReportScreen(route = route, actions = actions, models = models)
                }
            }
        }
        click?.let { compose.onNodeWithText(it).performSemanticsAction(SemanticsActions.OnClick) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun withPhoto() = ReportRoute(step = ReportStep.PHOTO, photoId = "zdjecie-1", photoPath = photo())

    private fun sendRoute() =
        ReportRoute(
            step = ReportStep.SEND,
            photoId = "zdjecie-1",
            photoPath = photo(),
            group = BarrierGroup.VERTICAL_CIRCULATION,
            floorNumber = 2,
            floorLabel = "2 piętro",
            isFloorAsked = true,
        )

    private fun photo(): String {
        val file = folder.newFile()
        val bitmap = Bitmap.createBitmap(PHOTO_WIDTH, PHOTO_HEIGHT, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply { color = Color.rgb(PHOTO_GREY, PHOTO_GREY, PHOTO_GREY) }
        Canvas(bitmap).drawRect(0f, 0f, PHOTO_WIDTH.toFloat(), PHOTO_HEIGHT.toFloat(), paint)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        return file.path
    }

    private companion object {
        const val PHOTO_WIDTH = 640
        const val PHOTO_HEIGHT = 480
        const val PHOTO_GREY = 150
        const val JPEG_QUALITY = 90
        const val ACCURACY = 6.0
        const val SETTLE_MS = 2_000L
        val INSIDE = GeoPoint(longitude = 17.0605, latitude = 51.1105)
        val FLOORS =
            BuildingFloors {
                val labels = listOf("Piwnica", "Parter", "1 piętro", "2 piętro", "3 piętro")
                FloorList(source = "PWr", floors = labels.mapIndexed { i, label -> Floor("A-1/p$i", label, i) })
            }
        val GROUP_ROUTE = ReportRoute(step = ReportStep.GROUP, photoId = "zdjecie-1", photoPath = "/zdjecie-1.jpg")
    }
}
