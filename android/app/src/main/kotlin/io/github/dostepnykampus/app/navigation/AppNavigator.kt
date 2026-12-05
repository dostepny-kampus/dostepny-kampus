/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import io.github.dostepnykampus.core.data.account.RoleProvider
import io.github.dostepnykampus.core.map.camera.MapMotion
import io.github.dostepnykampus.core.model.Account
import io.github.dostepnykampus.core.model.hasStaffRole
import io.github.dostepnykampus.core.model.isSignedIn
import io.github.dostepnykampus.feature.capture.navigation.ReportPlace
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import io.github.dostepnykampus.feature.capture.report.ReportDraft
import io.github.dostepnykampus.feature.help.navigation.HelpRoute
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

/** Pozycja paska dolnego (wymagania wspólne). */
enum class TopLevel {
    /** „Mapa”: V1. */
    MAP,

    /** „Zgłoś barierę”: V4, Gość L1. */
    REPORT,

    /** „Pomoc”: V5. */
    HELP,

    /** „Konto” albo „Konto i praca”: L2, Gość L1. */
    ACCOUNT,
}

/**
 * Historia „Wstecz” przy starcie (mapa nawigacji, tabela „start, pasek dolny i »Wstecz«”): przy pierwszym
 * uruchomieniu V5 nad V1, przy kolejnym samo V1. Na dole jest zawsze V1, ekran bez „Wstecz”.
 *
 * Wymagania: US5.1
 */
fun startBackStack(firstLaunch: Boolean): List<NavKey> =
    if (firstLaunch) listOf(MapRoute(), HelpRoute(isFirstLaunch = true)) else listOf(MapRoute())

/**
 * Czy ekran [route] ma pasek nawigacji, dolny albo z boku: V1, V2, V5 i L2 tak, L1 i V4
 * nie (wymagania wspólne, wiersz „Pasek dolny na V1, V2, V5 i L2”).
 */
fun hasNavigationBar(route: NavKey): Boolean = selectedItem(route) != null

/** Pozycja paska zaznaczona na ekranie [route] albo `null`, gdy żadna nie jest zaznaczona. */
fun selectedItem(route: NavKey): TopLevel? =
    when (route) {
        is MapRoute, is BuildingRoute -> TopLevel.MAP
        is HelpRoute -> TopLevel.HELP
        AccountRoute -> TopLevel.ACCOUNT
        else -> null
    }

/**
 * Historia „Wstecz” [backStack], na dole zawsze V1. [onFirstHelpLeft] dostaje znać, gdy instrukcja z pierwszego
 * uruchomienia przestanie być na wierzchu historii dowolną drogą, także paskiem, żeby przy kolejnym starcie
 * otworzyło się V1; powtórne wywołanie nie szkodzi. [restarts] liczy powroty do pierwszego
 * ekranu sekcji na każdej pozycji historii; trzeba go zapisywać razem z historią. Każda zmiana historii idzie
 * przez [leaving], dostępne tylko dla przejść nawigatora w module `app`.
 *
 * Wymagania: US5.1
 */
