/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.overlay.asSentence

private val NodeSize = 1.dp

/**
 * Węzły dla TalkBack: natywna mapa nie opisuje znaków, więc każdy znak „Uwaga na ścieżce” z [signs] ma tu nazwę,
 * np. „Uwaga na ścieżce: Na ścieżkę wystaje krzak.”, a znak z otwartym arkuszem ([selected]) „Zaznaczona uwaga na
 * ścieżce: …”. Węzły nie leżą w punktach znaków i nic nie rysują. Czynność węzła otwiera arkusz uwagi przez
 * [onOpen] z identyfikatorem odcinka, jak dotknięcie znaku.
 *
 * Wymagania: US1.4, NFR-18, NFR-19
 */
@Composable
internal fun PathRemarkDescriptions(
    signs: PathSigns,
    modifier: Modifier = Modifier,
    selected: String? = null,
    onOpen: (String) -> Unit = {},
) {
    Column(modifier) {
        signs.remarks.forEach { remark ->
            key(remark.id) {
                val name = if (remark.id == selected) R.string.mapa_zaznaczona_uwaga else R.string.mapa_uwaga_z_trescia
                SignNode(text = stringResource(name, remark.text.trim().asSentence())) { onOpen(remark.id) }
            }
        }
    }
}

/**
 * Węzły pochylni z [signs] dla TalkBack, jak [PathRemarkDescriptions]: „Pochylnia”, a pochylnia z uwagami np.
 * „Pochylnia, uwaga: Brak przestrzeni manewrowej.”; pochylnia z otwartym arkuszem ([selected]) „Zaznaczona
 * pochylnia…”. Czynność węzła otwiera arkusz pochylni przez [onOpen] z identyfikatorem pochylni.
 *
 * Wymagania: US1.4, NFR-18, NFR-19
 */
@Composable
internal fun RampDescriptions(
    signs: PathSigns,
    modifier: Modifier = Modifier,
    selected: String? = null,
    onOpen: (String) -> Unit = {},
) {
    Column(modifier) {
        signs.ramps.forEach { ramp ->
            key(ramp.id) {
                val isChosen = ramp.id == selected
                val remarks = ramp.remarks.joinToString(separator = " ") { it.trim().asSentence() }
                val text =
                    when {
                        remarks.isEmpty() && isChosen -> stringResource(R.string.mapa_zaznaczona_pochylnia)
                        remarks.isEmpty() -> stringResource(R.string.mapa_pochylnia)
                        isChosen -> stringResource(R.string.mapa_zaznaczona_pochylnia_uwaga, remarks)
                        else -> stringResource(R.string.mapa_pochylnia_uwaga, remarks)
                    }
                SignNode(text = text) { onOpen(ramp.id) }
            }
        }
    }
}

@Composable
private fun SignNode(text: String, onOpen: () -> Unit) {
    Spacer(
        Modifier.size(NodeSize).semantics {
            contentDescription = text
            onClick {
                onOpen()
                true
            }
        },
    )
}
