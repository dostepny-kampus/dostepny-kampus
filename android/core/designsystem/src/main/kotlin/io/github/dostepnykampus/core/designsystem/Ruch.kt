/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * Czasy i krzywe ruchu interfejsu, jedno źródło dla całej aplikacji. Wartości pochodzą z Material 3 motion: ruchy,
 * które idą razem, mają ten sam czas i tę samą krzywą. Animacje Compose skraca do zera ustawienie „Usuń animacje”.
 *
 * Wymagania: NFR-15, NFR-17
 */
public object Ruch {
    /** Czas wjazdu i zjazdu karty, arkusza i paska: `medium2` Material 3. */
    public const val PRZESUNIECIE_MS: Int = 300

    /** Czas przenikania napisu: `short4` Material 3. */
    public const val PRZENIKANIE_MS: Int = 200

    /** Krzywa standardowa Material 3 dla ruchu, który zaczyna i kończy się na ekranie. */
    public val krzywaStandardowa: Easing = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f)

    /** Wjazd i zjazd karty, arkusza i paska: [PRZESUNIECIE_MS] po [krzywaStandardowa]. */
    public fun <T> przesuniecie(): TweenSpec<T> = tween(durationMillis = PRZESUNIECIE_MS, easing = krzywaStandardowa)

    /** Przenikanie napisu w [PRZENIKANIE_MS]. */
    public fun <T> przenikanie(): TweenSpec<T> = tween(durationMillis = PRZENIKANIE_MS)
}
