# :core:map

## Zadanie

Mapa kampusu MapLibre wspólna dla ekranów z mapą.

## Pakiety

- `core.map` — wczytanie biblioteki natywnej MapLibre i mapa kampusu w ramce ekranu.
- `core.map.camera` — widok mapy i jego granice: środek i powiększenie, wolna część mapy, granice terenu, przesunięcie strzałkami, rzut Merkatora oraz ruch kamery do widoku (`CameraTransition`: przesunięcie albo przelot, czas z drogi i skali animacji, dopasowanie konturu budynku), krawędzie zasłonięte arkuszem i paskiem (`MapInset`, `CoveredEdges`), stan ruchu dla elementów nad mapą (`MapMotion`), jedyny sterownik kamery mapy (`CameraController` nad portem `CameraPort`) i linie logu kamery.
- `core.map.overlay` — elementy nad mapą: układ przycisków mapy, przyciski przesunięcia i powiększenia (`MapControls`), okrągły przycisk mapy z ikonami, przycisk „ⓘ” z panelem ekranu, podpis OpenStreetMap i węzły znaków dla TalkBack.
- `core.map.style` — budowa stylu mapy w JSON: warstwy, wyrażenia, ścieżki dostosowane i punkty mapy w ramce.
- `core.map.tiles` — klient HTTP kafelków podkładu z nagłówkiem User-Agent aplikacji; kafelki poza prostokątami terenów widocznych map tylko z pamięci podręcznej.

## API

Wczytanie biblioteki natywnej (`rememberNativeMap`, `MapView.BindLifecycle`), funkcje budowy stylu MapLibre w JSON, widok mapy z granicami (`MapCamera`, `MapLimits`, `FreeMap`, `PanDirection`), ruch kamery do widoku (`CameraTransition`, `CameraMotion`, `cameraTransition`, `travel`, `areaMove`, `placed`, `MapInset`, `CoveredEdges`, `MapMotion`, `CameraController`, `CameraPort`, `CameraEvents`, `CameraMoveState`), mapę kampusu w ramce ekranu (`FrameMap`, `toCamera`, `toUpdate`, `frameColors`, kontury `frameBuildings`, odcinki ścieżek `framePaths`, obszar kafelków `CAMPUS_TILE_AREA`), punkty ze znakami i kamerę obejmującą je (`FramePoint`, `FrameSigns`, `framePointsCamera`), przyciski mapy (`MapControls`) i klient kafelków z grafu Hilt (`MapTileHttp`, `MapTileHttpEntryPoint`, `MapUserAgent`).

## Zależności

- `:core:designsystem`
- `:core:model`

## Czego moduł nie robi

Nie zna ekranów ani ról: znaki punktów, ich obrazy i nazwy dla TalkBack podaje ekran, który używa mapy.

## Kiedy dodawać tutaj

Kod mapy kampusu potrzebny więcej niż jednemu ekranowi (V1, C1, R1). Kod jednego ekranu zostaje w jego module funkcji.
