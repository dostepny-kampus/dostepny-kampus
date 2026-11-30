/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.feature.review.R
import kotlin.math.roundToInt

private const val PERCENT = 100

/** Położenie [cover] i czynności przesuwania, wyłączone, gdy [enabled] jest fałszem. */
@Composable
internal fun CoverMovement(
    cover: Cover,
    onMove: (CoverDirection) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val place = stringResource(cover.place().nameRes())
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Text(
            text =
                stringResource(
                    R.string.zaslona_polozenie,
                    place,
                    (cover.x * PERCENT).roundToInt(),
                    (cover.y * PERCENT).roundToInt(),
                ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
        Column(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CeleDotyku.odstep),
        ) {
            MoveButton(ChevronIcons.Up, R.string.zaslona_przesun_w_gore, enabled) { onMove(CoverDirection.UP) }
            Row(horizontalArrangement = Arrangement.spacedBy(CeleDotyku.minimum + Odstepy.s)) {
                MoveButton(ChevronIcons.Left, R.string.zaslona_przesun_w_lewo, enabled) { onMove(CoverDirection.LEFT) }
                MoveButton(ChevronIcons.Right, R.string.zaslona_przesun_w_prawo, enabled) { onMove(CoverDirection.RIGHT) }
            }
            MoveButton(ChevronIcons.Down, R.string.zaslona_przesun_w_dol, enabled) { onMove(CoverDirection.DOWN) }
        }
    }
}

@Composable
private fun MoveButton(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        modifier = Modifier.focusRing(MaterialTheme.colorScheme.primary, CircleShape).size(CeleDotyku.minimum),
        enabled = enabled,
        shape = CircleShape,
    ) {
        Icon(imageVector = icon, contentDescription = stringResource(label))
    }
}
