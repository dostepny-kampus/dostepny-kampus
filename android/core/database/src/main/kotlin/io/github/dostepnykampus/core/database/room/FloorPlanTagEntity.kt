/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.database.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Znacznik `ETag` planu budynku, z którego pochodzi kopia jego pięter, do zapytania warunkowego.
 *
 * Wymagania: NFR-34, NFR-48
 *
 * @property building symbol budynku
 * @property tag nagłówek `ETag` odpowiedzi z planem
 */
@Entity(tableName = "floor_plan_tags")
public data class FloorPlanTagEntity(
    @PrimaryKey @ColumnInfo(name = "building_symbol") val building: String,
    val tag: String,
)
