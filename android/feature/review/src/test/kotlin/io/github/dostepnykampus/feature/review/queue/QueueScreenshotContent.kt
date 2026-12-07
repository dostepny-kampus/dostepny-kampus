/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

package io.github.dostepnykampus.feature.review.queue

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.submission.SubmissionStatus

/** Ustawia R1 z dwoma zgłoszeniami w kolejce i jednym wziętym, w motywie aplikacji, bez reakcji na przyciski. */
internal fun ComposeContentTestRule.setQueueContent() {
    val state =
        ReviewQueueUiState.Ready(
            waiting = listOf(queued(id = "a", day = 27), queued(id = "b", day = 28)),
            mine = listOf(queued(id = "c", day = 26).copy(status = SubmissionStatus.IN_REVIEW)),
        )
    setContent {
        DostepnyKampusTheme {
            ReviewQueueContent(state = state, onBack = {}, onOpen = {}, onClaim = {}, onRetry = {})
        }
    }
}
