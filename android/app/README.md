# :app

## Zadanie

Aplikacja: start, nawigacja między ekranami funkcji, powłoka z paskiem nawigacji oraz planowanie wysyłki zgłoszeń i importu planów po starcie.

Powłoka ogranicza szerokość tras treściowych wspólnym modyfikatorem; trasa mapy zachowuje pełny obszar.

## Pakiety

- `app` — aktywność, powłoka z wcięciami systemu, start wysyłki, ekran wygasłego logowania i logi wersji release.
- `app.di` — wiązania Hilt aplikacji: nagłówek klienta mapy i ładowanie obrazów.
- `app.voice` — dialog głosowy: odpowiedzi mową przez systemowy `TextToSpeech` z polskim głosem telefonu
  i uprawnienie do mikrofonu `RECORD_AUDIO`.
- `app.navigation` — nawigacja między ekranami mapy, zgłoszeń i logowania.
- `app.navigation.sheet` — układ karty nad mapą: arkusz od dołu, karta z boku, tryb karty w oknie, gest „Wstecz”
  oraz wyjście i wejście karty.
- `app.photo` — aparat z `feature/capture` za kontraktem zdjęcia `PhotoCapture` dla modułów spoza capture.

## API

Brak API dla innych modułów; to moduł końcowy, który składa graf Hilt i ekrany z `feature/*`.

## Zależności

- `:core:data`
- `:core:database`
- `:core:designsystem`
- `:core:map`
- `:core:model`
- `:core:network`
- `:feature:auth`
- `:feature:capture`
- `:feature:help`
- `:feature:inspection`
- `:feature:map`
- `:feature:review`
- `:feature:voice`

## Czego moduł nie robi

Nie ma logiki ekranów, pobierania ani zapisu danych; te są w modułach funkcji i `core`.

## Kiedy dodawać tutaj

Kod, który łączy moduły funkcji: trasa między ekranami różnych funkcji, powłoka aplikacji, wiązanie Hilt całej aplikacji. Ekran jednej funkcji należy do jej modułu.
