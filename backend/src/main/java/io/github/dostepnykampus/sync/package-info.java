/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: wymiana zmian z telefonem: składa zmiany od kursora z modułów właścicieli danych
 * i przekazuje im zmiany z paczki telefonu.
 *
 * <p>API: brak typów dla innych modułów; HTTP {@code /sync/pull}, {@code /sync/push}.</p>
 *
 * <p>Zależności: {@code barrier :: api}, {@code building :: api}, {@code inspection :: api},
 * {@code shared}.</p>
 *
 * <p>Nie robi: nie przechowuje danych modułów i nie zna ich tabel; zmiany daje i zapisuje
 * moduł właściciel. Własny jest tylko rejestr pierwszych wyników operacji paczki.</p>
 *
 * <p>Kiedy dodawać tutaj: pobranie i wysyłka zmian telefonu; reguły danych zostają u
 * właściciela.</p>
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
