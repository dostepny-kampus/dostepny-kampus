/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

/**
 * Aparat widziany przez dialog. Adapter w `app` opiera się na `PhotoCapture` z `core:data`.
 *
 * Wymagania: BR-8
 *
 * TODO(#1538): adapter nad `PhotoCapture` z `app.photo` przy wiązaniu ekranu dialogu.
 */
fun interface DialogCamera {
    /** Identyfikator zrobionego zdjęcia albo `null`, gdy osoba zamknęła aparat lub zdjęcie się nie udało. */
    suspend fun takePhoto(): String?
}
