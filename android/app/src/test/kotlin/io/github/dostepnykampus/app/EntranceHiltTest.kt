/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.data.account.AccountSession
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.di.DataModule
import io.github.dostepnykampus.core.data.map.MapListChoice
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.submission.sync.SubmissionQueue
import io.github.dostepnykampus.core.data.submission.sync.SubmissionStore
import io.github.dostepnykampus.core.data.submission.sync.SubmissionSyncScheduler
import io.github.dostepnykampus.core.model.StaffRole
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.EmptyCoroutineContext

private const val CATALOG =
    """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[""" +
        """{"type":"Feature","properties":{"kind":"building","symbols":["A-1"],"display_name":"Budynek testowy",""" +
        """"osm_id":"way/1"},"geometry":{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,1],[0,0]]]}},""" +
        """{"type":"Feature","properties":{"kind":"entrance","symbols":["A-1"],"osm_id":"node/10",""" +
        """"entrance":"yes","ref":"Wejście dostosowane","wheelchair":"yes"},""" +
        """"geometry":{"type":"Point","coordinates":[0.2,0.3]}}]}"""

/**
 * „Pokaż wejście na mapie” przez prawdziwe `AppScreen` i graf Hilt: V2, V1 z nazwą zaznaczonego wejścia dla
 * TalkBack. Dane są w pamięci, bo katalog w zasobach nie ma wejść dostępnych.
 *
 * Wymagania: US3.3, NFR-18
 */
@HiltAndroidTest
@UninstallModules(DataModule::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h800dp")
class EntranceHiltTest {
    /** Źródła danych z pamięci zamiast `DataModule`; katalog „Budynek testowy” nie jest danymi PWr. */
    @Module(includes = [OfflineDataFakes::class])
    @InstallIn(SingletonComponent::class)
    object Fakes {
        @Provides
        @Singleton
        fun catalog(): BuildingCatalogRepository = BuildingCatalogRepository(EmptyCoroutineContext) { CATALOG }

        @Provides
        @Singleton
        fun serverEntrances(): ServerEntrances = ServerEntrances { emptyList() }

        @Provides
        @Singleton
        fun mapChoice(): MapListChoice = TestMapListChoice().apply { savedChoice.value = true }

        @Provides
        @Singleton
        fun queue(store: SubmissionStore, sync: SubmissionSyncScheduler): SubmissionQueue =
            SubmissionQueue(
                store = store,
                subject = { "konto-testowe" },
                create = { _, _ -> ServerReply.Offline },
                putPhoto = { _, _, _ -> ServerReply.Offline },
                onSaved = sync::schedule,
            )
    }

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @Inject lateinit var session: AccountSession

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun talkBackOn() {
        hilt.inject()
        shadowOf(compose.activity.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitForIdle()
        compose.onAllNodes(matcher).onFirst().assertExists()
    }

    /**
     * Wiersz: V1 lista, budynek → V2 od razu na cały ekran → „Pokaż wejście na mapie” → arkusz wejścia na cały ekran;
     *   po „Zamknij” V1 bez pinezki, więc TalkBack nie czyta już zaznaczonego wejścia.
     *
     * Wymagania: US3.3, NFR-18, NFR-19
     */
    @Test
    fun selectsEntranceThroughHilt() {
        waitFor(ListedA1)
        compose.onNode(ListedA1).performClick()
        waitFor(hasText("Pokaż wejście na mapie"))
        compose.onAllNodes(hasText("Pokaż wejście na mapie")).onFirst().performClick()
        waitFor(hasText("Wejście"))
        compose.onNode(hasText("Zamknij")).performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Zamknij")).assertDoesNotExist()
        compose.onNode(hasContentDescription("Zaznaczone wejście", substring = true)).assertDoesNotExist()
    }

    /**
     * Gość: pasek dolny, „Zgłoś barierę” → L1 „Konto” z prośbą o zalogowanie.
     *
     * Wymagania: US14.1, RO-GOS
     */
    @Test
    fun guestReachesSignInFromBar() {
        compose.onNode(hasText("Zgłoś barierę")).performClick()
        waitFor(hasText("Aby zgłosić barierę, potrzebne jest konto."))
    }

    /**
     * Każda rola z wymagań ekranów dochodzi z V1 kliknięciami do V2 i do V5 „Pomoc”, a role z V4 także do zgłoszenia
     * szybkiego (krok 1).
     *
     * Wymagania: US2, US16.1, US18, RO-ODW, RO-ZBI, RO-WER, RO-KOO
     */
    @Test
    fun visitorReachesScreens() = reachesScreens()

    @Test
    fun collectorReachesScreens() = reachesScreens(StaffRole.COLLECTOR)

    @Test
    fun verifierReachesScreens() = reachesScreens(StaffRole.VERIFIER)

    @Test
    fun coordinatorReachesScreens() = reachesScreens(StaffRole.COORDINATOR)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun reachesScreens(vararg staff: StaffRole) {
        val names = staff.joinToString(separator = ",") { "\"${it.name}\"" }
        val claims = """{"sub":"rola","realm_access":{"roles":[$names]}}"""
        val token = "e30.${Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toByteArray())}.e30"
        runBlocking { session.signIn(token) }
        waitFor(ListedA1)
        compose.onNode(ListedA1).performClick()
        waitFor(hasText("Pokaż wejście na mapie"))
        back()
        waitFor(hasText("Pomoc"))
        compose.onNode(hasText("Pomoc")).performClick()
        waitFor(hasText("Jak korzystać z", substring = true))
        back()
        waitFor(hasText("Zgłoś barierę"))
        compose.onNode(hasText("Zgłoś barierę")).performClick()
        waitFor(hasText("Pozwól na lokalizację"))
    }
}
