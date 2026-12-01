/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import java.nio.file.Files
import java.nio.file.Path
import kotlin.coroutines.EmptyCoroutineContext

/** Katalog budynków z prawdziwych danych PWr w `data/buildings/pwr-buildings.geojson` repozytorium. */
internal fun pwrBuildings(): BuildingCatalogRepository {
    val file =
        generateSequence(Path.of("").toAbsolutePath(), Path::getParent)
            .map { it.resolve("data/buildings/pwr-buildings.geojson") }
            .first(Files::exists)
    return BuildingCatalogRepository(EmptyCoroutineContext) { Files.readString(file) }
}
