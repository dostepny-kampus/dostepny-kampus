/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.photo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Zasłony na zdjęciu: dotknięcie stawia albo zaznacza, rozmiar w granicach, usunięcie i położenie słowami.
 *
 * Wymagania: BR-15, NFR-18, NFR-53
 */
class CoversTest {
    @Test
    fun tapPlacesFixedSizeCover() {
        val placed = Covers().tap(x = 0.3f, y = 0.4f)
        assertEquals(listOf(Cover(x = 0.3f, y = 0.4f, size = Cover.START)), placed.items, "prostokąt stałej wielkości")
        assertEquals(0, placed.selected, "nowa zasłona zaznaczona")
    }

    @Test
    fun addsSelectedCoverAtCenter() {
        val covers = Covers().addAtCenter().addAtCenter()
        val centered = Cover(x = 0.5f, y = 0.5f, size = Cover.START)
        assertEquals(listOf(centered, centered), covers.items, "dwie zasłony na środku")
        assertEquals(1, covers.selected, "zaznaczona nowa zasłona")
    }

    @Test
    fun movesSelectedCoverByStep() {
        val covers = Covers().tap(x = 0.2f, y = 0.2f).addAtCenter()
        val expected = listOf(0.5f to 0.45f, 0.45f to 0.5f, 0.55f to 0.5f, 0.5f to 0.55f)
        CoverDirection.entries.zip(expected).forEach { (direction, point) ->
            val moved = covers.move(direction)
            assertEquals(covers.items.first(), moved.items.first(), "pierwsza zasłona pozostaje na miejscu")
            assertEquals(point, moved.items.last().let { it.x to it.y }, direction.name)
            assertEquals(1, moved.selected, "zaznaczenie bez zmian")
        }
    }

    @Test
    fun stopsEntireCoverAtPhotoEdges() {
        val covers = Covers().addAtCenter()
        val expected = listOf(0.5f to 0.1f, 0.1f to 0.5f, 0.9f to 0.5f, 0.5f to 0.9f)
        CoverDirection.entries.zip(expected).forEach { (direction, point) ->
            val cover =
                generateSequence(covers) { it.move(direction) }
                    .take(STEPS)
                    .last()
                    .items
                    .single()
            assertEquals(point, cover.x to cover.y, direction.name)
        }
        assertEquals(Covers(), Covers().move(CoverDirection.UP), "brak zaznaczenia")
    }

    @Test
    fun tapOnCoverSelectsIt() {
        val two = Covers().tap(x = 0.2f, y = 0.2f).tap(x = 0.8f, y = 0.8f)
        val selected = two.tap(x = 0.25f, y = 0.15f)
        assertEquals(2, selected.items.size, "dotknięcie zasłony nie stawia nowej")
        assertEquals(0, selected.selected, "zaznaczona pierwsza")
    }

    @Test
    fun resizesWithinLimits() {
        val one = Covers().tap(x = 0.5f, y = 0.5f)
        val bigger = one.bigger().items.single()
        assertEquals(Cover.START + Cover.STEP, bigger.size, 0.0001f, "większy o krok")
        val smallest = generateSequence(one) { it.smaller() }.take(STEPS).last()
        assertEquals(Cover.MIN, smallest.items.single().size, 0.0001f, "nie mniejszy niż najmniejszy")
        val largest = generateSequence(one) { it.bigger() }.take(STEPS).last()
        assertEquals(Cover.MAX, largest.items.single().size, 0.0001f, "nie większy niż największy")
    }

    @Test
    fun removesSelected() {
        val two = Covers().tap(x = 0.2f, y = 0.2f).tap(x = 0.8f, y = 0.8f)
        val left = two.remove()
        assertEquals(listOf(Cover(x = 0.2f, y = 0.2f, size = Cover.START)), left.items, "usunięta zaznaczona")
        assertNull(left.selected, "bez zaznaczenia po usunięciu")
        assertEquals(left, left.bigger(), "bez zaznaczenia przyciski nic nie zmieniają")
    }

    @Test
    fun namesPlaceInWords() {
        assertEquals(CoverPlace.TOP_LEFT, Cover(x = 0.1f, y = 0.1f, size = Cover.START).place(), "u góry po lewej")
        assertEquals(CoverPlace.CENTER, Cover(x = 0.5f, y = 0.5f, size = Cover.START).place(), "pośrodku")
        val corner = Cover(x = 0.9f, y = 0.8f, size = Cover.START)
        assertEquals(CoverPlace.BOTTOM_RIGHT, corner.place(), "na dole po prawej")
    }

    private companion object {
        const val STEPS = 20
    }
}
