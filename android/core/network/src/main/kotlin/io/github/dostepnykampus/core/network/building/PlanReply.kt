/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network.building

import io.github.dostepnykampus.core.model.room.BuildingPlan

/**
 * Odpowiedź `getBuildingPlan`: nowy plan ze znacznikiem albo plan bez zmian od znacznika z zapytania.
 *
 * Wymagania: NFR-34, NFR-48
 */
public sealed interface PlanReply {
    /**
     * Plan budynku z serwera.
     *
     * @property plan piętra z pomieszczeniami
     * @property tag nagłówek `ETag` do następnego zapytania warunkowego; `null`, gdy serwer go nie podał
     */
    public data class Changed(val plan: BuildingPlan, val tag: String?) : PlanReply

    /** Plan bez zmian od znacznika z zapytania (304). */
    public data object Unchanged : PlanReply
}
