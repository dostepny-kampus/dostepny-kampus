# :core:designsystem

## Zadanie

Wspólne elementy interfejsu Compose: motyw, nagłówki, przyciski, ikony, kolumna tekstu i znaki oceny dostępności.

Pasek nawigacji z boku uwzględnia wcięcia systemowe przy krawędziach okna.

## Pakiety

- `core.designsystem` — motyw, skala czcionki i tokeny wyglądu, w tym progi powiększenia mapy oraz czasy i krzywa ruchu interfejsu (`Ruch`).
- `core.designsystem.account` — nazwy ról pracowniczych.
- `core.designsystem.bar` — przewijany ekran z wyborem miejsca czynności, które nie stoją przypięte, nagłówek z powrotem, dolny pasek i przypięte przyciski.
- `core.designsystem.card` — karta pozycji listy, jej czynność, wiersz nawigacji, panel informacyjny, grupa z nagłówkiem i jej ramka, wynik czynności pracownika w panelu i przycisk obrysowany w treści ekranu.
- `core.designsystem.submission` — zgłoszenie: słowa, ikony i wiersz statusów oraz nazwy pól treści.
- `core.designsystem.marking` — oznaczenie wejścia i bariery: etykieta, obraz, znak z mapy w treści ekranu, dzień i źródło oznaczenia, znak uciążliwości ze słowem, wybór uciążliwości, nazwy, wybór typu, zdjęcie i miejsce bariery słowami.
- `core.designsystem.layout` — próg szerokiego okna, kolumna czytania o ograniczonej szerokości, lista kart w kolumnach, tryb układu (niskie okno, duża czcionka) oraz nagłówek nad treścią, chowany w niskim oknie, z pasem czynności przypiętym w budżecie 25% wysokości okna.
- `core.designsystem.status` — wczytywanie, błędy, stan połączenia i wspólne komunikaty ekranów pracownika.
- `core.designsystem.icon` — budowa ikony ze ścieżki wektorowej i wspólne szewrony (poziome odbijane przy RTL).
- `core.designsystem.map` — wybór piętra na mapie i w formularzach, znak zgłoszenia do sprawdzenia na mapie.
- `core.designsystem.search` — wygląd pola wyszukiwania budynku, wspólny dla pola i jego przykładów.
- `core.designsystem.text` — nagłówki grup i pozycji oraz styl odnośników w tekście.
- `core.designsystem.time` — zapis dnia i chwili w strefie kampusu.
- `core.designsystem.expand` — stan rozwinięcia przycisku, który rozwija treść pod sobą, dla TalkBack.
- `core.designsystem.step` — wskaźnik kroków: napis „Krok N z M” i pasek odcinków z postępem dla TalkBack.
- `core.designsystem.focus` — wskaźnik fokusu klawiatury: ramka wokół elementu z fokusem.
- `core.designsystem.choice` — karta wyboru jednej opcji z grupy.
- `core.designsystem.dialog` — okno pytania przed utratą wpisanych danych.

## API

Funkcje `@Composable` i stałe wyglądu w pakiecie `core.designsystem` i jego podpakietach.

## Zależności

- `:core:model`

## Czego moduł nie robi

Nie pobiera danych i nie zna nawigacji ani ViewModel.

## Kiedy dodawać tutaj

Element użyty na ekranach co najmniej dwóch funkcji. Element jednego ekranu zostaje w module funkcji.
