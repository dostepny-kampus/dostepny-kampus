/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import android.graphics.Bitmap
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_WORD_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import io.github.dostepnykampus.feature.map.style.labelImage
import io.github.dostepnykampus.feature.map.style.rampSign

/**
 * Obrazy pochylni po nazwie ze stylu: znak z [rampSign] pod [RAMP_SIGN_IMAGE] i, gdy [MapImages.rampWord] jest
 * podane, słowo z [labelImage] pod [RAMP_WORD_IMAGE].
 *
 * Wymagania: US1.4, NFR-21
 */
internal fun rampImages(images: MapImages): Map<String, Bitmap> {
    val sign = RAMP_SIGN_IMAGE to rampSign(images.colors, images.density)
    val word = images.rampWord?.let { RAMP_WORD_IMAGE to labelImage(it, images.colors, images.labelSize) }
    return mapOf(sign) + listOfNotNull(word)
}
