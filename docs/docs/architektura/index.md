# Architektura

Ta część pokazuje, z czego składa się system i dlaczego wybraliśmy takie rozwiązania. Diagramy są w notacji C4 [1] i powstają z biblioteki C4-PlantUML [2], decyzje w formacie MADR [3].

| Strona | Co pokazuje |
| --- | --- |
| [Kontekst systemu](kontekst.md) | role i systemy zewnętrzne wokół systemu (C4, poziom 1) |
| [Kontenery](kontenery.md) | aplikację, serwer, bazy danych, Usługę logowania i połączenia między nimi (C4, poziom 2) |
| [Struktura modułów](moduly.md) | moduły serwera i aplikacji, ich granice i kontrole, które ich pilnują |
| [Opisy w kodzie](opisy-w-kodzie.md) | co wolno pisać w KDoc i Javadoc i które kontrole tego pilnują |

## Decyzje architektoniczne

| ADR | Decyzja | Decyzje projektu |
| --- | --- | --- |
| [ADR-0001](decyzje/0001-stos-technologiczny.md) | Kotlin i Jetpack Compose, Spring Boot na Java 25, PostgreSQL z PostGIS | nr 2, 3, 28, 45 |
| [ADR-0002](decyzje/0002-monorepo.md) | jedno repozytorium dla kontraktu, serwera, aplikacji, danych i dokumentacji | nr 4, 5, 40 |
| [ADR-0003](decyzje/0003-keycloak.md) | konta, role i logowanie w Keycloak | nr 7 |
| [ADR-0004](decyzje/0004-gotowe-reguly-i-biblioteki.md) | tylko gotowe zestawy reguł jakości i dojrzałe biblioteki | nr 8, 22, 35, 41, 46 |
| [ADR-0005](decyzje/0005-mapa-offline.md) | mapa MapLibre bez sieci: kontury z OpenStreetMap, podkład tylko online | nr 14, 27 |
| [ADR-0006](decyzje/0006-dane-pwr-o-pomieszczeniach.md) | plany pięter PWr importuje serwer, w repozytorium ich nie ma | nr 15, 17, 44 |
| [ADR-0007](decyzje/0007-hilt-i-mvvm.md) | zależności z Hilt, stan ekranu w ViewModel z jednym `UiState` | nr 97, 100 |
| [ADR-0008](decyzje/0008-import-budynkow.md) | budynki z pliku konturów OSM w bazie serwera przez powtarzalną migrację Java we Flyway | — |
| [ADR-0009](decyzje/0009-magazyn-zdjec.md) | zdjęcia zgłoszeń w RustFS przez S3 zamiast MinIO bez obrazów | — |
| [ADR-0010](decyzje/0010-testy-mutacyjne.md) | testy mutacyjne dziedziny serwera w PIT przed scaleniem, wyjątek od ADR-0004 dla wtyczki JUnit | — |
| [ADR-0011](decyzje/0011-modularny-monolit.md) | modularny monolit: pakiety według tematów, wejście do modułu przez pakiet `api`, słownik tematów | — |
| [ADR-0012](decyzje/0012-import-planow-pieter.md) | plany pięter PWr importowane ręcznie poleceniem serwera, budynki z pliku automatycznie przy starcie | nr 17 |
| [ADR-0013](decyzje/0013-logi-aplikacji-i-serwera.md) | Timber w aplikacji, SLF4J z identyfikatorem żądania na serwerze, logi tylko na granicach i bez danych osobowych | — |
| [ADR-0014](decyzje/0014-podklad-wektorowy.md) | podkład mapy z kafelków wektorowych OpenFreeMap w kolorach tokenów zamiast rastra OSM, zastępuje część ADR-0005 | — |
| [ADR-0015](decyzje/0015-sterownik-kamery.md) | jeden sterownik kamery mapy: ruch, dopełnienie i granice przez jedno miejsce, „ostatni wygrywa”, karta za postępem kamery | — |
| [ADR-0016](decyzje/0016-model-zdarzen-kamery.md) | model zdarzeń kamery mapy: polecenie ruchu z numerem czynności, jedna geometria mapy, oczekiwanie na pomiar karty, uzupełnia ADR-0015 | — |
| [ADR-0017](decyzje/0017-kamera-bez-dopelnienia.md) | kamera mapy bez dopełnienia: ruch podaje punkt i zasłonięte krawędzie, jedno przeliczenie, zastępuje punkt ADR-0015 o dopełnieniu | — |
| [ADR-0018](decyzje/0018-silnik-dialogu-na-serwerze.md) | silnik dialogu głosowego na serwerze (NLU, 3-strefowy grounding, emocje, normalizator TTS) i cienki klient Android z arkuszem `VoiceSheet` | — |
| [ADR-0019](decyzje/0019-atrybucja-w-rogu-mapy.md) | podpis „© OpenMapTiles · © OpenStreetMap” w rogu każdej mapy, dwa odnośniki, zastępuje punkt ADR-0014 o atrybucji | — |

ADR nie zmieniamy po przyjęciu. Nową decyzję zapisujemy kolejnym numerem ze statusem „zastępuje ADR-…”.

## Źródła

1. [Model C4](https://c4model.com/)
2. [C4-PlantUML — biblioteka diagramów C4](https://github.com/plantuml-stdlib/C4-PlantUML)
3. [MADR — Markdown Architectural Decision Records](https://adr.github.io/madr/)
