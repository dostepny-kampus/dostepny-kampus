# ADR-0018: Silnik dialogu głosowego na serwerze

Status: przyjęta. Data: 2026-12-01. Źródło: `US4.1`, `BR-8`, `BR-25`, `US18.2`, `NFR-23`, `NFR-27`, `NFR-28`, `NFR-29`, `NFR-42`, `NFR-44`, `NFR-57`, #1450.

## Kontekst i problem

Pierwsza wersja modułu `android/feature/voice` umieściła logikę dialogu na telefonie. Dopasowanie komend (`SpeechCommand`) sprawdzało kilkanaście sztywnych napisów i zwracało `null` dla naturalnych zdań. Rozpoznawanie barier (`BarrierGroupSpeech`) używało `singleOrNull()`, więc dwa dopasowania w jednym zdaniu dawały brak wyniku.

Telefon nie miał dostępu do pewności transkrypcji z `whisper.cpp` ani do pełnych danych PostGIS o wejściach, salach i barierach. Synteza mowy (`SpeechOutput.speak`) startowała bez oczekiwania na koniec wypowiedzi przed otwarciem mikrofonu.

## Rozważone opcje

- **Rozbudowa logiki dialogu w aplikacji Android.** Telefon musiałby duplikować dane budynków, reguły wejść (`BR-25`) i logikę NLU. Każda zmiana słownika wymagałaby wydania nowej wersji APK.
- **Zewnętrzny model językowy w chmurze.** Zewnętrzne API narusza założenia prywatności (`NFR-27`, `NFR-28`, #1454) i nie gwarantuje deterministycznych odpowiedzi. Brakuje też pełnej kontroli nad halucynacjami na mapie kampusu.
- **Deterministyczny silnik ramkowy na serwerze Spring Boot i cienki klient Android.** Serwer korzysta wprost z `speech` (`whisper.cpp`) oraz PostGIS (`building`, `barrier`). Architektura odpowiada klasycznemu modelowi ramkowemu GUS [1] i zasadom z ADR-0004.

## Decyzja

### Podział odpowiedzialności i granice modułów

- **Serwer (~85% logiki):** rozpoznanie mowy (`speech`), wskazówki dostępności (`building.guidance`), odczyt aktywnych barier (`barrier :: api`) oraz silnik dialogu (`dialogue`: NLU, emocje, polityka, NLG i normalizator TTS).
- **Brak cyklu `building` i `barrier`:** `building.guidance` zależy wyłącznie od `shared` i przyjmuje mapę ciężkości barier przy wejściach jako parametr. Orkiestrację `speech :: api`, `building :: api` oraz `barrier :: api` prowadzi wyłącznie `dialogue.application`.
- **Zgodność wsteczna (`NFR-44`):** `POST /speech/transcriptions` zostaje na nowym `speech :: api` z twardym limitem 1 MB i 30 s WAV.
- **Dwa różne normalizatory:** reguły liczebników ze starego `SpeechTextNormalizer` trafiają do `dialogue.nlu` (wejście ASR), a `TtsTextNormalizer` powstaje osobno w `dialogue.nlg` (wymowa skrótów i symboli).
- **Aplikacja Android (~15% logiki):** wykrywanie mowy (`VAD`), nagranie w pamięci, warstwa `:core:network` (OkHttp) → `:core:data` → `:feature:voice`, arkusz `VoiceSheet`, przejścia przez `AppNavigator` oraz `suspend speakAndAwait`.

### Kontrakt HTTP, autoryzacja i ochrona zasobów

Aplikacja wymienia tury dialogu przez dwa punkty końcowe modułu `dialogue`:

| Operacja | Format wejścia | Wyjście |
| --- | --- | --- |
| `POST /voice/turns` | `application/json` (tekst) albo `multipart/form-data` (`audio/wav` ≤ 1 MB / 30 s + JSON `context`) | `sessionId`, `replyText`, `ttsText`, `tone`, `state`, `chips`, `action` |
| `POST /voice/turns/{sessionId}/event` | `application/json` (wybór podpowiedzi, potwierdzenie albo identyfikator zdjęcia) | Zaktualizowana tura w tym samym schemacie |

- Współrzędnych osoby nigdy nie wolno przekazywać w parametrach URL, aby nie trafiały do logów serwera pośredniczącego (`NFR-57`).
- Punkty `/voice/turns` mają opcjonalną autoryzację (`permitAll()` z odrzuceniem błędnego tokenu `401`). Odczyt mapy z V1 działa także dla Gościa. Zgłoszenie szybkie głosem (`US19.1`, `BR-8`) przysługuje wyłącznie rolom mającym ekran V4: dla Gościa asystent kieruje na ekran logowania (`L1`), a dla osoby zalogowanej otwiera ścieżkę V4 z wstępnie rozpoznanymi polami. Zdjęcie z aparatu V4, źródło pozycji z V4 i jawne potwierdzenie przed wysłaniem pozostają obowiązkowe (`US19.1`, `US19.3`, `BR-8`).
- Anonimowe wywołania `/voice/turns` dostają osobny limit (15–20 żądań na minutę z IP). Wywołania `whisper-server` ogranicza semafor równoległości, który przy przepełnieniu zwraca `503`.
- Wpisy w `api/openapi.yaml` i reguły w `ApiSecurity` trafiają razem z kontrolerem w #4887, aby zachować parytet tras (`RouteParityIT`).

### Sesje dialogowe i prywatność

- Sesje przechowuje `dialogue.storage.CaffeineSessionStore` za portem `SessionStore` (limit 10 000 sesji, wygasanie 30 minut po ostatnim dostępie, atomowe `compute`).
- Sesja zapisuje tylko symbol ostatniego budynku (`lastBuilding`), częściową ramkę i 3-turową pamięć emocji, bez współrzędnych GPS ani nagrań (`NFR-27`, `NFR-29`, `NFR-57`).
- Sesja założona po zalogowaniu wiąże `ownerAccountId`, co blokuje przejęcie jej przez inne konto. Wygasły `sessionId` na `POST /voice/turns` otwiera nową sesję bez błędu `404` (`NFR-23`).

### Typy zamknięte bez `null` i strażnicy

- Wynik ASR ma typ zamknięty `AsrOutcome`: `Transcribed(text, confidence, noSpeechProb)`, `Silence` albo `Unavailable(reason)` (#4884).
- Wynik slotu NLU ma typ `SlotResolution`: `Confident`, `Uncertain`, `Ambiguous` albo `Missing` (#4886).
- Czynność klienta opisuje `ClientAction`: `StayInSheet`, `FocusBuilding`, `OpenBuildingCard`, `OpenEntrance`, `OpenRoomCard`, `RequestPhoto`, `SaveQuickReport`, `FallbackToReportForm`, `RequireSignIn` albo `OpenHelp`.
- `SaveQuickReport` zwraca propozycję pól z V4, a właściwy zapis wykonuje kolejka offline telefonu (`BR-9`, `NFR-5`). Zgłoszenie zainicjowane z V1 przekazuje rozpoznane pola do ścieżki V4 (`FallbackToReportForm`), aby zdjęcie i pozycja zawsze pochodziły z V4 (`US19.1`, `BR-8`).
- Istniejący test `NullabilityArchitectureIT` obejmie tematyczne pakiety `dialogue` (#4886). Reguła Konsist (#1534) zabroni logiki NLU w `feature:voice` i trzyma sieć wyłącznie w `:core:network`.

### Polityka dialogu, emocje i język odpowiedzi

- Silnik stosuje 3-strefowy `grounding` [1]: pewność `>= 0,80` akceptuje slot z niejawnym potwierdzeniem, `0,45–0,79` przechodzi do jawnego potwierdzenia, a wynik `< 0,45` lub cisza uruchamia ponowienie (`Repair`).
- Dwa nieudane rozpoznania z rzędu przełączają użytkownika na natywny formularz V4 (`FallbackToReportForm`).
- Detektor emocji rozpoznaje frustrację i ironię (np. słowo pozytywne obok awarii) oraz dobiera ton odpowiedzi: `NEUTRAL`, `CALM` lub `REASSURING`.
- Komunikaty NLG dla Odwiedzającego stosują słownik użytkownika (`NFR-42`, bez technicznego żargonu).

### Granica możliwości i interfejs klienta

- Asystent otwiera wyłącznie istniejące ekrany aplikacji: `MapFocus.Building`, `MapFocus.Entrance`, `BuildingRoute`, `ReportRoute` i `HelpRoute`. Przy prośbach spoza zakresu otwarcie odmawia i podpowiada dostępną czynność.
- Przycisk wejścia na V1 (`Primary-container`, ikona dymka i fal głosu) powstaje w `:core:designsystem` bez `FilledTonalButton` (#4889). Przy 100% stoi obok wyszukiwarki, przy 200% w wierszu `Pokaż listę`, a poziomo między wyszukiwarką i listą.
- Otwarty arkusz `VoiceSheet` ukrywa górny pasek i `Kampus główny` jak karta V2 (`isMapCovered`), zachowuje dolną nawigację i używa `SheetPlacement` (`Bottom`, `Full`, `Side`).
- Dolny pasek arkusza łączy pole tekstowe z jednym przyciskiem głosu lub wysyłki.
- Długowieczny kontroler `SpeechPlayback` i pigułka `Czytam kroki… · Zatrzymaj` działają w `AppShell` (#1540), aby zamknięcie `VoiceSheet` nie przerywało czytania kroków nad kartą sali.

### Faza B: opcjonalny kontener NLP

Po uruchomieniu Fazy A dopuszczamy opcjonalny lokalny kontener FastAPI (`infra/nlp`, #4890) dla punktu końcowego `/emotion` na modelu `Visegrad Emotion RoBERTa` [2]. Brak kontenera cofa serwer do reguł Fazy A bez przerywania rozmowy. Lokalna synteza `Piper` [3] wymaga osobnej decyzji po ustaleniu kontraktu strumienia audio.

## Konsekwencje

- Dobrze: jedna logika NLU, wejść (`BR-25`) i sal (`US18.2`) na serwerze, bez cyklu modułów i ze 100% PIT.
- Dobrze: cienki klient Android zgodny z regułami `moduleGraphAssert`, Konsist oraz `NFR-41`, bez `null` w modelu dialogu.
- Dobrze: całe przetwarzanie mowy i sesji zostaje na własnej infrastrukturze bez zapisu nagrań (`NFR-27`, `NFR-29`, `NFR-57`).
- Gorzej: rozmowa z asystentem wymaga sieci; bez sieci arkusz od razu kieruje do formularza V4 działającego offline.
- Gorzej: wdrożenie wymaga serii małych PR (po ≤ 350 linii) na serwerze i w aplikacji (#4884–#4890 oraz #1493–#1544).

## Źródła

1. [Jurafsky & Martin, Speech and Language Processing (3rd ed.), Appendix K: Frame-based Dialogue Systems](https://web.stanford.edu/~jurafsky/slp3/)
2. [Visegrad Emotion RoBERTa (MIT)](https://huggingface.co/)
3. [Piper Neural TTS (MIT)](https://github.com/rhasspy/piper)
4. [whisper.cpp](https://github.com/ggml-org/whisper.cpp)
