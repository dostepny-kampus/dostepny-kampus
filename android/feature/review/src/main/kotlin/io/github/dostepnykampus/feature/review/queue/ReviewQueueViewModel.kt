/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.review.ReviewQueue
import io.github.dostepnykampus.core.data.review.Reviews
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.server.isTemporary
import io.github.dostepnykampus.core.model.review.ReviewClaim
import io.github.dostepnykampus.core.model.submission.Submission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Powód nieudanego wzięcia zgłoszenia na R1. Wymagania: BR-11, BR-7, BR-8 */
enum class ClaimNotice {
    /** Zgłoszenie wziął ktoś inny; znika z listy. */
    TAKEN,

    /** Serwer nie ma jeszcze wszystkich zdjęć; zgłoszenie zostaje na liście. */
    PHOTOS_MISSING,

    /** Własne zgłoszenie (403); lista zostaje. */
    OWN,

    /** Serwer chwilowo nie przyjmuje żądań (429, 5xx); lista zostaje. */
    BUSY,
}

/** Stan ekranu R1. Wymagania: US10.4, US10.7, NFR-50 */
sealed interface ReviewQueueUiState {
    /** „Wczytujemy zgłoszenia…”. */
    data object Loading : ReviewQueueUiState

    /**
     * Kolejka z serwera.
     *
     * @property waiting zgłoszenia do wzięcia, od najdawniej wysłanego
     * @property mine zgłoszenia wzięte przez tego Weryfikatora, bez decyzji
     * @property notice powód, dla którego ostatnie wzięcie się nie udało; `null`, gdy się udało albo go nie było
     */
    data class Ready(val waiting: List<Submission>, val mine: List<Submission>, val notice: ClaimNotice? = null) :
        ReviewQueueUiState

    /** Bez internetu: kolejka jest tylko na serwerze. */
    data object Offline : ReviewQueueUiState

    /** Serwer odpowiedział błędem albo treścią spoza kontraktu. */
    data object ServerError : ReviewQueueUiState

    /** Serwer odmówił, bo osoba nie ma już roli Weryfikatora. */
    data object Forbidden : ReviewQueueUiState
}

/**
 * R1 „Zgłoszenia do sprawdzenia”: odczyt kolejki przy otwarciu i na „Spróbuj ponownie” oraz wzięcie zgłoszenia.
 *
 * Wymagania: US10.4, US10.7, BR-11, NFR-50
 *
 * @param reviews sprawdzanie zgłoszeń na serwerze
 */
@HiltViewModel
class ReviewQueueViewModel
    @Inject
    constructor(private val reviews: Reviews) : ViewModel() {
        private val current = MutableStateFlow<ReviewQueueUiState>(ReviewQueueUiState.Loading)

        /** Stan kolejki; zmienia się po otwarciu, po [refresh] i po [claim]. */
        val state: StateFlow<ReviewQueueUiState> = current

        init {
            load()
        }

        /** „Spróbuj ponownie”: czyta kolejkę od nowa. */
        fun refresh() {
            current.value = ReviewQueueUiState.Loading
            load()
        }

        /**
         * „Weź do sprawdzenia”. Zgłoszenie wzięte przez kogoś innego znika z listy z komunikatem.
         *
         * @param submissionId identyfikator zgłoszenia
         * @param onClaimed otwarcie wziętego zgłoszenia; argument to jego identyfikator
         */
        fun claim(submissionId: String, onClaimed: (String) -> Unit) {
            viewModelScope.launch {
                val reply = reviews.claim(submissionId)
                val notice = reply.claimNotice()
                val shown = current.value
                when {
                    reply is ServerReply.Ok -> claimed(reply.value, submissionId, onClaimed)
                    notice != null && shown is ReviewQueueUiState.Ready -> current.value = shown.copy(notice = notice)
                    else -> current.value = reply.failure()
                }
            }
        }

        private fun claimed(claim: ReviewClaim, submissionId: String, onClaimed: (String) -> Unit) {
            val shown = current.value
            if (shown is ReviewQueueUiState.Ready) current.value = shown.after(claim, submissionId)
            if (claim is ReviewClaim.Claimed) onClaimed(submissionId)
        }

        private fun load() {
            viewModelScope.launch {
                val reply = reviews.queue()
                current.value = if (reply is ServerReply.Ok) reply.value.toState() else reply.failure()
            }
        }

        private fun ReviewQueue.toState(): ReviewQueueUiState =
            ReviewQueueUiState.Ready(
                waiting = waiting.sortedBy { it.createdAt },
                mine = mine.sortedBy { it.createdAt },
            )

        private fun ServerReply<*>.failure(): ReviewQueueUiState =
            when (this) {
                ServerReply.Offline -> ReviewQueueUiState.Offline
                is ServerReply.Fault -> faultState(code)
                ServerReply.Missing, is ServerReply.Ok -> ReviewQueueUiState.ServerError
            }

        private fun ServerReply<*>.claimNotice(): ClaimNotice? =
            when {
                this !is ServerReply.Fault -> null
                code == FORBIDDEN -> ClaimNotice.OWN
                isTemporary -> ClaimNotice.BUSY
                else -> null
            }

        private fun faultState(code: Int): ReviewQueueUiState =
            if (code == FORBIDDEN) ReviewQueueUiState.Forbidden else ReviewQueueUiState.ServerError

        private companion object {
            const val FORBIDDEN = 403
        }
    }

internal fun ReviewQueueUiState.Ready.after(claim: ReviewClaim, submissionId: String): ReviewQueueUiState.Ready {
    val left = waiting.filterNot { it.id == submissionId }
    return when (claim) {
        is ReviewClaim.Claimed -> copy(waiting = left, mine = mine + claim.submission, notice = null)
        ReviewClaim.Taken -> copy(waiting = left, notice = ClaimNotice.TAKEN)
        ReviewClaim.PhotosMissing -> copy(notice = ClaimNotice.PHOTOS_MISSING)
    }
}
