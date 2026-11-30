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
import io.github.dostepnykampus.core.model.review.ReviewClaim
import io.github.dostepnykampus.core.model.submission.Submission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Stan ekranu R1. Wymagania: US10.4, US10.7, NFR-50 */
sealed interface ReviewQueueUiState {
    /** „Wczytujemy zgłoszenia…”. */
    data object Loading : ReviewQueueUiState

    /**
     * Kolejka z serwera.
     *
     * @property waiting zgłoszenia do wzięcia, od najdawniej wysłanego
     * @property mine zgłoszenia wzięte przez tego Weryfikatora, bez decyzji
     * @property refusal dlaczego ostatnie wzięcie się nie udało; `null`, gdy się udało albo go nie było
     */
    data class Ready(val waiting: List<Submission>, val mine: List<Submission>, val refusal: ClaimRefusal? = null) :
        ReviewQueueUiState

    /** Bez internetu: kolejka jest tylko na serwerze. */
    data object Offline : ReviewQueueUiState

    /** Serwer odpowiedział błędem albo treścią spoza kontraktu. */
    data object ServerError : ReviewQueueUiState

    /** Serwer odmówił, bo osoba nie ma już roli Weryfikatora. */
    data object Forbidden : ReviewQueueUiState
}

/**
 * Odmowa wzięcia jednego zgłoszenia z R1. Lista zostaje, a komunikat mówi tylko o tym zgłoszeniu.
 *
 * Wymagania: BR-4, BR-11, NFR-34, BR-7, BR-8
 */
enum class ClaimRefusal {
    /** Zgłoszenie wziął już ktoś inny; znika z listy. */
    TAKEN,

    /** To własne zgłoszenie Weryfikatora (403); znika z listy, bo własnych się nie sprawdza. */
    OWN,

    /** Serwer ogranicza zapytania (429); zgłoszenie zostaje na liście do ponownej próby. */
    TRY_LATER,

    /** Serwer nie ma jeszcze wszystkich zdjęć zgłoszenia; zostaje na liście do późniejszej próby. */
    PHOTOS_MISSING,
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
         * „Weź do sprawdzenia”. Zgłoszenie wzięte przez kogoś innego albo własne znika z listy z komunikatem, a przy
         * limicie zapytań zostaje z komunikatem; pozostałe błędy zastępują ekran.
         *
         * @param submissionId identyfikator zgłoszenia
         * @param onClaimed otwarcie wziętego zgłoszenia; argument to jego identyfikator
         */
        fun claim(submissionId: String, onClaimed: (String) -> Unit) {
            viewModelScope.launch {
                val reply = reviews.claim(submissionId)
                if (reply is ServerReply.Ok) {
                    claimed(reply.value, submissionId, onClaimed)
                } else {
                    current.value = refusedState(reply, submissionId)
                }
            }
        }

        private fun claimed(claim: ReviewClaim, submissionId: String, onClaimed: (String) -> Unit) {
            val shown = current.value
            if (shown is ReviewQueueUiState.Ready) current.value = shown.after(claim, submissionId)
            if (claim is ReviewClaim.Claimed) onClaimed(submissionId)
        }

        private fun refusedState(reply: ServerReply<*>, submissionId: String): ReviewQueueUiState {
            val shown = current.value
            val refusal = (reply as? ServerReply.Fault)?.let { claimRefusalOf(it.code) }
            return if (refusal != null && shown is ReviewQueueUiState.Ready) {
                shown.refused(refusal, submissionId)
            } else {
                reply.failure()
            }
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

        private fun faultState(code: Int): ReviewQueueUiState =
            if (code == FORBIDDEN) ReviewQueueUiState.Forbidden else ReviewQueueUiState.ServerError

        private companion object {
            const val FORBIDDEN = 403
            const val TOO_MANY_REQUESTS = 429

            fun claimRefusalOf(code: Int): ClaimRefusal? =
                when (code) {
                    FORBIDDEN -> ClaimRefusal.OWN
                    TOO_MANY_REQUESTS -> ClaimRefusal.TRY_LATER
                    else -> null
                }
        }
    }

internal fun ReviewQueueUiState.Ready.after(claim: ReviewClaim, submissionId: String): ReviewQueueUiState.Ready {
    val left = waiting.filterNot { it.id == submissionId }
    return when (claim) {
        is ReviewClaim.Claimed -> copy(waiting = left, mine = mine + claim.submission, refusal = null)
        ReviewClaim.Taken -> refused(ClaimRefusal.TAKEN, submissionId)
        ReviewClaim.PhotosMissing -> refused(ClaimRefusal.PHOTOS_MISSING, submissionId)
    }
}

/** Lista po odmowie [refusal] wzięcia [submissionId]: zajęte i własne znika, przy ponownej próbie zostaje. */
internal fun ReviewQueueUiState.Ready.refused(refusal: ClaimRefusal, submissionId: String): ReviewQueueUiState.Ready {
    val left = if (refusal.isRetried) waiting else waiting.filterNot { it.id == submissionId }
    return copy(waiting = left, refusal = refusal)
}

private val ClaimRefusal.isRetried: Boolean
    get() = this == ClaimRefusal.TRY_LATER || this == ClaimRefusal.PHOTOS_MISSING
