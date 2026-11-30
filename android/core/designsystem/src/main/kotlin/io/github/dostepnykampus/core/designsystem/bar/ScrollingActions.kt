/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

/** Położenie czynności, które przewijają się z treścią. */
public enum class ScrollingActions {
    /** Bezpośrednio za nagłówkiem, przed pierwszą grupą. */
    BEFORE_CONTENT,

    /** Za ostatnią grupą treści. */
    AFTER_CONTENT,
}
