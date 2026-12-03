/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.maplibre.android.maps.MapView

private const val COVER_LIMIT_MILLIS = 700L
private const val FULL_FRAMES_TO_UNCOVER = 2

/**
 * Zasłona mapy po zmianie jej rozmiaru, np. po obrocie. Widok mapy skaluje ostatnią klatkę do nowego rozmiaru, więc
 * do pełnej klatki w nowym rozmiarze mapa zakryta jest tłem. Pierwsza pełna klatka trafia jeszcze do starego bufora
 * widoku, więc mapę odsłania dopiero druga. Pierwszy pomiar przy starcie nie zakrywa: start ma własne przenikanie
 * podkładu.
 *
 * Wymagania: N7, NFR-22
 */
internal class ResizeCover {
    private var size: IntSize? = null
    private var fullFrames = 0

    /** Czy mapa jest teraz zakryta. */
    var isCovered: Boolean by mutableStateOf(false)
        private set

    /** Nowy rozmiar mapy [next]; inny niż poprzedni zakrywa mapę. */
    fun resized(next: IntSize) {
        val last = size
        size = next
        if (last != null && last != next) {
            isCovered = true
            fullFrames = 0
        }
    }

    /** Klatka mapy narysowana w rozmiarze widoku [viewSize]; druga pełna ([isFull]) w nowym rozmiarze odsłania mapę. */
    fun frame(isFull: Boolean, viewSize: IntSize) {
        if (!isCovered || !isFull || viewSize != size) return
        fullFrames += 1
        if (fullFrames >= FULL_FRAMES_TO_UNCOVER) isCovered = false
    }

    /** Minął limit czasu zasłony: bez pełnej klatki, np. bez sieci, mapa i tak się odsłania. */
    fun timeOut() {
        isCovered = false
    }
}

/**
 * Tło [color] nad mapą, gdy [cover] ją zakrywa. Pojawia się od razu, a znika przenikaniem w czasie [fadeMillis],
 * najpóźniej po 700 ms od zakrycia. Wymagania: N7, NFR-22, NFR-54
 */
@Composable
internal fun BoxScope.ResizeCoverLayer(cover: ResizeCover, color: Color, fadeMillis: Int) {
    val isCovered = cover.isCovered
    LaunchedEffect(isCovered) {
        if (isCovered) {
            delay(COVER_LIMIT_MILLIS)
            cover.timeOut()
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (isCovered) 1f else 0f,
        animationSpec = if (isCovered) tween(durationMillis = 0) else tween(durationMillis = fadeMillis),
        label = "zasłona mapy",
    )
    if (alpha > 0f) Box(Modifier.matchParentSize().alpha(alpha).background(color))
}

/**
 * Widok mapy [mapView] z zasłoną w barwie [color] po zmianie rozmiaru; zasłona znika przenikaniem w czasie
 * [fadeMillis]. Wymagania: N7, NFR-22, NFR-54
 */
@Composable
internal fun CoveredMapView(mapView: MapView, color: Color, fadeMillis: Int, modifier: Modifier = Modifier) {
    val cover = remember { ResizeCover() }
    DisposableEffect(mapView) {
        val listener =
            MapView.OnDidFinishRenderingFrameListener { isFull, _, _ ->
                cover.frame(isFull = isFull, viewSize = IntSize(width = mapView.width, height = mapView.height))
            }
        mapView.addOnDidFinishRenderingFrameListener(listener)
        onDispose { mapView.removeOnDidFinishRenderingFrameListener(listener) }
    }
    Box(modifier.onSizeChanged(cover::resized)) {
        AndroidView(factory = { mapView }, modifier = Modifier.matchParentSize())
        ResizeCoverLayer(cover = cover, color = color, fadeMillis = fadeMillis)
    }
}
