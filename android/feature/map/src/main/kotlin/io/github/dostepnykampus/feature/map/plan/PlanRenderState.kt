/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dostepnykampus.feature.map.campus.ShownPlan

/** Pierwsza klatka z pomieszczeniami planu w bieżącym stylu mapy. Wymagania: US16.1, NFR-10 */
@Stable
internal class PlanRenderState {
    private var building by mutableStateOf<String?>(null)

    /** Czy [plan] z pomieszczeniami czeka na pierwszą klatkę. Przy braku danych piętra można je zmienić od razu. */
    fun isPending(plan: ShownPlan): Boolean =
        building != plan.building && plan.rooms[plan.floor]?.run { rooms.isNotEmpty() } == true

    /** Zapamiętuje [symbol] budynku, dla którego narysowano pomieszczenia. */
    fun rendered(symbol: String) {
        building = symbol
    }

    /** Usuwa potwierdzenie klatki po zmianie stylu albo budynku. */
    fun reset() {
        building = null
    }
}
