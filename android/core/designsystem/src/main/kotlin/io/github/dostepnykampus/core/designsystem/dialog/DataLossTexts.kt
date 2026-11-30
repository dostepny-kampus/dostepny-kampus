/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.dialog

import androidx.compose.runtime.Immutable

/**
 * Napisy okna [DataLossDialog].
 *
 * @property question pytanie, np. „Wyjść bez zapisu?”
 * @property text co przepadnie po wyjściu
 * @property leave przycisk wyjścia, po którym dane przepadają
 * @property stay przycisk powrotu do wpisanych danych
 */
@Immutable
public data class DataLossTexts(val question: String, val text: String, val leave: String, val stay: String)
