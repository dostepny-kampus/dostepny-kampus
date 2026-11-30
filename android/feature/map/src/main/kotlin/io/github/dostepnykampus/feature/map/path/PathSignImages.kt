/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import android.graphics.Bitmap
import io.github.dostepnykampus.core.map.style.RAMP_REMARK_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_WORD_IMAGE
import io.github.dostepnykampus.core.map.style.REMARK_SIGN_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import io.github.dostepnykampus.feature.map.style.labelImage
import io.github.dostepnykampus.feature.map.style.rampRemarkSign
import io.github.dostepnykampus.feature.map.style.rampSign
import io.github.dostepnykampus.feature.map.style.remarkSign

/**
 * Obrazy znaków na ścieżkach po nazwie ze stylu: znak pochylni z [rampSign] pod [RAMP_SIGN_IMAGE], znak „Uwaga na
 * ścieżce” z [remarkSign] pod [REMARK_SIGN_IMAGE], pochylnia z uwagą z [rampRemarkSign] pod
 * [RAMP_REMARK_SIGN_IMAGE] i, gdy [MapImages.rampWord] jest podane, słowo „Pochylnia”
 * z [labelImage] pod [RAMP_WORD_IMAGE].
 *
 * Wymagania: US1.4, NFR-21
 */
internal fun pathSignImages(images: MapImages): Map<String, Bitmap> {
    val ramp = RAMP_SIGN_IMAGE to rampSign(images.colors, images.density)
    val remark = REMARK_SIGN_IMAGE to remarkSign(images.colors, images.density)
    val rampRemark = RAMP_REMARK_SIGN_IMAGE to rampRemarkSign(images.colors, images.density)
    val word = images.rampWord?.let { RAMP_WORD_IMAGE to labelImage(it, images.colors, images.labelSize) }
    return mapOf(ramp, remark, rampRemark) + listOfNotNull(word)
}
