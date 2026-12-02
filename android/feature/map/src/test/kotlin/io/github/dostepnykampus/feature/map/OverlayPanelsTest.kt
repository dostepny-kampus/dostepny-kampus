/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Widoczność paneli, przycisków i kolumny pięter na nakładce mapy V1. Wymagania: NFR-53, US1.7, US16.1 */
class OverlayPanelsTest {
    /** Wiersz: V1 z arkuszem zasłaniającym dół mapy; panel się nie otwiera, przełącznika terenu nie ma. */
    @Test
    fun closesPanelsUnderSheet() {
        val panels = panels(open = MapPanelKind.Area, cover = 120)

        assertNull(panels.open, "panel pod arkuszem")
        assertFalse(panels.hasAreaSwitch, "przełącznik terenu pod arkuszem")
        assertTrue(panels.isUnderSheet, "podpis pod arkuszem")
    }

    /** Wiersz: V1, otwarty panel terenu przy przycisku chowa kolumnę pięter i przyciski mapy. */
    @Test
    fun hidesFloorsWithAreaPanel() {
        val panels = panels(open = MapPanelKind.Area)

        assertEquals(MapPanelKind.Area, panels.inline, "panel w nakładce")
        assertFalse(panels.hasFloors, "kolumna pięter przy panelu terenu")
        assertFalse(panels.hasMapControls(hasControls = true), "przyciski mapy przy panelu")
        assertTrue(panels.hasAreaSwitch, "przełącznik terenu przy jego panelu")
    }

    /** Wiersz: V1, legenda „ⓘ” w nakładce chowa przełącznik terenu, a kolumna pięter zostaje. */
    @Test
    fun keepsFloorsWithInfoPanel() {
        val panels = panels(open = MapPanelKind.Info)

        assertTrue(panels.hasFloors, "kolumna pięter przy legendzie")
        assertFalse(panels.hasAreaSwitch, "przełącznik terenu przy legendzie")
    }

    /** Wiersz: V1 w oknie z panelem z boku; panel nie stoi w nakładce, przyciski mapy zostają. */
    @Test
    fun keepsControlsWithSidePanel() {
        val panels = panels(open = MapPanelKind.Area, placement = SheetPlacement.Side)

        assertEquals(MapPanelKind.Area, panels.open, "otwarty panel")
        assertNull(panels.inline, "panel z boku poza nakładką")
        assertTrue(panels.hasMapControls(hasControls = true), "przyciski mapy przy panelu z boku")
    }

    private fun panels(
        open: MapPanelKind?,
        cover: Int = 0,
        placement: SheetPlacement = SheetPlacement.Bottom,
    ): OverlayPanels =
        OverlayPanels(
            link = PanelLink(open = open, onChange = {}, placement = placement),
            hasPanels = true,
            controlsCover = cover.dp,
        )
}
