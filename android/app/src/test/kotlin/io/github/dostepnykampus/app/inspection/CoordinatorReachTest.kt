/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.inspection

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.HiltTestActivity
import io.github.dostepnykampus.app.HiltTestActivityRule
import io.github.dostepnykampus.app.OfflineDataFakes
import io.github.dostepnykampus.app.TestMapListChoice
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.app.navigation.AppScreen
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.di.DataModule
import io.github.dostepnykampus.core.data.map.MapListChoice
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.submission.sync.SubmissionQueue
import io.github.dostepnykampus.core.data.submission.sync.SubmissionStore
import io.github.dostepnykampus.core.data.submission.sync.SubmissionSyncScheduler
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.Account
import io.github.dostepnykampus.core.model.StaffRole
import io.github.dostepnykampus.core.network.di.NetworkModule
import io.github.dostepnykampus.core.network.inspection.InspectionProgressApi
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Singleton
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Koordynator dochodzi kliknięciami z ekranu startowego do K1 „Postęp inwentaryzacji”, C5 „Obejrzane piętra”,
 * K2 „Zaproś osobę” i K3 „Pobierz eksport”: pasek dolny, „Konto i praca”, wejście na ekran. Ekrany są prawdziwe,
 * a serwer zastępuje klient HTTP z jedną odpowiedzią postępu.
 *
 * Wymagania: US11.1, US11.3, US12.1, US13, US15.1, RO-KOO
 */
@HiltAndroidTest
@UninstallModules(NetworkModule::class, DataModule::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h800dp")
class CoordinatorReachTest {
    /** Dane bez sieci i klient HTTP odpowiadający tylko na `GET /progress`. */
    @Module(includes = [OfflineDataFakes::class])
    @InstallIn(SingletonComponent::class)
    object Fakes {
        @Provides
        @Singleton
        fun okHttp(): OkHttpClient = OkHttpClient.Builder().addInterceptor(Server).build()

        @Provides
        @Singleton
        fun catalog(): BuildingCatalogRepository = BuildingCatalogRepository(EmptyCoroutineContext) { EMPTY_GEOJSON }

        @Provides
        @Singleton
        fun serverEntrances(): ServerEntrances = ServerEntrances { emptyList() }

        @Provides
        @Singleton
        fun mapChoice(): MapListChoice = TestMapListChoice()

        @Provides
        @Singleton
        fun queue(store: SubmissionStore, sync: SubmissionSyncScheduler): SubmissionQueue =
            SubmissionQueue(
                store = store,
                subject = { "koordynator" },
                create = { _, _ -> ServerReply.Offline },
                putPhoto = { _, _, _ -> ServerReply.Offline },
                onSaved = sync::schedule,
            )

        @Provides
        @Singleton
        fun json(): Json = NetworkModule.json()

        @Provides
        @Singleton
        fun progressApi(http: OkHttpClient, json: Json): InspectionProgressApi =
            NetworkModule.inspectionProgressApi(http, json)

        @Provides
        @Singleton
        fun buildingsApi(http: OkHttpClient, json: Json) = NetworkModule.buildingsApi(http, json)

        @Provides
        @Singleton
        fun submissionsApi(http: OkHttpClient, json: Json) = NetworkModule.submissionsApi(http, json)

        @Provides
        @Singleton
        fun markerChangesApi(http: OkHttpClient, json: Json) = NetworkModule.markerChangesApi(http, json)

        @Provides
        @Singleton
        fun syncPullApi(http: OkHttpClient, json: Json) = NetworkModule.syncPullApi(http, json)

        @Provides
        @Singleton
        fun reviewApi(http: OkHttpClient, json: Json) = NetworkModule.reviewApi(http, json)

        @Provides
        @Singleton
        fun speechApi(http: OkHttpClient, json: Json) = NetworkModule.speechApi(http, json)

        @Provides
        @Singleton
        fun invitationsApi(http: OkHttpClient, json: Json) = NetworkModule.invitationsApi(http, json)

        @Provides
        @Singleton
        fun exportApi(http: OkHttpClient, json: Json) = NetworkModule.exportApi(http, json)
    }

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val activity = HiltTestActivityRule()

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Before
    fun setUp() {
        hilt.inject()
        val roles = TestRoles(Account.SignedIn(setOf(StaffRole.COORDINATOR)))
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = roles, onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) Text("V1") else AppScreen(route)
                }
            }
        }
        compose.onNodeWithText("praca", substring = true).performClick()
    }

    /** Z „Konto i praca” przez „Postęp inwentaryzacji” do K1 z budynkiem A-1. Wymagania: US11.1 */
    @Test
    fun reachesProgress() {
        compose.onNodeWithText("Postęp inwentaryzacji").performClick()
        waitForText("Otwórz")
        compose.onNodeWithText("Otwórz").assertIsDisplayed()
    }

    /** Z K1 przez „Otwórz” przy budynku do C5 „Obejrzane piętra”. Wymagania: US11.3 */
    @Test
    fun reachesMarkersFromProgress() {
        compose.onNodeWithText("Postęp inwentaryzacji").performClick()
        waitForText("Otwórz")
        compose.onNodeWithText("Otwórz").performClick()
        waitForText("Obejrzane piętra")
        compose.onNodeWithText("Obejrzane piętra").assertIsDisplayed()
    }

    /** Z „Konto i praca” przez „Zaproś osobę” do K2. Wymagania: US12.1 */
    @Test
    fun reachesInvitation() {
        compose.onNodeWithText("Zaproś osobę").performClick()
        waitForText("Adres e-mail")
        compose.onNodeWithText("Adres e-mail").assertIsDisplayed()
    }

    /** Z „Konto i praca” przez „Pobierz eksport” do K3. Wymagania: US13 */
    @Test
    fun reachesExport() {
        compose.onNodeWithText("Pobierz eksport").performClick()
        waitForText("Format pliku")
        compose.onNodeWithText("Format pliku").assertIsDisplayed()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(WAIT_MS) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private object Server : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val isProgress = request.url.encodedPath.endsWith("/progress")
            return Reply(request, if (isProgress) PROGRESS else "{}", if (isProgress) HTTP_OK else HTTP_UNAVAILABLE)
                .response
        }
    }

    private class Reply(request: Request, text: String, code: Int) {
        private val body = text.toResponseBody(JSON.toMediaType())
        val response: Response =
            Response
                .Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Serwer testowy")
                .body(body)
                .build()
    }

    private companion object {
        const val WAIT_MS = 5_000L
        const val EMPTY_GEOJSON =
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[]}"""
        const val HTTP_OK = 200
        const val HTTP_UNAVAILABLE = 503
        const val JSON = "application/json"
        const val PROGRESS =
            """[{"buildingSymbol":"A-1","detailLevel":"DETAILED","floorsTotal":5,"floorsInspected":3,
                "pendingSubmissions":2,"acceptedSubmissions":7,"entrancesTotal":4,"entrancesCheckedOnSite":1,
                "markers":[]}]"""
    }
}
