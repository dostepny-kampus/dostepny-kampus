/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: wymiana zmian z telefonem przez API modułów właścicieli danych.
 *
 * <p>API: brak typów dla innych modułów; HTTP {@code /sync/pull}, {@code /sync/push}.</p>
 *
 * <p>Zależności: {@code barrier :: api}, {@code building :: api}, {@code inspection :: api},
 * {@code shared}.</p>
 *
 * <p>Nie robi: nie zna tabel innych modułów; ma tylko rejestr wyników operacji paczki.</p>
 *
 * <p>Kiedy dodawać tutaj: wymiana zmian z telefonem; reguły danych zostają u właściciela.</p>
 *
 * <p>Wymagania: US15.1, US15.2, US8.1, US17.2, US9.2, BR-9, BR-20</p>
 *
 * @since 0.1.0
 */
@ApplicationModule(
    allowedDependencies = {"barrier :: api", "building :: api", "inspection :: api", "shared"}
)
@NullMarked
package io.github.dostepnykampus.sync;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
