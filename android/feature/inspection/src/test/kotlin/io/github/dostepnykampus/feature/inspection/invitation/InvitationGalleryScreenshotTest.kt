/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.invitation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.StaffRole
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty K2 do galerii ekranów: motyw jasny, ciemny i czcionka 200%. Wymagania: US12.1, US12.2, NFR-17 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class InvitationGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsIdleLight() = draw(InvitationUiState())

    @Test
    @Config(qualifiers = "+night")
    fun drawsIdleDark() = draw(InvitationUiState())

    @Test
    fun drawsIdleFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(InvitationUiState())
    }

    @Test
    fun drawsSentLight() = draw(InvitationUiState(stage = InvitationStage.SENT))

    @Test
    @Config(qualifiers = "+night")
    fun drawsSentDark() = draw(InvitationUiState(stage = InvitationStage.SENT))

    @Test
    fun drawsSentFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(InvitationUiState(stage = InvitationStage.SENT))
    }

    @Test
    fun drawsRoleAddedLight() = draw(ADDED)

    @Test
    @Config(qualifiers = "+night")
    fun drawsRoleAddedDark() = draw(ADDED)

    @Test
    fun drawsRoleAddedFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ADDED)
    }

    @Test
    fun drawsProblemsLight() = draw(PROBLEMS)

    @Test
    @Config(qualifiers = "+night")
    fun drawsProblemsDark() = draw(PROBLEMS)

    @Test
    fun drawsProblemsFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(PROBLEMS)
    }

    private fun draw(state: InvitationUiState) {
        compose.setContent {
            DostepnyKampusTheme {
                InvitationContent(
                    state = state,
                    onBack = {},
                    onLeave = {},
                    onEdit = {},
                    onChoose = {},
                    onSend = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        val ADDED = InvitationUiState(stage = InvitationStage.ROLE_ADDED, addedRole = StaffRole.VERIFIER)
        val PROBLEMS =
            InvitationUiState(
                email = "anna.nowak.pwr.edu.pl",
                problems = setOf(InvitationProblem.EMAIL, InvitationProblem.ROLE),
            )
    }
}
