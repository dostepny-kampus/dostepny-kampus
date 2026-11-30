/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.model.building

/**
 * Ścieżka dostosowana, która prowadzi do wejścia: wejście leży na jej odcinku albo ma do niego dojście
 * (`EntrancePath` z kontraktu API).
 *
 * Wymagania: US3.3, NFR-19, BR-G6
 *
 * @property remarks uwaga tego odcinka z danych PWr, np. „Na ścieżkę wystaje krzak”; pusta, gdy odcinek jej nie ma
 */
public data class EntrancePath(val remarks: String = "")
