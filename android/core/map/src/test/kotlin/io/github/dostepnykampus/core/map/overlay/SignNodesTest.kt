/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Węzły znaków mapy dla TalkBack, wspólne dla map V1 i R1. Wymagania: NFR-18 */
@RunWith(RobolectricTestRunner::class)
class SignNodesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val names =
        SignNames(
            nodes =
                listOf(
                    SignNode(id = "a", text = "Blokada: schody przy wejściu, budynek A-1"),
                    SignNode(id = "b", text = "Utrudnienie: krawężnik, poza budynkiem"),
                ),
        )

    /** Każdy znak ma węzeł ze swoją nazwą. Wymagania: NFR-18 */
    @Test
    fun namesEachSign() {
        compose.setContent { SignNodes(names = names) }

        names.nodes.forEach { compose.onNodeWithContentDescription(it.text).assertExists() }
    }

    /** Czynność węzła podaje identyfikator znaku, jak dotknięcie znaku na mapie. Wymagania: NFR-18, NFR-19 */
    @Test
    fun opensTheSign() {
        val opened = mutableListOf<String>()
        compose.setContent { SignNodes(names = names, onOpen = { opened += it }) }

        compose
            .onNodeWithContentDescription("Utrudnienie: krawężnik, poza budynkiem")
            .performSemanticsAction(SemanticsActions.OnClick)

        assertEquals("Węzeł podaje identyfikator swojego znaku", listOf("b"), opened)
    }
}
