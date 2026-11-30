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
 * Węzły dla TalkBack: natywna mapa nie opisuje znaków, więc każdy znak uwag z [remarks] ma tu nazwę, np. „Uwaga na
 * ścieżce: Na ścieżkę wystaje krzak.” albo przy pochylni „Pochylnia, uwaga: Brak przestrzeni manewrowej.”, a znak
 * z otwartym arkuszem ([selected]) „Zaznaczona uwaga na ścieżce: …” albo „Zaznaczona pochylnia, uwaga: …”. Węzły
 * nie leżą w punktach znaków i nic nie rysują. Czynność węzła otwiera arkusz uwagi przez [onOpen] z identyfikatorem
 * znaku, jak dotknięcie znaku.
 *
 * Wymagania: US1.4, NFR-18, NFR-19
 */
@Composable
internal fun PathRemarkDescriptions(
    remarks: List<PathRemark>,
    modifier: Modifier = Modifier,
    selected: String? = null,
    onOpen: (String) -> Unit = {},
) {
    Column(modifier) {
        remarks.forEach { remark ->
            key(remark.id) {
                val text = stringResource(remark.nameRes(remark.id == selected), remark.sentences())
                Spacer(
                    Modifier.size(NodeSize).semantics {
                        contentDescription = text
                        onClick {
                            onOpen(remark.id)
                            true
                        }
                    },
                )
            }
        }
    }
}

private fun PathRemark.nameRes(selected: Boolean): Int =
    when {
        atRamp && selected -> R.string.mapa_zaznaczona_uwaga_pochylni
        atRamp -> R.string.mapa_uwaga_pochylni_wezel
        selected -> R.string.mapa_zaznaczona_uwaga
        else -> R.string.mapa_uwaga_wezel
    }

private fun PathRemark.sentences(): String = texts.joinToString(separator = " ") { it.trim().asSentence() }
