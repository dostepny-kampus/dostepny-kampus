/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val NodeSize = 1.dp

/**
 * Znak mapy dla TalkBack: identyfikator [id] i nazwa [text], np. „Blokada: schody przy wejściu, budynek A-1”.
 *
 * Wymagania: NFR-18
 */
@Immutable
public data class SignNode(val id: String, val text: String)

/** Znaki mapy [nodes] w kolejności węzłów, w klasie stabilnej dla Compose. */
@Immutable
public data class SignNames(val nodes: List<SignNode>)

/**
 * Węzły dla TalkBack: natywna mapa nie opisuje swoich znaków, więc każdy znak z [names] ma tu węzeł ze swoją nazwą.
 * Węzły nie leżą w punktach znaków i nic nie rysują. Czynność węzła woła [onOpen] z identyfikatorem znaku, jak
 * dotknięcie znaku na mapie.
 *
 * Wymagania: NFR-18, NFR-19
 */
@Composable
public fun SignNodes(names: SignNames, modifier: Modifier = Modifier, onOpen: (String) -> Unit = {}) {
    Column(modifier) {
        names.nodes.forEach { node ->
            key(node.id) {
                Spacer(
                    Modifier.size(NodeSize).semantics {
                        contentDescription = node.text
                        onClick {
                            onOpen(node.id)
                            true
                        }
                    },
                )
            }
        }
    }
}