sealed class NavigationHistory(
    private val backStack: MutableList<NavKey>,
    private val onFirstHelpLeft: () -> Unit,
    private val restarts: MutableList<Int>,
) {
    /** Ekran na wierzchu historii, czyli widoczny. */
    val current: NavKey
        get() = backStack.last()

    /**
     * Klucz treści wpisu na pozycji [index] historii: pozycja, liczba powrotów na niej i trasa. Ten sam ekran dwa
     * razy w historii ma dwa klucze, a powrót do pierwszego ekranu sekcji daje nowy klucz, czyli świeży stan ekranu.
     * Zaznaczenie V1 nie wchodzi do klucza: V1 żyje pod arkuszem V2 i po „Wstecz” wraca w swoim stanie.
     */
    fun contentKey(index: Int): String {
        val route = backStack[index].let { if (it is MapRoute) MapRoute() else it }
        return "$index:${restarts.getOrElse(index) { 0 }}:$route"
    }

    /**
     * „Wstecz” w nagłówku i wstecz telefonu: poprzedni ekran. Zamknięcie V2 zdejmuje z V1 zaznaczenie
     * budynku, a resztę stanu V1 zostawia. Poprzedni krok V4 dostaje dane zdjętego kroku. Na V1 fałsz,
     * wtedy aplikacja się zamyka.
     *
     * Wymagania: NFR-15, US4.8
     */
    fun back(): Boolean {
        if (backStack.size == 1) return false
        leaving {
            val left = removeAt(lastIndex)
            val previous = last()
            if (left is BuildingRoute) this[0] = MapRoute()
            if (left is ReportRoute && previous is ReportRoute) this[lastIndex] = left.copy(step = previous.step)
        }
        return true
    }

    /** „Wstecz” do poprzedniego ekranu w świeżym stanie, np. po zmianie jego danych na zdjętym ekranie. */
    fun backToFresh() {
        if (back()) restartTop()
    }

    /** V1 z wyczyszczoną historią, np. „Wróć do mapy”, „Pomiń instrukcję”, „Zacznij”, „Nie teraz”. */
    fun backToMap() {
        leaving { backStack.subList(fromIndex = 1, toIndex = backStack.size).clear() }
    }

    /** Powrót do pierwszego ekranu sekcji na wierzchu: nowy klucz treści, czyli świeży stan. */
    protected fun restartTop() {
        while (restarts.size < backStack.size) restarts += 0
        restarts[backStack.lastIndex]++
    }

    /**
     * Jedyna droga zmiany historii: pilnuje wyjścia z instrukcji i liczników powrotów, a zmianę ekranu na wierzchu
     * zapisuje w logu (DEBUG) z nazwą typu trasy, bez jej argumentów. Widoczna
     * w module `app` dla przejść nawigatora rozbitych na pliki, np. pomiaru i formularza w `CaptureTransitions.kt`.
     */
    internal fun leaving(change: MutableList<NavKey>.() -> Unit) {
        val before = current
        val isOnFirstHelp = before == FirstHelp
        backStack.change()
        while (restarts.size > backStack.size) restarts.removeAt(restarts.lastIndex)
        if (current != before) Timber.d("Ekran: %s", current::class.simpleName)
        if (isOnFirstHelp && current != FirstHelp) onFirstHelpLeft()
    }

    private companion object {
        val FirstHelp = HelpRoute(isFirstLaunch = true)
    }
}

/**
 * Dotknięcie budynku o symbolu na liście „Lista budynków”; drugi argument mówi, czy działa TalkBack. Przy zwykłej
 * czcionce V1 w widoku mapy z małą kartą V2, przy TalkBack od razu pełny ekran V2; zapamiętany wybór „Lista budynków”
 * się nie zmienia.
 *
 * Wymagania: US2.8, US3.2, NFR-19
 */
internal val openBuildingFromList: AppNavigator.(String, Boolean) -> Unit = AppNavigator::openBuilding

/**
 * Przejścia między ekranami (mapa nawigacji: tabele „start, pasek dolny i »Wstecz«”, „Gość i Odwiedzający” oraz
 * „logowanie i konto”). Konto z [roles] wybiera cel: Gość trafia do L1 zamiast V4 i L2.
 * [onChooseMap] zapisuje widok mapy na V1 po „Pokaż budynek na mapie” i po
 * „Pokaż wejście na mapie”.
 *
 * Wymagania: US14, US14.2, US2.9, US2.1
 */
