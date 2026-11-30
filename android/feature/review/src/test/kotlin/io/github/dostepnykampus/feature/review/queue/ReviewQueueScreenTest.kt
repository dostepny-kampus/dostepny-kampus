/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.submission.SubmissionStatus
import io.github.dostepnykampus.feature.review.navigation.ReviewDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R1 „Zgłoszenia do sprawdzenia”: pozycje kolejki, „Wzięte przeze mnie” z „Otwórz”, „Weź do sprawdzenia”,
 * pusta kolejka, wczytywanie, zgłoszenie zajęte, brak sieci i brak uprawnień.
 *
 * Wymagania: US10.4, US10.7, BR-11, NFR-50
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ReviewQueueScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private val claimed = mutableListOf<String>()
    private var retries = 0

    @Test
    fun showsQueueItem() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = emptyList()))
        listOf("Do sprawdzenia", "Próg", "Budynek C-13", "Zgłoszenie z pomiaru", "Wysłane 27.10.2026").forEach { text ->
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        compose.onNodeWithText("Weź do sprawdzenia").performClick()
        assertEquals("wzięcie zgłoszenia z kolejki", listOf(WAITING.id), claimed)
    }

    /** TalkBack czyta „Weź do sprawdzenia” z typem bariery po dwukropku. Wymagania: NFR-18 */
    @Test
    fun namesClaimWithType() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = emptyList()))
        compose.onNodeWithContentDescription("Weź do sprawdzenia: Próg").assertIsDisplayed()
    }

    @Test
    fun opensMine() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = listOf(MINE)))
        compose.onNodeWithText("Wzięte przeze mnie").assertIsDisplayed()
        compose.onNodeWithText("Otwórz").performClick()
        assertEquals("otwarcie wziętego zgłoszenia", listOf(MINE.id), opened)
    }

    /** „Weź do sprawdzenia” i „Otwórz” to czynności karty szerokie jak napis, węższe niż treść karty. */
    @Test
    fun keepsCardActionsCompact() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = listOf(MINE)))
        listOf("Weź do sprawdzenia", "Otwórz").forEach { label ->
            val bounds = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue("„$label” ma być węższe niż treść karty: $bounds", (bounds.right - bounds.left).value < CONTENT)
        }
    }

    @Test
    fun showsEmptyQueue() {
        show(ReviewQueueUiState.Ready(waiting = emptyList(), mine = emptyList()))
        compose.onNodeWithText("Nie ma zgłoszeń do sprawdzenia. Zajrzyj tu później.").assertIsDisplayed()
    }

    @Test
    fun showsTakenNotice() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = emptyList(), refusal = ClaimRefusal.TAKEN))
        compose.onNodeWithText("Ktoś inny wziął już to zgłoszenie.").assertIsDisplayed()
        compose.onNodeWithText("Wybierz inne.").assertIsDisplayed()
    }

    /** 403 przy wzięciu: komunikat o własnym zgłoszeniu nad listą, lista zostaje. Wymagania: BR-4 */
    @Test
    fun showsOwnSubmissionNotice() {
        assertRefusal(
            refusal = ClaimRefusal.OWN,
            title = "To Twoje zgłoszenie.",
            message = "Własne zgłoszenia sprawdza inny Weryfikator. Wybierz inne.",
        )
    }

    /** 429 przy wzięciu: komunikat „za chwilę” nad listą, lista zostaje. Wymagania: NFR-34 */
    @Test
    fun showsTryLaterNotice() {
        assertRefusal(
            refusal = ClaimRefusal.TRY_LATER,
            title = "Nie udało się wziąć zgłoszenia.",
            message = "Serwer ma teraz dużo zapytań. Spróbuj ponownie za chwilę.",
        )
    }

    private fun assertRefusal(refusal: ClaimRefusal, title: String, message: String) {
        show(refused(refusal))
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText(message).assertIsDisplayed()
        compose.onNodeWithText("Weź do sprawdzenia").assertIsDisplayed()
    }

    private fun refused(refusal: ClaimRefusal): ReviewQueueUiState =
        ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = emptyList(), refusal = refusal)

    /**
     * Wiersz: R1 po przyjęciu albo odrzuceniu zgłoszenia na R2, nad listą komunikat z fokusem, więc TalkBack czyta go
     * od razu.
     *
     * Wymagania: UC14, NFR-18
     */
    @Test
    fun focusesDecisionMessage() {
        show(ReviewQueueUiState.Ready(waiting = listOf(WAITING), mine = emptyList()), decided = ReviewDecision.ACCEPTED)
        compose.onNode(hasText("Zgłoszenie przyjęte.") and isFocused()).assertIsDisplayed()
        val message = compose.onNodeWithText("Zgłoszenie przyjęte.").getUnclippedBoundsInRoot()
        val heading = compose.onNodeWithText("Do sprawdzenia").getUnclippedBoundsInRoot()
        assertTrue("komunikat nad listą", message.bottom <= heading.top)
    }

    /** Wiersz: R1 po odrzuceniu na R2. Wymagania: UC14 */
    @Test
    fun showsRejection() {
        show(ReviewQueueUiState.Ready(waiting = emptyList(), mine = emptyList()), decided = ReviewDecision.REJECTED)
        compose.onNodeWithText("Zgłoszenie odrzucone.").assertIsDisplayed()
    }

    @Test
    fun showsLoading() {
        show(ReviewQueueUiState.Loading)
        compose.onNodeWithText("Wczytujemy zgłoszenia…").assertIsDisplayed()
    }

    @Test
    fun retriesWhenOffline() {
        show(ReviewQueueUiState.Offline)
        compose.onNodeWithText("Spróbuj ponownie").performClick()
        assertEquals("ponowny odczyt", 1, retries)
    }

    @Test
    fun forbiddenLeadsBack() {
        var backs = 0
        show(ReviewQueueUiState.Forbidden, onBack = { backs++ })
        compose.onNodeWithText("Wróć do mapy").performClick()
        assertEquals("powrót bez uprawnień", 1, backs)
    }

    private fun show(state: ReviewQueueUiState, onBack: () -> Unit = {}, decided: ReviewDecision? = null) {
        compose.setContent {
            DostepnyKampusTheme {
                ReviewQueueContent(
                    state = state,
                    onBack = onBack,
                    onOpen = { opened += it },
                    onClaim = { claimed += it },
                    onRetry = { retries++ },
                    decided = decided,
                )
            }
        }
    }

    private companion object {
        const val CONTENT = 296f

        val WAITING = queued(id = "a", day = 27)
        val MINE = queued(id = "b", day = 26).copy(status = SubmissionStatus.IN_REVIEW)
    }
}
