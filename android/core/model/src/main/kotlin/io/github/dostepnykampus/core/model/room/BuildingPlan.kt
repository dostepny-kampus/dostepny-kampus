/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.model.room

import io.github.dostepnykampus.core.model.building.Floor

/**
 * Plan budynku szczegółowego: wszystkie piętra z pomieszczeniami (`BuildingPlan`).
 *
 * Wymagania: US16.1, NFR-40
 *
 * @property source źródło do podpisu planu, „Politechnika Wrocławska”
 * @property floors piętra od najniższego; pusta lista dla budynku podstawowego
 */
public data class BuildingPlan(val source: String, val floors: List<FloorPlan>)

/**
 * Piętro planu budynku z jego pomieszczeniami (`FloorPlan`).
 *
 * Wymagania: US16.1
 *
 * @property floor piętro
 * @property rooms obrys i pomieszczenia piętra
 */
public data class FloorPlan(val floor: Floor, val rooms: RoomList)
