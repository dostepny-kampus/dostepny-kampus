/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector

/** Szewrony z Material Icons (keyboard_arrow_*), siatka 24 × 24: kierunek, rozwinięcie, dalszy ciąg. */
public object ChevronIcons {
    /** Szewron w górę. */
    public val Up: ImageVector = pathIcon("M12 8l-6 6 1.41 1.41L12 10.83l4.59 4.58L18 14z")

    /** Szewron w dół. */
    public val Down: ImageVector = pathIcon("M16.59 8.59L12 13.17 7.41 8.59 6 10l6 6 6-6z")

    /** Szewron w lewo. */
    public val Left: ImageVector = pathIcon("M15.41 7.41L14 6l-6 6 6 6 1.41-1.41L10.83 12z")

    /** Szewron w prawo. */
    public val Right: ImageVector = pathIcon("M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z")
}
