/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera.choice

import io.github.dostepnykampus.feature.map.camera.CameraTransition

/**
 * Zamiar ruchu kamery w jednej klatce sceny, nazwany czynnością osoby. Kolejność wartości to pierwszeństwo:
 * wcześniejszy zamiar wygrywa z późniejszym w tej samej klatce.
 *
 * Wymagania: US1.7, US2.8, US18.1, NFR-56
 */
internal enum class CameraIntent {
    /** Wybrany budynek staje nad kartą V2, także w widoku osoby po geście nad kartą. */
    BUILDING_OVER_CARD,

    /** Osoba wybrała teren z listy. */
    AREA_CHOSEN,

    /** Mapa odsłania dotknięty znak spod jego arkusza. */
    SIGN_REVEALED,

    /** Osoba dotknęła sali albo znaku na planie, którego arkusz nie zasłania: mapa stoi. */
    PLAN_TOUCH_KEPT,

    /** Mapa pokazuje widok bez karty: punkt, wejście, salę albo obraz z chwili zamknięcia arkusza. */
    VIEW_SHOWN,
}

/**
 * Ruchy kamery chciane w tej klatce, po jednym na zamiar; `null` to zamiar bez ruchu.
 *
 * @property overCard ruch dla [CameraIntent.BUILDING_OVER_CARD]
 * @property area ruch dla [CameraIntent.AREA_CHOSEN]
 * @property sign ruch dla [CameraIntent.SIGN_REVEALED]
 * @property kept ruch dla [CameraIntent.PLAN_TOUCH_KEPT]
 * @property shown ruch dla [CameraIntent.VIEW_SHOWN]
 */
internal data class CameraChoice(
    val overCard: CameraTransition? = null,
    val area: CameraTransition? = null,
    val sign: CameraTransition? = null,
    val kept: CameraTransition? = null,
    val shown: CameraTransition? = null,
)

/** Zamiar o najwyższym pierwszeństwie z jego ruchem; `null`, gdy żaden zamiar nie chce ruchu. */
internal fun CameraChoice.chosen(): Pair<CameraIntent, CameraTransition>? =
    CameraIntent.entries.firstNotNullOfOrNull { intent -> moveOf(intent)?.let { intent to it } }

/**
 * Odpowiedź kamery na dotknięcie sali albo znaku na planie: bez dotknięcia ([NONE]), mapa stoi ([STAY]) albo
 * przesuwa się, żeby odsłonić dotknięty obiekt spod arkusza ([REVEAL]).
 *
 * Wymagania: US18.1, US16.1, NFR-56
 */
internal enum class PlanTouchMove { NONE, STAY, REVEAL }

private fun CameraChoice.moveOf(intent: CameraIntent): CameraTransition? =
    when (intent) {
        CameraIntent.BUILDING_OVER_CARD -> overCard
        CameraIntent.AREA_CHOSEN -> area
        CameraIntent.SIGN_REVEALED -> sign
        CameraIntent.PLAN_TOUCH_KEPT -> kept
        CameraIntent.VIEW_SHOWN -> shown
    }
