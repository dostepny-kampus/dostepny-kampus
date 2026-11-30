/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.sync

import io.github.dostepnykampus.core.database.submission.OwnSubmissionDao
import io.github.dostepnykampus.core.database.submission.OwnSubmissionEntity
import io.github.dostepnykampus.core.database.submission.OwnSubmissionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Historia własnych zgłoszeń w pamięci, jak w testach Room. */
internal class FakeHistory : OwnSubmissionDao {
    val rows = mutableMapOf<String, OwnSubmissionEntity>()

    override fun observe(owner: String): Flow<List<OwnSubmissionEntity>> =
        flow { emit(rows.values.filter { it.ownerSub == owner }.sortedByDescending { it.savedAtMillis }) }

    override suspend fun save(submission: OwnSubmissionEntity) {
        rows[submission.id] = submission
    }

    override suspend fun find(id: String): OwnSubmissionEntity? = rows[id]

    override suspend fun saveVersion(id: String, version: Int) {
        rows.computeIfPresent(id) { _, row -> row.copy(serverVersion = version) }
    }

    override suspend fun markSent(id: String) {
        rows.computeIfPresent(id) { _, row ->
            row.copy(state = OwnSubmissionState.SENT, refusalCode = null, refusalProblem = null)
        }
    }

    override suspend fun markRefused(id: String, code: Int?, problem: String?) {
        rows.computeIfPresent(id) { _, row ->
            row.copy(state = OwnSubmissionState.REFUSED, refusalCode = code, refusalProblem = problem)
        }
    }

    override suspend fun undecidedContents(): List<String> =
        rows.values
            .filter { it.serverStatus != "ACCEPTED" && it.serverStatus != "ARCHIVED" }
            .mapNotNull { it.contentJson }

    override suspend fun saveServerStatus(id: String, status: String, reason: String?, version: Int) {
        rows.computeIfPresent(id) { _, row ->
            row.copy(serverStatus = status, rejectionReason = reason, serverVersion = version)
        }
    }
}
