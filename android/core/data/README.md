# :core:data

## Zadanie

Repozytoria: łączą sieć i bazę w dane dla ekranów, prowadzą kolejki wysyłki zgłoszeń i znaczników piętra obejrzanego.
Wysyłka obejmuje wpisy bieżącego konta. Pierwsze zalogowanie po migracji przypisuje starsze wpisy obu kolejek.

## Pakiety

- `core.data.account` — role i nazwa zalogowanej osoby, sesja konta, logowanie w przeglądarce (AppAuth) i zalogowanie zapisane w pliku szyfrowanym kluczem z Android Keystore.
- `core.data.barrier` — przyjęte bariery z serwera z kopią w telefonie.
- `core.data.building` — katalog budynków, wejścia i piętra z serwera z kopią w telefonie oraz najbliższe wejście budynku dla punktu.
- `core.data.cache` — wspólny zapis JSON kopii danych.
- `core.data.di` — wiązania Hilt modułu.
- `core.data.dialogue` — repozytorium tur rozmowy głosowej i tekstowej oraz historii sesji z serwera.
- `core.data.export` — eksport Koordynatora pobrany z serwera i zapisany w folderze „Pobrane”.
- `core.data.inspection` — znaczniki piętra obejrzanego czekające w kolejce telefonu.
- `core.data.invitation` — zaproszenie osoby z rolą przez Koordynatora.
- `core.data.location` — wyszukanie budynku i terenu dla punktu oraz ustalenie bieżącej pozycji zgłoszenia szybkiego.
- `core.data.map` — zapamiętany wybór między mapą a listą budynków.
- `core.data.network` — stan połączenia z siecią.
- `core.data.path` — ścieżki dostosowane z serwera z kopią w telefonie oraz odcinki, do których należą bariery, i odcinki zablokowane.
- `core.data.photo` — wykonanie zdjęcia zgłoszenia, jego wynik i wolne miejsce w telefonie na zdjęcia.
- `core.data.review` — sprawdzanie zgłoszeń przez Weryfikatora: kolejka, wzięcie, decyzja, podobne zgłoszenia.
- `core.data.room` — import planów budynków w tle, kopia planów w telefonie i trwałe oznaczenia uszkodzonych planów.
- `core.data.server` — wynik żądania do serwera bez typów klienta HTTP.
- `core.data.start` — pierwsze uruchomienie aplikacji.
- `core.data.submission.conflict` — dwie wersje zgłoszenia po odmowie 409 i wybór jednej z nich.
- `core.data.submission.content` — treść zgłoszenia szybkiego z grupy barier, zdjęć, miejsca i piętra, wspólna dla zgłoszenia szybkiego i dialogu głosowego.
- `core.data.submission.own` — własne zgłoszenia w telefonie i ich statusy.
- `core.data.submission.pending` — poprawki zgłoszeń czekających w kolejce na wysłanie.
- `core.data.submission.sync` — kolejka zgłoszeń z jej wierszami w bazie, wysyłką w tle, wynikami wysyłki i stanem kolejki dla ekranu synchronizacji.

## API

Repozytoria i przypadki użycia w podpakietach `account`, `barrier`, `building`, `export`, `inspection`, `invitation`, `location`, `path`, `review`, `submission` (`conflict`, `content`, `own`, `pending`, `sync`), `map`, `network`, `start`; odpowiedź serwera bez typów klienta HTTP (`ServerReply`, `ServerBuildings`, `ServerCard`) w `server`; wiązania Hilt w `di`. Tekst JSON dokumentów kopii w bazie telefonu powstaje i jest czytany tylko w `cache` (`encodeCache`, `decodeCache`); każdą kopię odpowiedzi serwera trzyma `ServerCopy` pod własnym kluczem tabeli `server_copy`. `SubmissionQueue.save` zwraca `SavedSubmission` z identyfikatorem zgłoszenia, bez encji Room. Tabele bazy są za uchwytami `SubmissionStore` i `ServerCopyStore`, które daje Hilt; `:core:database` jest zależnością `implementation`.

Adres realmu logowania to `BuildConfig.LOGIN_REALM_URL`. Debug ma `http://10.0.2.2:8180/realms/dostepny-kampus/`.
Release bierze adres z właściwości Gradle `dk.loginRealmUrl` albo ze zmiennej `DK_LOGIN_REALM_URL`, z tymi samymi
warunkami co adres serwera w `:core:network` (`https://`, ukośnik na końcu, zadanie `checkReleaseAddresses`).

## Zależności

- `:core:database`
- `:core:geo`
- `:core:location`
- `:core:model`
- `:core:network`

## Czego moduł nie robi

Nie zawiera ekranów ani stanu interfejsu i nie zależy od modułów funkcji.

## Kiedy dodawać tutaj

Źródło danych dla więcej niż jednej funkcji albo dane, które muszą przetrwać bez sieci. Stan jednego ekranu zostaje w jego ViewModel, a typy dziedziny w `:core:model`.
