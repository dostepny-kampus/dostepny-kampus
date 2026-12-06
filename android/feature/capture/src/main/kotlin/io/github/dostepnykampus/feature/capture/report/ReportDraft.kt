/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report

import io.github.dostepnykampus.core.data.submission.sync.EditedSubmission
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.capture.report.form.ReportFloor
import io.github.dostepnykampus.feature.capture.report.form.ReportForm
import io.github.dostepnykampus.feature.capture.report.form.ReportUiState
import io.github.dostepnykampus.feature.capture.report.form.errors
import kotlinx.serialization.Serializable

/** Pola C2 wspólne dla formularza i powrotu przez C1. Stan zapisuje właściciel nawigacji. Wymagania: US7.4 */
@Serializable
class ReportDraft {
    private var saved: DraftFields? = null

    internal fun keep(state: ReportUiState, measuredFloor: ReportFloor? = null) {
        saved = DraftFields(state, measuredFloor)
    }

    internal fun restore(form: ReportForm, photos: List<PendingPhotoDraft> = emptyList()): ReportUiState =
        saved?.toUiState(form) ?: ReportUiState(form = form, photos = photos)

    /** Pliki zdjęć odłożonego szkicu; sprzątanie przy starcie ich nie usuwa. */
    fun photoPaths(): List<String> = saved?.run { photos.map(DraftPhoto::path) }.orEmpty()

    /** Usuwa pola po zakończeniu zgłoszenia lub wyjściu z C1 i C2. */
    fun clear() {
        saved = null
    }
}

@Serializable
private data class DraftPhoto(val id: String, val path: String)

@Serializable
private data class DraftEdit(val id: String, val baseVersion: Int?)

@Serializable
private data class DraftFields(
    val buildingSymbol: String?,
    val floor: ReportFloor?,
    val barrierType: BarrierType?,
    val severity: Severity?,
    val photoIds: List<String>,
    val photos: List<DraftPhoto>,
    val description: String,
    val replacesSubmissionId: String?,
    val edited: DraftEdit?,
    val isSaveAttempted: Boolean,
    val measuredFloor: ReportFloor? = null,
) {
    constructor(state: ReportUiState, measuredFloor: ReportFloor?) : this(
        buildingSymbol = state.form.place.buildingSymbol,
        floor = state.form.floor,
        barrierType = state.form.barrierType,
        severity = state.form.severity,
        photoIds = state.form.photoIds,
        photos = state.photos.map { DraftPhoto(id = it.photoId, path = it.path) },
        description = state.form.description,
        replacesSubmissionId = state.form.replacesSubmissionId,
        edited = state.form.editedSubmission?.let { DraftEdit(it.id, it.baseVersion) },
        isSaveAttempted = state.isSaveAttempted,
        measuredFloor = measuredFloor,
    )

    fun toUiState(form: ReportForm): ReportUiState {
        val restored =
            form.copy(
                floor =
                    when {
                        buildingSymbol != form.place.buildingSymbol -> form.floor
                        form.floor != null && form.floor != measuredFloor -> form.floor
                        else -> floor
                    },
                barrierType = barrierType,
                severity = severity,
                photoIds = photoIds,
                description = description,
                replacesSubmissionId = replacesSubmissionId,
                editedSubmission = edited?.let { EditedSubmission(it.id, it.baseVersion) },
            )
        return ReportUiState(
            form = restored,
            photos = photos.map { PendingPhotoDraft(photoId = it.id, path = it.path) },
            errors = if (isSaveAttempted) restored.errors() else emptyList(),
            isSaveAttempted = isSaveAttempted,
        )
    }
}
