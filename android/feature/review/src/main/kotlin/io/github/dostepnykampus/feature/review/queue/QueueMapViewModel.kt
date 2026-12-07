/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.map.frameBuildings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject

/**
 * Kontury budynków PWr dla mapy „Do sprawdzenia” na R1.
 *
 * Wymagania: US10.4, NFR-23
 *
 * @param catalog katalog budynków
 */
@HiltViewModel
class QueueMapViewModel
    @Inject
    constructor(catalog: BuildingCatalogRepository) : ViewModel() {
        /** Kontury budynków jako GeoJSON; pusty obiekt, zanim katalog się wczyta. */
        val buildings: StateFlow<JsonElement> =
            catalog
                .catalogUpdates()
                .map { frameBuildings(it.buildings.map { building -> building.outline }) }
                .stateIn(viewModelScope, SharingStarted.Lazily, JsonObject(emptyMap()))
    }
