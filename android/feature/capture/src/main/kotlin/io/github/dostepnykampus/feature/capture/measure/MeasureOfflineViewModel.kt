/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.network.NetworkStatus
import io.github.dostepnykampus.core.data.submission.sync.SyncStatusSource
import io.github.dostepnykampus.feature.capture.mine.lastSyncedAt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * Połączenie telefonu dla linii „Bez internetu” na C1.
 *
 * @property isOnline czy telefon ma internet
 * @property lastSyncedAt chwila ostatniej pełnej wysyłki kolejki; `null` przed pierwszą
 */
@Immutable
data class MeasureConnection(val isOnline: Boolean = true, val lastSyncedAt: Instant? = null)

/**
 * Stan sieci i ostatniej synchronizacji dla C1, osobno od pomiaru.
 *
 * Wymagania: US9.1, NFR-10
 */
@HiltViewModel
class MeasureOfflineViewModel
    @Inject
    constructor(
        network: NetworkStatus,
        sync: SyncStatusSource,
    ) : ViewModel() {
        /** Połączenie; do pierwszej wartości sieci telefon uchodzi za połączony. */
        val connection: StateFlow<MeasureConnection> =
            combine(network.isOnline(), sync.lastSyncedAt()) { online, synced ->
                MeasureConnection(isOnline = online, lastSyncedAt = synced)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MeasureConnection())
    }
