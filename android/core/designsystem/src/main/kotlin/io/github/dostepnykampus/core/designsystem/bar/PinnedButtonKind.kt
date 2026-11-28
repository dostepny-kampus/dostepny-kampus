/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

/**
 * Rodzaj przycisku przypiętego: jedyna czynność główna ekranu albo obrysowana czynność drugorzędna. Przycisku
 * tonalnego w aplikacji nie ma: jego kształt ma z tłem kontrast poniżej 3:1 (WCAG 1.4.11).
 */
public enum class PinnedButtonKind {
    /**
     * Wypełniony: jedyna czynność główna na ekranie. W jasnym motywie tło `primary`, w ciemnym `primaryContainer`
     * z ramką [io.github.dostepnykampus.core.designsystem.Obramowania.wypelniony] w kolorze `primary`.
     */
    Filled,

    /**
     * Obrysowany: napis `primary`, ramka [io.github.dostepnykampus.core.designsystem.Obramowania.ramka] w kolorze
     * `outline`, np. „Anuluj”.
     */
    Outlined,
}
