# :core:model

## Zadanie

Typy domeny wspólne dla całej aplikacji: budynek, wejście, bariera, zgłoszenie, konto, punkt, obszar i postęp inwentaryzacji.

## Pakiety

- `core.model` — konto z rolami i nazwą osoby, punkt i obszar geograficzny oraz strefa czasu kampusu.
- `core.model.building` — budynek, katalog budynków, piętra, wejście z oceną i odległością od punktu.
- `core.model.dialogue` — tura dialogu głosowego, stan maszyny dialogu, ton odpowiedzi, czynność klienta i historia sesji.
- `core.model.export` — format pliku eksportu.
- `core.model.inspection` — postęp inwentaryzacji budynku.
- `core.model.path` — odcinek ścieżki dostosowanej z mapy kampusu.
- `core.model.review` — decyzja Weryfikatora z powodami odrzucenia, wynik wzięcia i decyzji, podobne zgłoszenie.
- `core.model.room` — pomieszczenie z planu piętra i grupa jego funkcji.
- `core.model.submission` — zgłoszenie z treścią, typem bariery i polami treści z ich różnicami (`fieldsChanged`).

## API

Klasy danych i wyliczenia w pakiecie `core.model`; moduł jest w trybie jawnego API, więc każdy typ publiczny ma `public`.

## Zależności

Brak zależności od innych modułów projektu.

## Czego moduł nie robi

Nie zna Androida, sieci, bazy ani interfejsu. Nie zawiera logiki pobierania ani zapisu.

## Kiedy dodawać tutaj

Typ, którego używa więcej niż jeden moduł i który opisuje pojęcie domeny. Typ jednego ekranu zostaje w module funkcji.