class AppNavigator(
    backStack: MutableList<NavKey>,
    private val roles: RoleProvider,
    onFirstHelpLeft: () -> Unit = {},
    restarts: MutableList<Int> = mutableListOf(),
    private val onChooseMap: () -> Unit = {},
    internal val reportDraft: ReportDraft = ReportDraft(),
) : NavigationHistory(backStack, onFirstHelpLeft, restarts) {
    /** Czy powrót do własnych zgłoszeń nastąpił po zapisie formularza albo oznaczenia wejścia. */
    internal var hasJustSavedReport by mutableStateOf(false)

    /** Czy zapisane właśnie zgłoszenie to usunięcie bariery (C7). */
    internal var hasJustSavedRemoval by mutableStateOf(false)

    /** Ruchy mapy V1 do budynku, z których karta V2 bierze czas wjazdu. Wymagania: NFR-56 */
    internal val mapMotion: MapMotion = MapMotion()

    /** V2 z wysokością i przewinięciem z chwili, gdy ostatnio zeszła z ekranu; `null`, zanim jakaś zeszła. */
    internal var keptCard: BuildingRoute? = null

    /** Konto osoby do obserwowania przez ekrany; zmienia się po zalogowaniu i wylogowaniu. */
    internal val account: StateFlow<Account>
        get() = roles.account

    internal val isSignedIn: Boolean
        get() = roles.account.value.isSignedIn

    internal val hasWork: Boolean
        get() = roles.account.value.hasStaffRole

    /**
     * Pozycja [item] paska: „Mapa” wraca do V1, inna otwiera swój ekran nad bieżącym. Ponowne dotknięcie wybranej
     * pozycji wraca do pierwszego ekranu sekcji w postaci jak po wejściu; „Mapa” niczego wtedy nie zamyka.
     *
     * Wymagania: NFR-15
     */
    fun open(item: TopLevel) {
        if (selectedItem(current) == item) {
            if (item != TopLevel.MAP) restartTop()
            return
        }
        when (item) {
            TopLevel.MAP -> backToMap()
            TopLevel.REPORT -> report()
            TopLevel.HELP -> leaving { add(HelpRoute()) }
            TopLevel.ACCOUNT -> leaving { add(if (isSignedIn) AccountRoute else SignInRoute(isForReport = false)) }
        }
    }

    /**
     * V1 → V2 budynku [symbol]; „Wstecz” z V2 wraca do V1 bez zaznaczenia budynku. Dotknięcie
     * innego budynku przy otwartym arkuszu V2 zastępuje V2, więc „Wstecz” dalej wraca prosto do V1.
     * [isDirect] otwiera V2 od razu na pełnym ekranie, bez małej karty.
     *
     * Wymagania: US2.8, NFR-19
     */
    fun openBuilding(symbol: String, isDirect: Boolean = false) {
        openCard(BuildingRoute(symbol, isDirect))
    }

    /** V1 → V2 [card] z jej wysokością i przewinięciem, jak [openBuilding]. Wymagania: US2.8 */
    internal fun openCard(card: BuildingRoute) {
        leaving {
            subList(fromIndex = 1, toIndex = size).clear()
            this[0] = MapRoute(MapFocus.Building(card.symbol))
            add(card)
        }
    }

    /**
     * V1 z zaznaczonym [focus] i wyczyszczoną historią: „Pokaż na mapie”, „Pokaż wejście na mapie”.
     * Budynek i wejście wybierają też widok mapy na V1.
     *
     * Wymagania: US2.1, BR-25
     */
    fun showOnMap(focus: MapFocus?) {
        if (focus != null) onChooseMap()
        leaving {
            subList(fromIndex = 1, toIndex = size).clear()
            this[0] = MapRoute(focus)
        }
    }

    /**
     * „Zgłoś barierę”, także przy wejściu [entranceId] albo obiekcie planu [place]: V4 krok 1, a Gość najpierw L1.
     *
     * Wymagania: US4, US4.6, US14.2
     */
    fun report(entranceId: String? = null, place: ReportPlace? = null) {
        val route =
            if (isSignedIn) {
                ReportRoute(entranceId = entranceId, place = place)
            } else {
                SignInRoute(isForReport = true, entranceId = entranceId, spot = place)
            }
        leaving { add(route) }
    }

    /**
     * Następny krok V4: „Dalej” po zdjęciu, wybór grupy albo piętra. [filled] to bieżący krok
     * z jego danymi; zostaje w historii, więc „Wstecz” wraca do kroku ze zdjęciem i grupą.
     *
     * Wymagania: US4.1, US4.3, US4.5, US4.8
     */
    fun nextReportStep(filled: ReportRoute? = null) {
        val route = (current as? ReportRoute)?.takeIf { it.step < ReportStep.SEND } ?: return
        val done = filled?.copy(step = route.step) ?: route
        leaving {
            this[lastIndex] = done
            add(done.copy(step = ReportStep.entries[route.step.ordinal + 1]))
        }
    }

    /**
     * „Wyślij”: potwierdzenie zamiast kroków V4, więc „Wstecz” prowadzi na ekran sprzed V4 (P2).
     * [isSavedOffline]: zapis bez internetu, potwierdzenie mówi, że zdjęcie wyśle się samo.
     *
     * Wymagania: US4.4, US4.2
     */
    fun reportSent(isSavedOffline: Boolean = false) {
        if (current !is ReportRoute) return
        leaving {
            dropReport()
            add(ReportRoute(step = ReportStep.SENT, isSavedOffline = isSavedOffline))
        }
    }

    /** „Tak, zrezygnuj” po „Wstecz” z kroku 1: ekran sprzed V4, zgłoszenie nie powstaje. Wymagania: UC7 */
    fun leaveReport() {
        leaving { dropReport() }
    }

    /**
     * Po zalogowaniu na L1: V4 krok 1 z wejściem albo obiektem wybranym przed L1 albo L2 (P3).
     *
     * Wymagania: US14.2, UC7
     */
    fun signedIn() {
        val route = current as? SignInRoute ?: return
        leaving {
            removeAt(lastIndex)
            add(
                if (route.isForReport) {
                    ReportRoute(entranceId = route.entranceId, place = route.spot)
                } else {
                    AccountRoute
                },
            )
        }
    }

    /** „Wyloguj się” na L2: konto wraca do Gościa, a aplikacja otwiera V1. Wymagania: US14.4 */
    fun signOut() {
        roles.signOut()
        backToMap()
    }

    private fun MutableList<NavKey>.dropReport() {
        while (last() is ReportRoute) removeAt(lastIndex)
    }
}
