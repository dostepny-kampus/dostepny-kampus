/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.camera

/**
 * Krawędzie mapy zasłonięte w pikselach: [top] przez górny pasek, [bottom] przez arkusz V2, [end] przez arkusz
 * z boku przy prawej krawędzi. Ruch kamery stawia swój punkt w środku części odkrytej
 * ([CoveredEdges]), a kamera MapLibre nie ma dopełnienia.
 *
 * Wymagania: US2.8, NFR-51, NFR-56
 */
public data class MapInset(val top: Double = 0.0, val bottom: Double = 0.0, val end: Double = 0.0)
