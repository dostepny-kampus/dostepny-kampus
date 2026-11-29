/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import timber.log.Timber

/** Planuje import planów pięter po starcie, gdy dostępna jest sieć bez limitu. Wymagania: BR-G3, NFR-48 */
public fun scheduleFloorPlanImport(context: Context) {
    val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
    val work = OneTimeWorkRequestBuilder<FloorPlanImportWorker>().setConstraints(constraints).build()
    WorkManager.getInstance(context).enqueueUniqueWork(IMPORT_WORK, ExistingWorkPolicy.KEEP, work)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface FloorPlanImportEntryPoint {
    fun buildingCatalog(): BuildingCatalogRepository

    fun floorPlans(): FloorPlans
}

/** Odczytuje katalog przed importem i ponawia próbę, jeśli nie ma listy serwera. Wymagania: BR-G3, NFR-48 */
internal class FloorPlanImportWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val sources = EntryPointAccessors.fromApplication(applicationContext, FloorPlanImportEntryPoint::class.java)
        val catalog = sources.buildingCatalog().refresh()
        val report = importCatalogPlans(catalog = catalog, plans = sources.floorPlans()) ?: return Result.retry()
        Timber.i("Import planów pięter: %d budynków, nieudane %d", catalog.detailed.size, report.failed.size)
        return Result.success()
    }
}

internal suspend fun importCatalogPlans(catalog: BuildingCatalog, plans: FloorPlans): FloorPlanImportReport? =
    if (catalog.hasServerList) plans.importAll(catalog.detailed.sorted()) else null

private const val IMPORT_WORK = "import-planow-pieter"
