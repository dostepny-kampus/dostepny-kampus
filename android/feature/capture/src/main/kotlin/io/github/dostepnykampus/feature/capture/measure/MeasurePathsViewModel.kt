/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.path.AccessiblePaths
import io.github.dostepnykampus.core.data.path.blockedPaths
import io.github.dostepnykampus.core.map.framePaths
import io.github.dostepnykampus.core.model.path.PathNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject

/**
 * Ścieżki dostosowane dla mapy korekty C1, osobno od pomiaru. Pyta [source] i [barriers] raz, przy utworzeniu;
 * odcinek z przyjętą „Blokadą” poza budynkiem jest zablokowany.
 *
 * Wymagania: US1.3, US1.4, NFR-10, NFR-11
 */
@HiltViewModel
class MeasurePathsViewModel
    @Inject
    constructor(source: AccessiblePaths, barriers: AcceptedBarriers) :
    ViewModel() {
        private val loaded = MutableStateFlow(framePaths(PathNetwork.EMPTY))

        /** Odcinki ścieżek jako GeoJSON dla parametru `paths` mapy w ramce; puste do odpowiedzi źródła. */
        val paths: StateFlow<JsonElement> = loaded

        init {
            viewModelScope.launch {
                val network = source.network()
                loaded.value = framePaths(network, network.blockedPaths(barriers.barriers()))
            }
        }
    }
