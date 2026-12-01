/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.app.UiAutomation
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.dostepnykampus.core.testing.inCatalog
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Węzły dostępności mapy nad małą kartą budynku. Wymagania: US1.4, NFR-18, NFR-56 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CompactCardAccessibilityDeviceTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun exposesControlsAndAreaNoticeAboveCompactCard() {
        val help = hasText("Pomiń instrukcję")
        val search = hasSetTextAction()
        compose.waitUntil(MAP_READY_TIMEOUT_MS) { compose.nodeExists(help) || compose.nodeExists(search) }
        if (compose.nodeExists(help)) compose.onNode(help).performClick()
        compose.awaitReadyMap()
        compose.onNode(search).performTextInput("T-16")
        val building = inCatalog("T-16")
        compose.waitUntil(MAP_READY_TIMEOUT_MS) { compose.nodeExists(building) }
        compose.onAllNodes(building).onFirst().performClick()

        val automation =
            InstrumentationRegistry
                .getInstrumentation()
                .getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val notice = "Pokazuję teren: Wittigowo"
        compose.waitUntil(MAP_READY_TIMEOUT_MS) { automation.rootInActiveWindow?.findVisible(notice) != null }
        val root = checkNotNull(automation.rootInActiveWindow)
        val card = checkNotNull(root.findVisible("Budynek T-16")) { "Brak nagłówka małej karty w drzewie dostępności" }
        val cardTop = card.screenBounds().top
        val labels = listOf("Powiększ", "Pomniejsz", "Przesuń mapę w górę", notice)
        labels.forEach { label ->
            val node = checkNotNull(root.findVisible(label)) { "Brak węzła dostępności: $label" }
            assertTrue("Węzeł $label ma być nad małą kartą", node.screenBounds().bottom <= cardTop)
        }
    }

    private fun AccessibilityNodeInfo.findVisible(label: String): AccessibilityNodeInfo? {
        val matches = text?.startsWith(label) == true || contentDescription?.startsWith(label) == true
        if (isVisibleToUser && matches) return this
        return (0 until childCount).firstNotNullOfOrNull { getChild(it)?.findVisible(label) }
    }

    private fun AccessibilityNodeInfo.screenBounds(): Rect = Rect().also(::getBoundsInScreen)
}
