/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Zaokraglenia
import io.github.dostepnykampus.core.designsystem.layout.HeaderedPane
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.core.designsystem.layout.readableWidth

/**
 * Arkusz nad mapą V1 z treścią [content] w przewijanej kolumnie, więc przy dużej czcionce treść się mieści. Od dołu
 * ma zaokrąglone rogi i cień, z boku stoi przy prawej krawędzi na całą wysokość miejsca, z zaokrąglonymi rogami od
 * strony mapy, a na cały ekran nie ma zaokrągleń ani cienia.
 *
 * Wymagania: NFR-20, NFR-22, NFR-53
 *
 * @param modifier położenie i najwyższa wysokość arkusza na mapie
 * @param placement od dołu, z boku albo na cały ekran, z treścią poza paskami systemu
 * @param header nagłówek nad przewijaną treścią, który się z nią nie przewija, a w niskim oknie chowa się jak w
 *  [HeaderedPane]; `null` bez takiego nagłówka
 * @param content treść arkusza
 */
@Composable
internal fun MapSheet(
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
    header: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier =
            when (placement) {
                SheetPlacement.Bottom -> modifier.fillMaxWidth()
                SheetPlacement.Side -> modifier.fillMaxHeight().width(SideSheetWidth)
                SheetPlacement.Full -> modifier.fillMaxSize()
            },
        shape =
            when (placement) {
                SheetPlacement.Bottom -> RoundedCornerShape(Zaokraglenia.duze)
                SheetPlacement.Side -> SideSheetShape
                SheetPlacement.Full -> RectangleShape
            },
        shadowElevation = if (placement == SheetPlacement.Full) 0.dp else Odstepy.s,
    ) {
        HeaderedPane(
            header = {
                header?.let { Box(Modifier.padding(start = Odstepy.m, top = Odstepy.m, end = Odstepy.m)) { it() } }
            },
            modifier =
                when (placement) {
                    SheetPlacement.Bottom -> Modifier.readableWidth()
                    SheetPlacement.Side -> Modifier.windowInsetsPadding(SideSheetInsets)
                    SheetPlacement.Full -> Modifier.readableWidth().safeDrawingPadding()
                },
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(Odstepy.m),
                verticalArrangement = Arrangement.spacedBy(Odstepy.s),
                content = content,
            )
        }
    }
}

/**
 * Karta [content] z zewnątrz w miejscu arkusza z boku mapy: kształt i cień co [MapSheet] z boku, wysokość mapy
 * i szerokość z [modifier]; tło od górnej krawędzi okna, treść pod paskiem stanu; bez przewijania, które karta
 * ma własne.
 *
 * Wymagania: NFR-51, NFR-22, N2
 */
@Composable
internal fun SideCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = SideSheetShape,
        shadowElevation = Odstepy.s,
    ) {
        Box(Modifier.windowInsetsPadding(SideCardInsets)) { content() }
    }
}

/**
 * Karta [content] z zewnątrz na cały ekran zamiast mapy, jak [MapSheet] na cały ekran: bez zaokrągleń i cienia,
 * w kolumnie czytania, z treścią poza paskami systemu i bez przewijania, które karta ma własne.
 *
 * Wymagania: NFR-20, NFR-22, NFR-51
 */
@Composable
internal fun FullCard(content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.readableWidth().safeDrawingPadding()) { content() }
    }
}

private val SideSheetShape = RoundedCornerShape(topStart = Zaokraglenia.duze, bottomStart = Zaokraglenia.duze)

private val SideSheetInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)

/** Odstępy karty z boku: przy niej nie ma nagłówka V1, więc treść zaczyna się też pod paskiem stanu. */
private val SideCardInsets: WindowInsets
    @Composable get() =
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom)
