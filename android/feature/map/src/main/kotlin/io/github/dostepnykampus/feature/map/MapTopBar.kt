/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.feature.map.camera.MapMotion
import kotlin.math.roundToInt

private const val BAR_SLIDE_MILLIS = 300
private val BarSlide =
    tween<Float>(durationMillis = BAR_SLIDE_MILLIS, easing = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f))

/**
 * Część wysokości górnego paska V1 schowana nad górną krawędzią ekranu: pasek odjeżdża w górę, gdy arkusz V2
 * albo karta sali zasłania mapę ([isCovered]), w czasie i po krzywej ruchu mapy z [motion], i wraca z góry
 * po zamknięciu arkusza albo karty. Bez ruchu mapy pasek rusza się w czasie `medium2` po krzywej standardowej Material.
 *
 * Wymagania: NFR-56, US2.8
 */
@Composable
internal fun rememberTopBarExit(isCovered: Boolean, motion: MapMotion?): Animatable<Float, AnimationVector1D> {
    val hidden = remember { Animatable(if (isCovered) 1f else 0f) }
    val after = remember(isCovered) { motion?.moves ?: 0 }
    LaunchedEffect(isCovered) {
        val target = if (isCovered) 1f else 0f
        if (isCovered && motion != null) {
            motion.slide(value = hidden, target = target, after = after, fallback = BarSlide)
        } else {
            hidden.animateTo(targetValue = target, animationSpec = BarSlide)
        }
    }
    return hidden
}

/**
 * Pasek widać bez arkusza V2, a nad arkuszem do odjazdu w całości, także w czasie czekania na ruch mapy; nad listą
 * budynków znika od razu. Pod arkuszem na cały ekran ([isUnderFullSheet]) paska nie ma. Zmiana pozycji paska
 * przelicza wynik tylko przy zmianie widoczności.
 */
@Composable
internal fun Animatable<Float, AnimationVector1D>.isBarShown(
    isCovered: Boolean,
    isList: Boolean,
    isUnderFullSheet: Boolean = false,
): Boolean {
    val isOnScreen by remember(this) { derivedStateOf { value < 1f } }
    return !isUnderFullSheet && (!isCovered || (isOnScreen && !isList))
}

/**
 * Mapę zasłania arkusz V2 od dołu ([sheet]), karta V2 z boku ([isSideCard]) albo, przy zwykłej czcionce, karta sali
 * pod mapą ([isRoomOpen]); wtedy górny pasek V1 odjeżdża w górę, a mapa sięga górnej krawędzi. Przy dużej czcionce
 * karta sali stoi na cały ekran.
 *
 * Wymagania: US18.1, US18.2, NFR-53, N9
 */
@Composable
@ReadOnlyComposable
internal fun isMapCovered(sheet: PaddingValues, isRoomOpen: Boolean, isSideCard: Boolean = false): Boolean =
    sheet.calculateBottomPadding() > 0.dp || isSideCard || (isRoomOpen && !currentLayoutFit().isLargeText)

/** Góra mapy zasłonięta paskiem wysokim na [bar] px; `null`, gdy mapa zasłonięta ([isCovered]) i pasek odjechał. */
@Composable
@ReadOnlyComposable
internal fun mapTop(isCovered: Boolean, bar: Int): Dp? =
    if (isCovered) null else with(LocalDensity.current) { bar.toDp() }

/**
 * Góra mapy zasłonięta paskiem wysokim na [bar] px dla kamery: 0, gdy mapa zasłonięta ([isCovered]) i pasek odjechał;
 * `null`, dopóki pasek nad mapą nie ma zmierzonej wysokości, bo bez niej kamera nie zna środka części odkrytej.
 */
@Composable
@ReadOnlyComposable
internal fun cameraTop(isCovered: Boolean, bar: Int): Dp? =
    if (!isCovered && bar == 0) null else mapTop(isCovered = isCovered, bar = bar) ?: 0.dp

/**
 * Miejsce nagłówka V1 nad mapą: odjazd [exit] w górę przy zasłoniętej mapie, zmierzona wysokość całej góry z wynikami
 * i samego paska wyszukiwania w pikselach oraz teren w nagłówku ([isAreaInHeader]). Przyciski mapy liczą się od całej
 * góry, a kamera od paska.
 *
 * Wymagania: NFR-56, US2.8, US18.1
 */
@Stable
internal class MapHeaderPlace(val exit: Animatable<Float, AnimationVector1D>) {
    private var area by mutableIntStateOf(0)
    private var bar by mutableIntStateOf(0)

    /** Przycisk terenu stoi w nagłówku, a nie na mapie. */
    var isAreaInHeader by mutableStateOf(false)

    /** Zapisuje zmierzoną wysokość całej góry V1 z wynikami [height] w pikselach. */
    fun measureArea(height: Int) {
        area = height
    }

    /** Zapisuje zmierzoną wysokość paska wyszukiwania [height] w pikselach. */
    fun measureBar(height: Int) {
        bar = height
    }

    /** Góra mapy pod nagłówkiem dla przycisków mapy, jak [mapTop]; `null` przy zasłoniętej mapie ([isCovered]). */
    @Composable
    @ReadOnlyComposable
    fun topForPanels(isCovered: Boolean): Dp? = mapTop(isCovered = isCovered, bar = area)

    /** Góra mapy pod nagłówkiem dla kamery, jak [cameraTop]; `null` do zmierzenia paska. */
    @Composable
    @ReadOnlyComposable
    fun topForCamera(isCovered: Boolean): Dp? = cameraTop(isCovered = isCovered, bar = bar)
}

/** Miejsce nagłówka V1 odjeżdżającego przy zasłoniętej mapie ([isCovered]) w czasie ruchu mapy z [motion]. */
@Composable
internal fun rememberMapHeaderPlace(isCovered: Boolean, motion: MapMotion?): MapHeaderPlace {
    val exit = rememberTopBarExit(isCovered = isCovered, motion = motion)
    return remember(exit) { MapHeaderPlace(exit) }
}

/** Przesuwa element w górę o część [hidden] jego wysokości; odczyt w fazie układu, bez ponownej kompozycji. */
internal fun Modifier.slideUp(hidden: Animatable<Float, AnimationVector1D>): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(width = placeable.width, height = placeable.height) {
            placeable.place(x = 0, y = -(hidden.value * placeable.height).roundToInt())
        }
    }

/**
 * Miejsce góry V1: przy liście ([isList]) cała wysokość ekranu, która przyjmuje każde dotknięcie, więc mapa pod
 * listą go nie dostaje; pasek odjeżdża w górę razem z odjazdem nagłówka [header], który dostaje też wysokość całej
 * góry z wynikami.
 *
 * Wymagania: US1.1, US18.1
 */
internal fun Modifier.searchBarArea(isList: Boolean, header: MapHeaderPlace): Modifier =
    then(if (isList) Modifier.fillMaxSize().pointerInput(Unit) {} else Modifier)
        .slideUp(header.exit)
        .onSizeChanged { header.measureArea(it.height) }
