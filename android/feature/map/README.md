# :feature:map

## Zadanie

Mapa kampusu: budynki, wejścia i bariery na mapie, wyszukiwanie budynku, karta budynku i lista wejść.

Tekstowe listy, wyszukiwanie i arkusze stosują wspólną kolumnę w szerokim oknie; mapa zachowuje pełny obszar.
Krawędzie otworów w planie piętra używają stylu ścian pomieszczeń.
Węzły dostępności barier są umieszczone w odsłoniętej części mapy.

## Pakiety

- `feature.map` — ekran mapy kampusu, jego model widoku, nakładka z odnośnikiem OSM, wyszukiwanie i widok MapLibre.
- `feature.map.area` — wybór terenu kampusu i komunikat o pokazywanym terenie.
- `feature.map.barrier` — bariery na mapie, ich wybór, arkusz bariery ze zdjęciem i wiersz bariery wejścia.
- `feature.map.building` — karta, lista i wyszukiwanie budynków, stan wejść i bariery.
- `feature.map.building.floor` — fakty o piętrach z planów PWr na karcie budynku: grupa „Piętra”, winda i toaleta.
- `feature.map.camera` — położenie i ruch kamery mapy; kamerę zmienia jeden sterownik (ADR-0015), także
  przy synchronicznym ustawieniu pierwszego widoku. Widok mapy zgłasza dotknięte kontury i znaki.
- `feature.map.campus` — dane mapy kampusu (kontury, tereny, wejścia, punkty barier, pokazany plan piętra)
  i zaznaczenie.
- `feature.map.entrance` — arkusz wejścia po dotknięciu jego znaku na mapie i obrazy znaków wejść na mapie.
- `feature.map.navigation` — trasa ekranu mapy.
- `feature.map.overlay` — kontrolki mapy: przyciski, legenda, informacja i ramka arkuszy.
- `feature.map.path` — ścieżki dostosowane w danych mapy.
- `feature.map.plan` — plan piętra budynku po przybliżeniu mapy i arkusz znaku planu.
- `feature.map.room` — znaleziona sala: wynik pod polem szukaj, karta sali i droga z czynnościami zmiany kroku.
- `feature.map.scene` — scena mapy: zaznaczenie z trasy, wybór budynku dotknięciem i ruch kamery do pokazania
  przy zasłonięciu kartą, arkuszem albo paskiem.
- `feature.map.search` — wyniki pod polem szukaj: budynki i sale, prośba o budynek i karta „brak wyniku”; wiersz
  pola z przyciskiem terenu w niskim oknie.
- `feature.map.style` — styl mapy: warstwy i obrazy, w tym pinezka i podpis wybranego punktu.
- `feature.map.trace` — sekcje śladu systemowego (Perfetto) wokół pracy mapy.

## API

Trasa mapy w pakiecie `navigation` i ekran mapy dla `:app`.

## Zależności

- `:core:data`
- `:core:designsystem`
- `:core:geo`
- `:core:map`
- `:core:model`

## Czego moduł nie robi

Nie przyjmuje zgłoszeń i nie mierzy położenia; zgłoszenie zaczyna `:feature:capture`.

## Kiedy dodawać tutaj

Kod tego, co osoba widzi i wybiera na mapie i w karcie budynku. Wspólny element interfejsu kilku funkcji należy do `:core:designsystem`.
