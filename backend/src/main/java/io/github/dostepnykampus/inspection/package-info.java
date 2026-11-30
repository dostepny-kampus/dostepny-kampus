/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: zapis znaczników Zbierających, ich zmiany od kursora i odczyt postępu inwentaryzacji.
 *
 * <p>API: pakiet {@code api}; HTTP /inspection-markers/{id}, /progress.</p>
 *
 * <p>Zależności: {@code barrier :: api}, {@code building :: api}, {@code identity :: api},
 * {@code shared}.</p>
 *
 * <p>Nie robi: nie przyjmuje paczki zmian telefonu; znaczniki z paczki dostaje przez API.</p>
 *
 * <p>Kiedy dodawać tutaj: kod znaczników piętra; zgłoszenia barier zostają w module barrier.</p>
 *
 * <p>Wymagania: US15, BR-20</p>
 *
 * @since 0.1.0
 */
@ApplicationModule(
    allowedDependencies = {"barrier :: api", "building :: api", "identity :: api", "shared"}
)
@NullMarked
package io.github.dostepnykampus.inspection;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
