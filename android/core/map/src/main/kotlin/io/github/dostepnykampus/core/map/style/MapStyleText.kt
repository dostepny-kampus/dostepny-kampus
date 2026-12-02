/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import kotlinx.serialization.json.JsonElement
import org.maplibre.android.maps.Style

/**
 * Tekst JSON stylu albo jego fragmentu [this]. Jedyny plik graniczny tekstu stylu map V1 i R1, bo MapLibre przyjmuje
 * styl, źródła i wyrażenia warstw tylko jako tekst (#806, #809, #828).
 */
public fun JsonElement.asStyleText(): String = toString()

/** Budowniczy stylu MapLibre ze stylu [style]; MapLibre przyjmuje styl tylko jako tekst. */
public fun styleBuilder(style: JsonElement): Style.Builder = Style.Builder().fromJson(style.asStyleText())

/** Budowniczy stylu MapLibre z tekstu stylu [style], np. z `campusMapStyle` V1. */
public fun styleBuilder(style: String): Style.Builder = Style.Builder().fromJson(style)
