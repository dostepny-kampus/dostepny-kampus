/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import android.graphics.Bitmap
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.REMARK_SIGN_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import io.github.dostepnykampus.feature.map.style.rampSign
import io.github.dostepnykampus.feature.map.style.remarkSign

/**
 * Obrazy znaków na ścieżkach po nazwie ze stylu: znak pochylni z [rampSign] pod [RAMP_SIGN_IMAGE] i znak „Uwaga na
 * ścieżce” z [remarkSign] pod [REMARK_SIGN_IMAGE].
 *
 * Wymagania: US1.4, NFR-21
 */
internal fun pathSignImages(images: MapImages): Map<String, Bitmap> {
    val ramp = RAMP_SIGN_IMAGE to rampSign(images.colors, images.density)
    val remark = REMARK_SIGN_IMAGE to remarkSign(images.colors, images.density)
    return mapOf(ramp, remark)
}
