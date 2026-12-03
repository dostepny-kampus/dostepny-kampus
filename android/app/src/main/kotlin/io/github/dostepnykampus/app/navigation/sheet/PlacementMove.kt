/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/** Znacznik testowy obrazu karty z boku, która wyjeżdża w prawo po zmianie miejsca na dół. */
internal const val CLOSING_SIDE_TAG = "wyjezdzajaca_karta_z_boku"

private const val STEP_MILLIS = 150
private const val STEPS = 2f
private val StepEasing = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f)

/**
 * Ruch karty V2 przy zmianie miejsca między dołem a bokiem, np. po obrocie: stara karta wychodzi ze swojego miejsca
 * (w dół albo w prawo), potem nowa wchodzi w nowym, każdy ruch po 150 ms wzdłuż jednej osi. Postęp 0–2 animuje
 * Compose, więc wyłączone animacje systemu kończą ruch od razu. Ruch zaczyna się w klatce zmiany miejsca ([turns]),
 * zanim ruszy animacja.
 *
 * Wymagania: N7, NFR-22, NFR-54
 */
internal class PlacementMove {
    private var isLastSide: Boolean? = null
    private var isStarting by mutableStateOf(false)

    /** Numer ostatniej zmiany miejsca; każda nowa uruchamia ruch. */
    var turn: Int by mutableIntStateOf(0)
        private set
    private val progress = Animatable(STEPS)

    /** Czy ruch idzie na bok; inaczej na dół. */
    var isToSide: Boolean by mutableStateOf(false)
        private set

    /** Wysokość karty od dołu w px przed ruchem na bok. */
    var bottomHeight: Int = 0

    /** Szerokość karty z boku w px przed ruchem na dół. */
    var sideWidth: Int = 0

    /** Otwarta karta ([isShown]) zmienia teraz miejsce na bok ([isSide]) albo na dół. */
    fun turns(isSide: Boolean, isShown: Boolean): Boolean = isShown && isLastSide != null && isLastSide != isSide

    /** Czy stara karta jeszcze wychodzi albo nowa wchodzi. */
    fun isMoving(turning: Boolean): Boolean = turning || isStarting || progress.value < STEPS

    /** Zapisuje po kompozycji miejsce otwartej karty; zmiana miejsca zaczyna ruch w tej samej klatce. */
    fun mark(isSide: Boolean, isShown: Boolean) {
        if (turns(isSide = isSide, isShown = isShown)) {
            isStarting = true
            isToSide = isSide
            turn += 1
        }
        isLastSide = isSide.takeIf { isShown }
    }

    /** Część starej karty schowana za krawędzią: od 0 do 1 w pierwszym kroku. */
    fun leaving(turning: Boolean): Float = if (turning || isStarting) 0f else stepPart(progress.value)

    /** Część nowej karty schowana za krawędzią: 1 do końca pierwszego kroku, potem do 0. */
    fun entering(turning: Boolean): Float = if (turning || isStarting) 1f else 1f - stepPart(progress.value - 1f)

    private fun stepPart(value: Float): Float =
        StepEasing.transform(value.coerceIn(minimumValue = 0f, maximumValue = 1f))

    suspend fun run() {
        if (!isStarting) return
        progress.snapTo(0f)
        isStarting = false
        progress.animateTo(STEPS, tween(durationMillis = STEP_MILLIS * 2, easing = LinearEasing))
    }
}

/** Ruch karty przy zmianie miejsca otwartej karty ([isShown]) na bok ([isSide]) albo na dół. */
@Composable
internal fun rememberPlacementMove(isSide: Boolean, isShown: Boolean): PlacementMove {
    val move = remember { PlacementMove() }
    SideEffect { move.mark(isSide = isSide, isShown = isShown) }
    LaunchedEffect(move.turn) { move.run() }
    return move
}

/**
 * Obraz [picture] karty od dołu o wysokości [PlacementMove.bottomHeight], na środku szerokości okna, zjeżdżający w dół
 * w części [part].
 */
@Composable
internal fun LeavingBottomCard(
    move: PlacementMove,
    picture: GraphicsLayer,
    part: () -> Float,
    modifier: Modifier = Modifier,
) {
    val height = with(LocalDensity.current) { move.bottomHeight.toDp() }
    Box(
        modifier =
            modifier
                .offset { IntOffset(x = 0, y = (part() * move.bottomHeight).roundToInt()) }
                .fillMaxWidth()
                .height(height)
                .testTag(CLOSING_SHEET_TAG)
                .semantics { hideFromAccessibility() }
                .drawWithContent { translate(left = (size.width - picture.size.width) / 2f) { drawLayer(picture) } },
    )
}

/** Obraz [picture] karty z boku o szerokości [PlacementMove.sideWidth], wyjeżdżający w prawo w części [part]. */
@Composable
internal fun LeavingSideCard(
    move: PlacementMove,
    picture: GraphicsLayer,
    part: () -> Float,
    modifier: Modifier = Modifier,
) {
    val width = with(LocalDensity.current) { move.sideWidth.toDp() }
    Box(
        modifier =
            modifier
                .offset { IntOffset(x = (part() * move.sideWidth).roundToInt(), y = 0) }
                .fillMaxHeight()
                .width(width)
                .testTag(CLOSING_SIDE_TAG)
                .semantics { hideFromAccessibility() }
                .drawWithContent { drawLayer(picture) },
    )
}

/**
 * Karta z boku [content], która po zmianie miejsca z dołu czeka za prawą krawędzią w części [hidden] i wjeżdża.
 * Ostatni obraz karty trafia do [picture] na jej wyjazd przy zmianie miejsca na dół.
 */
@Composable
internal fun MovingSideCard(
    move: PlacementMove,
    picture: GraphicsLayer,
    hidden: () -> Float,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .onSizeChanged { move.sideWidth = it.width }
                .graphicsLayer { translationX = hidden() * size.width }
                .drawWithContent {
                    val card = this
                    picture.record { card.drawContent() }
                    drawLayer(picture)
                },
    ) { content() }
}
