/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.LibraryLoader
import org.maplibre.android.maps.MapView
import kotlin.coroutines.CoroutineContext

private const val LIBRARY = "maplibre"

/**
 * `true`, gdy biblioteka natywna MapLibre jest wczytana. Wczytuje ją w [context] poza wątkiem głównym, bo szukanie
 * biblioteki czyta dysk. Do tej chwili i bez biblioteki (test JVM) mapa nie powstaje.
 *
 * Wymagania: NFR-11
 */
@Composable
public fun rememberNativeMap(context: CoroutineContext = nativeLoadContext()): Boolean {
    val isLoaded by produceState(initialValue = false) { value = withContext(context) { loadNativeMap() } }
    return isLoaded
}

private fun nativeLoadContext(context: CoroutineContext = Dispatchers.IO): CoroutineContext = context

/**
 * Wczytuje bibliotekę natywną MapLibre; `false`, gdy jej nie ma. Po udanym wczytaniu [LibraryLoader] MapLibre uznaje
 * ją za wczytaną, więc `MapView` na wątku głównym już jej nie szuka.
 */
internal fun loadNativeMap(): Boolean {
    val isLoaded = runCatching { System.loadLibrary(LIBRARY) }.isSuccess
    if (isLoaded) LibraryLoader.load()
    return isLoaded
}

/**
 * Wiąże [MapView] z cyklem życia ekranu: `onCreate` i `onDestroy` z kompozycją, `onStart`–`onStop` za ekranem.
 * [onVisible] dostaje `true` od stanu `STARTED`, [onHide] działa przy zdjęciu obserwatora; zmiana [key] wiąże
 * obserwator od nowa bez niszczenia widoku. Wymagania: NFR-39
 */
@Composable
public fun MapView.BindLifecycle(key: Any? = Unit, onVisible: (Boolean) -> Unit = {}, onHide: () -> Unit = {}) {
    val visibleChanged by rememberUpdatedState(onVisible)
    val hidden by rememberUpdatedState(onHide)
    DisposableEffect(this) {
        onCreate(null)
        onDispose { onDestroy() }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(key1 = lifecycle, key2 = this, key3 = key) {
        val observer =
            LifecycleEventObserver { _, event ->
                visibleChanged(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
                when (event) {
                    Lifecycle.Event.ON_START -> onStart()
                    Lifecycle.Event.ON_RESUME -> onResume()
                    Lifecycle.Event.ON_PAUSE -> onPause()
                    Lifecycle.Event.ON_STOP -> onStop()
                    Lifecycle.Event.ON_CREATE, Lifecycle.Event.ON_DESTROY, Lifecycle.Event.ON_ANY -> Unit
                }
            }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            hidden()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) onStop()
        }
    }
}
