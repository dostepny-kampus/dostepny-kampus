/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.tiles

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.model.CampusBounds
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import org.maplibre.android.module.http.HttpRequestUtil
import java.time.Duration
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton

private val TILE_CONNECT_TIMEOUT: Duration = Duration.ofSeconds(10)

private const val NOT_CACHED = 504

private const val TRY_LATER = 429

private const val RETRY_SECONDS = "1"

/** Nagłówek User-Agent kafelków mapy OSM, dostarczany przez aplikację do grafu Hilt. Wymagania: NFR-39 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class MapUserAgent

/**
 * Klient HTTP kafelków mapy z grafu Hilt, więc nagłówek nie zależy od kolejności startu. Powstaje z klienta
 * aplikacji [http] przez `newBuilder()` i dzieli z nim pulę połączeń. Każde żądanie ma nagłówek [userAgent].
 * Kafelki nie mają limitu całego wywołania klienta aplikacji, tylko domyślne 10 s na połączenie, jak
 * wcześniej. Token konta idzie tylko do serwera aplikacji, nie do serwera kafelków. Kafelek wektorowy w całości
 * poza prostokątami widocznych widoków idzie tylko z pamięci podręcznej; bez kopii MapLibre ponawia go za sekundę
 * (429, `Retry-After: 1`), więc kafelek terenu dodanego później dochodzi od razu.
 *
 * Wymagania: NFR-39
 *
 * @param http klient aplikacji
 * @param userAgent nagłówek User-Agent aplikacji
 */
@Singleton
public class MapTileHttp
    @Inject
    constructor(
        http: OkHttpClient,
        @MapUserAgent userAgent: String,
    ) {
        private val activeAreas = AtomicReference<Map<ViewAreas, List<CampusBounds>>>(emptyMap())

        /** Klient kafelków z pulą połączeń klienta aplikacji i domyślnymi limitami czasu OkHttp. */
        internal val client: OkHttpClient =
            http
                .newBuilder()
                .connectTimeout(TILE_CONNECT_TIMEOUT)
                .callTimeout(Duration.ZERO)
                .addInterceptor(::laterWhenOutside)
                .build()

        /**
         * Wywołania dla MapLibre z nagłówkiem User-Agent; bez regionów offline, kafelki na bieżący widok.
         *
         * Wymagania: NFR-39
         */
        public val calls: Call.Factory =
            Call.Factory { request ->
                val sent = request.newBuilder().header(name = "User-Agent", value = userAgent)
                val isBlocked = isOutside(url = request.url.toString(), areas = activeAreas.get().values.flatten())
                if (isBlocked) sent.cacheControl(CacheControl.FORCE_CACHE).tag(OutsideAreas::class.java, OutsideAreas)
                client.newCall(sent.build())
            }

        private fun laterWhenOutside(chain: Interceptor.Chain): Response {
            val isOutside = chain.request().tag(OutsideAreas::class.java) != null
            return chain.proceed(chain.request()).run {
                if (isOutside && code == NOT_CACHED) {
                    newBuilder()
                        .code(TRY_LATER)
                        .header(name = "Retry-After", value = RETRY_SECONDS)
                        .build()
                } else {
                    this
                }
            }
        }

        /** Podpina klienta kafelków do MapLibre. Wymagania: NFR-39 */
        public fun install() {
            HttpRequestUtil.setOkHttpClient(calls)
        }

        /** Tworzy rejestrację prostokątów jednego widoku mapy, początkowo ukrytego. */
        public fun newView(): ViewAreas = ViewAreas()

        /**
         * Granice jednego widoku mapy, aktualizowane na wątku interfejsu. Klient HTTP widzi tylko granice
         * widocznych widoków i odczytuje jeden stan wszystkich rejestracji dla każdego żądania.
         */
        public inner class ViewAreas {
            private var bounds: List<CampusBounds> = emptyList()
            private var isShown = false

            /** Zapisuje bieżące granice widoku, także gdy widok jest ukryty. */
            public fun update(areas: List<CampusBounds>) {
                if (bounds == areas) return
                bounds = areas.toList()
                if (isShown) publish()
            }

            /** Pokazuje bieżące granice klientowi HTTP albo wycofuje udział tego widoku. */
            public fun setVisible(isVisible: Boolean) {
                if (isShown == isVisible) return
                isShown = isVisible
                publish()
            }

            private fun publish() {
                val shown = bounds.takeIf { isShown && it.isNotEmpty() }
                activeAreas.updateAndGet { active ->
                    if (shown == null) active - this else active + (this to shown)
                }
            }
        }
    }

/** Znacznik żądania kafelka poza prostokątami widocznych widoków. */
private object OutsideAreas

/** Dostęp widoku mapy do [MapTileHttp]: widok jest obiektem, więc nie ma wstrzykiwania przez konstruktor. */
@EntryPoint
@InstallIn(SingletonComponent::class)
public interface MapTileHttpEntryPoint {
    /** Klient kafelków mapy z grafu. */
    public fun mapTileHttp(): MapTileHttp
}
