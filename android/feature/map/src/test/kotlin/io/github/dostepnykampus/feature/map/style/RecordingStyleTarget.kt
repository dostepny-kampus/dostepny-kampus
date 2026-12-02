/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap
import kotlinx.serialization.json.JsonElement

/** Styl, który zapisuje dane źródeł, obrazy, stany, filtry, układ, powiększenia i przenikania. */
internal class RecordingStyleTarget : MapStyleTarget {
    /** Ostatnie dane każdego źródła po nazwie źródła. */
    val data = mutableMapOf<String, String>()

    /** Nazwy źródeł w kolejności podania danych. */
    val sources = mutableListOf<String>()

    /** Nazwy warstw w kolejności ustawiania filtrów. */
    val filteredLayers = mutableListOf<String>()

    /** Nazwy warstw w kolejności ustawiania pól układu. */
    val layoutLayers = mutableListOf<String>()

    /** Nazwy warstw w kolejności ustawiania najmniejszego powiększenia. */
    val minZoomLayers = mutableListOf<String>()

    /** Nazwy dodanych obrazów w kolejności dodania. */
    val images = mutableListOf<String>()

    /** Nazwy źródeł i obrazów razem, w kolejności wywołań. */
    val calls = mutableListOf<String>()

    /** Stany obiektów jako trójki: numer obiektu, klucz i wartość, w kolejności wywołań. */
    val states = mutableListOf<Triple<Int, String, Boolean>>()

    /** Krycie z każdego przenikania warstwy, w kolejności wywołań. */
    val fades = mutableListOf<Float>()

    override fun filter(layer: String, filter: JsonElement) {
        filteredLayers += layer
    }

    override fun paint(layer: String, property: String, value: JsonElement) = Unit

    override fun layout(layer: String, property: String, value: JsonElement) {
        layoutLayers += layer
    }

    override fun state(source: String, feature: Int, key: String, value: Boolean) {
        states += Triple(feature, key, value)
    }

    override fun minZoom(layer: String, zoom: Double) {
        minZoomLayers += layer
    }

    override fun fade(layer: String, opacity: Float, millis: Long) {
        fades += opacity
    }

    override fun data(source: String, geoJson: String) {
        data[source] = geoJson
        sources += source
        calls += source
    }

    override fun image(name: String, image: Bitmap) {
        images += name
        calls += name
    }
}
