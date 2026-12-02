/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Moduł deterministycznego silnika dialogu głosowego: kontrakty domeny, NLU, emocje,
 * polityka ugruntowania, generowanie odpowiedzi oraz orkiestracja tur rozmowy.
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, US19.1, BR-8, BR-25, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@ApplicationModule(allowedDependencies = {"speech :: api", "shared"})
@NullMarked
package io.github.dostepnykampus.dialogue;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
