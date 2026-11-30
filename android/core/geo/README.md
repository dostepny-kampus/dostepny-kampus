# :core:geo

## Zadanie

Geometria kampusu: obszary, odległości, wyszukiwanie i dopasowanie budynku do pozycji, odcinek ścieżki przy punkcie.

## Pakiety

- `core.geo` — geometria GeoJSON, tereny kampusu i punkt podpisu obszaru.
- `core.geo.building` — odczyt katalogu budynków, budynek dla punktu, odległość do wejścia i wyszukiwanie budynków.
- `core.geo.path` — odcinek ścieżki dostosowanej najbliższy punktowi, np. barierze, w promieniu `PATH_REACH_METERS`.

## API

Funkcje i typy w pakiecie `core.geo`, m.in. `LocateResult`, `SearchBuildings`, `CampusAreas`, parser katalogu budynków.

## Zależności

- `:core:model`

## Czego moduł nie robi

Nie zna Androida, sieci ani bazy; liczy tylko na danych, które dostanie.

## Kiedy dodawać tutaj

Obliczenie geometryczne albo odczyt GeoJSON potrzebny w więcej niż jednym module. Rysowanie mapy należy do `:feature:map`.
