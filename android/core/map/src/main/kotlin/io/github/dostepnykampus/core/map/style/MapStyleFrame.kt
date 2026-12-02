/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.designsystem.MapaKontur
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Źródło konturów budynków mapy w ramce. */
public const val FRAME_BUILDINGS_SOURCE: String = "budynki_ramki"

/** Warstwa wypełnienia budynków mapy w ramce. */
public const val FRAME_BUILDINGS_LAYER: String = "budynki_ramki_wypelnienie"

/** Warstwa obrysu budynków mapy w ramce. */
public const val FRAME_OUTLINES_LAYER: String = "budynki_ramki_obrys"

private const val STYLE_VERSION = 8

/**
 * Barwy mapy w ramce z tokenów `mapa.kolory`, jako `#RRGGBB`.
 *
 * @property land tło lądu (`lad`)
 * @property building wypełnienie budynku PWr
 * @property buildingOutline obrys budynku PWr
 * @property path barwy ścieżek dostosowanych
 * @property basemap barwy podkładu albo `null`, gdy mapa jest bez podkładu (offline)
 * @property labelSize rozmiar napisów podkładu w pikselach
 */
public data class FrameColors(
    val land: String,
    val building: String,
    val buildingOutline: String,
    val path: PathColors,
    val basemap: BasemapColors?,
    val labelSize: Double,
)

/**
 * Dane mapy w ramce podane przez ekran.
 *
 * @property buildings kontury budynków PWr jako GeoJSON
 * @property paths odcinki ścieżek dostosowanych jako GeoJSON
 * @property points punkty ekranu ze znakami
 * @property selected identyfikator punktu wybranego albo `null`
 */
public data class FrameData(
    val buildings: JsonElement,
    val paths: JsonElement,
    val points: List<FramePoint>,
    val selected: String? = null,
)

/**
 * Styl mapy w ramce jako obiekt JSON, który na tekst dla MapLibre zamienia plik graniczny. Warstwy idą jak na V1:
 * ląd, podkład wektorowy (tylko z [FrameColors.basemap]), ścieżki dostosowane, nazwy podkładu, budynki PWr
 * z obrysem, a na wierzchu znaki punktów.
 *
 * Wymagania: NFR-10, NFR-16, NFR-39, US1.3
 */
public fun frameMapStyle(colors: FrameColors, data: FrameData): JsonObject =
    buildJsonObject {
        put(key = "version", value = STYLE_VERSION)
        if (colors.basemap != null) put(key = "glyphs", value = BASEMAP_GLYPHS)
        put(
            key = "sources",
            element =
                buildJsonObject {
                    put(key = BASEMAP, element = basemapSource())
                    put(key = FRAME_BUILDINGS_SOURCE, element = geoJsonSource(data.buildings))
                    put(key = PATHS_SOURCE, element = geoJsonSource(data.paths))
                    put(key = FRAME_POINTS_SOURCE, element = framePointsSource(data.points, data.selected))
                },
        )
        put(key = "layers", element = frameLayers(colors))
    }

private fun frameLayers(colors: FrameColors) =
    buildJsonArray {
        add(styleLayer(id = "lad", type = "background") { paint("background-color" to JsonPrimitive(colors.land)) })
        colors.basemap?.let { basemapShapeLayers(colors = it, minZoom = 0.0).forEach(::add) }
        pathLayers(colors.path).forEach(::add)
        colors.basemap?.let { palette ->
            basemapNameLayers(colors = palette, minZoom = 0.0, textSize = colors.labelSize).forEach(::add)
        }
        add(
            styleLayer(id = FRAME_BUILDINGS_LAYER, type = "fill", source = FRAME_BUILDINGS_SOURCE) {
                paint("fill-color" to JsonPrimitive(colors.building))
            },
        )
        add(
            lineLayer(
                id = FRAME_OUTLINES_LAYER,
                source = FRAME_BUILDINGS_SOURCE,
                color = colors.buildingOutline,
                width = MapaKontur.szczegolowyDp,
            ),
        )
        add(framePointsLayer())
    }
