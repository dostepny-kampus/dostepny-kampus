/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.search

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapFrame
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.MapSelection

/**
 * Fokus pola „Szukaj” widziany przez mapę: [isActive], gdy pole ma fokus, czyli klawiaturę albo wyniki pod polem.
 * [release] zdejmuje fokus przez [manager].
 *
 * Wymagania: US3.1, NFR-17
 */
@Stable
internal class SearchFocus(private val manager: FocusManager) {
    /** Czy pole „Szukaj” ma teraz fokus. */
    var isActive by mutableStateOf(false)
        private set

    /** Zapisuje, czy pole ma fokus ([isFocused]). */
    fun onField(isFocused: Boolean) {
        isActive = isFocused
    }

    /** Zdejmuje fokus z pola, więc klawiatura i wyniki się chowają. */
    fun release() = manager.clearFocus(force = true)
}

/** [SearchFocus] ekranu z bieżącym zarządcą fokusu. Wymagania: US3.1 */
@Composable
internal fun rememberSearchFocus(): SearchFocus {
    val manager = LocalFocusManager.current
    return remember(manager) { SearchFocus(manager) }
}

/**
 * Czynność, która chowa wyniki ([onHide]), zdejmuje fokus z pola „Szukaj” i chowa klawiaturę ekranową.
 *
 * Wymagania: US3.1, NFR-17
 */
@Composable
@ReadOnlyComposable
internal fun searchRelease(onHide: () -> Unit): () -> Unit {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return {
        onHide()
        focus.clearFocus(force = true)
        keyboard?.hide()
    }
}

/**
 * Każde dotknięcie tego elementu albo jego zawartości zdejmuje fokus z pola [search], gdy zawartość już je
 * obsłużyła; przyciski i arkusze w zawartości działają od pierwszego dotknięcia.
 *
 * Wymagania: US3.1, NFR-17
 */
internal fun Modifier.releasesSearchOnTouch(search: SearchFocus): Modifier =
    pointerInput(search) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            search.release()
        }
    }

/** Tylko dotknięcie wolnego miejsca listy zdejmuje fokus z pola [search]. Wymagania: US3.1, NFR-17 */
internal fun Modifier.releasesSearchOnBlankTap(search: SearchFocus?): Modifier =
    if (search == null) {
        this
    } else {
        pointerInput(search) {
            awaitEachGesture {
                val down = awaitFirstDown(pass = PointerEventPass.Final)
                if (search.isActive && isBlankTap(down)) search.release()
            }
        }
    }

private suspend fun AwaitPointerEventScope.isBlankTap(down: PointerInputChange): Boolean {
    val slop = viewConfiguration.touchSlop
    var change: PointerInputChange? = down
    while (change?.pressed == true) {
        change =
            awaitPointerEvent(PointerEventPass.Final)
                .changes
                .singleOrNull()
                ?.takeUnless { it.isConsumed || (it.position - down.position).getDistance() > slop }
    }
    return change != null
}

/**
 * Ten widok mapy, w którym dotknięcie bez ruchu przy fokusie pola [search] tylko zdejmuje fokus: nie zaznacza
 * budynku ani znaku. Gest z ruchem przesuwa mapę jak zwykle, a bez fokusu pola dotknięcia przechodzą bez zmian.
 *
 * Wymagania: US3.1, NFR-17
 */
internal fun CampusMapView.closingSearchFirst(search: SearchFocus): CampusMapView =
    SearchClosingMapView(view = this, search = search)

/** Widok [view] z dotknięciem zamykającym najpierw pole [search]; pozostałe cechy ma od [view]. Wymagania: US3.1 */
private class SearchClosingMapView(private val view: CampusMapView, private val search: SearchFocus) :
    CampusMapView by view {
    @Composable
    override fun Show(
        data: CampusMapData,
        selection: MapSelection,
        move: CameraTransition,
        inset: MapInset,
        frame: MapFrame,
        motion: MapMotion?,
        onCameraIdle: (MapCamera) -> Unit,
        onBuildingsTouch: (List<String>) -> Unit,
        onSignTouch: (TouchSign, String) -> Unit,
        modifier: Modifier,
    ) {
        view.Show(
            data = data,
            selection = selection,
            move = move,
            inset = inset,
            frame = frame,
            motion = motion,
            onCameraIdle = onCameraIdle,
            onBuildingsTouch = onBuildingsTouch,
            onSignTouch = onSignTouch,
            modifier = modifier.closesSearchFirst(search),
        )
    }
}

/** Dotknięcie bez ruchu przy fokusie pola [search] tylko zdejmuje fokus. Wymagania: US3.1 */
internal fun Modifier.closesSearchFirst(search: SearchFocus): Modifier =
    pointerInput(search) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (search.isActive) {
                search.release()
                swallowTap(down)
            }
        }
    }

/**
 * Czeka na koniec dotknięcia zaczętego w [down] i zużywa jego podniesienie, gdy palec nie przesunął się dalej niż
 * próg poślizgu dotyku; gest z ruchem zostawia bez zmian.
 */
internal suspend fun AwaitPointerEventScope.swallowTap(down: PointerInputChange) {
    val slop = viewConfiguration.touchSlop
    var change = down
    while (change.pressed && (change.position - down.position).getDistance() <= slop) {
        change =
            awaitPointerEvent(PointerEventPass.Initial)
                .changes
                .firstOrNull { it.id == down.id }
                ?: return
    }
    if (!change.pressed) change.consume()
}
