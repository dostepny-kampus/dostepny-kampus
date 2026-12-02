/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.location.BuildingLookup
import kotlin.coroutines.CoroutineContext

/** Wyszukanie budynków i terenu `core:data` w grafie Hilt aplikacji. */
@Module
@InstallIn(SingletonComponent::class)
internal object LocationDataModule {
    /** Budynki z katalogu i teren PWr w wątku obliczeń. Wymagania: BR-G5, US4.9 */
    @Provides
    fun buildingLookup(
        catalog: BuildingCatalogRepository,
        @ComputeContext computeContext: CoroutineContext,
    ): BuildingLookup = BuildingLookup(catalog = catalog, computeContext = computeContext)
}
