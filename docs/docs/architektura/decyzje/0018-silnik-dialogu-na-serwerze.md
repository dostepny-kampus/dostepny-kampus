# ADR-0018: Silnik dialogu głosowego na serwerze

Status: przyjęta. Data: 2026-12-01. Źródło: `US4.1`, `BR-8`, `BR-25`, `US18.2`, `NFR-23`, `NFR-27`, `NFR-28`, `NFR-29`, `NFR-42`, `NFR-44`, `NFR-57`, #1450.

## Kontekst i problem

Pierwsza wersja modułu `android/feature/voice` umieściła logikę dialogu na telefonie. Dopasowanie komend (`SpeechCommand`) sprawdzało kilkanaście sztywnych napisów i zwracało `null` dla naturalnych zdań. Rozpoznawanie barier (`BarrierGroupSpeech`) używało `singleOrNull()`, więc dwa dopasowania w jednym zdaniu dawały brak wyniku.

Telefon nie miał dostępu do pewności transkrypcji z `whisper.cpp` ani do pełnych danych PostGIS o wejściach, salach i barierach. Synteza mowy (`SpeechOutput.speak`) startowała bez oczekiwania na koniec wypowiedzi przed otwarciem mikrofonu.

## Rozważone opcje

- **Rozbudowa logiki dialogu w aplikacji Android.** Telefon musiałby duplikować dane budynków, reguły wejść (`BR-25`) i logikę NLU. Każda zmiana słownika wymagałaby wydania nowej wersji APK.
- **Zewnętrzny model językowy w chmurze.** Zewnętrzne API narusza założenia prywatności (`NFR-27`, `NFR-28`, #1454) i nie gwarantuje deterministycznych odpowiedzi. Brakuje też pełnej kontroli nad halucynacjami na mapie kampusu.
- **Deterministyczny silnik ramkowy na serwerze Spring Boot i cienki klient Android.** Serwer korzysta wprost z `speech` (`whisper.cpp`), lokalnego kontenera `nlp` (`Visegrad Emotion RoBERTa` + `Piper TTS`) oraz PostGIS (`building`, `barrier`). Architektura odpowiada klasycznemu modelowi ramkowemu GUS [1] i zasadom z ADR-0004.

## Decyzja

### Podział odpowiedzialności i granice modułów

- **Serwer (~85% logiki):** rozpoznanie mowy (`speech`), wskazówki dostępności (`building.guidance`), odczyt aktywnych barier (`barrier :: api`) oraz silnik dialogu (`dialogue`: NLU, emocje, polityka, NLG, normalizator TTS i synteza mowy przez port `SpeechSynthesis`).
- **Brak cyklu `building` i `barrier`:** `building.guidance` zależy wyłącznie od `shared` i przyjmuje mapę ciężkości barier przy wejściach jako parametr. Orkiestrację `speech :: api`, `building :: api` oraz `barrier :: api` prowadzi wyłącznie `dialogue.application`, rozbita na małe klasy o pojedynczej odpowiedzialności (`TranscriptResolver`, `TurnEvaluator`, `CampusFactsReader`, `DialogueService`).
- **Zgodność wsteczna (`NFR-44`):** `POST /speech/transcriptions` zostaje na nowym `speech :: api` z twardym limitem 2 MB i 60 s WAV.
- **Dwa różne normalizatory:** reguły liczebników ze starego `SpeechTextNormalizer` trafiają do `dialogue.nlu` (wejście ASR), a `TtsTextNormalizer` powstaje osobno w `dialogue.nlg` (wymowa skrótów, jednostek, cyfr rzymskich i symboli budynków dla `Piper`).
- **Aplikacja Android (~15% logiki):** wykrywanie mowy (`VAD`), nagranie w pamięci (do 60 s / 2 MB), warstwa `:core:network` (OkHttp) → `:core:data` → `:feature:voice`, arkusz `VoiceSheet`, przejścia przez `AppNavigator` oraz odtwarzanie zwróconego WAV z `Piper` (z awaryjnym `suspend speakAndAwait` na systemowym TTS przy braku sieci lub niedostępności kontenera `nlp`).

### Kontrakt HTTP, autoryzacja i ochrona zasobów

Aplikacja wymienia tury dialogu w jednym cyklu żądanie–odpowiedź bez przenoszenia orkiestracji na klienta:

| Operacja | Format wejścia | Wyjście |
| --- | --- | --- |
| `POST /voice/turns` | `application/json` (tekst, opcjonalny `screenBuilding`, flaga `wantAudio`) albo `multipart/form-data` (`audio/wav` ≤ 2 MB / 60 s + JSON z `screenBuilding` i `wantAudio`) | Jedna odpowiedź: `sessionId`, `transcript`, `replyText`, `ttsText`, opcjonalny `audioBase64` (`audio/wav` z `Piper`, gdy `wantAudio = true`), `tone`, `state`, `chips`, `action` |
| `GET /voice/turns/current` | Brak ciała (identyfikacja po tokenie JWT albo `sessionId`) | Historia bieżącej rozmowy właściciela (lista par wypowiedzi i aktualny `sessionId`) |
| `DELETE /voice/turns/current` | Brak ciała | `204 No Content` — czyszczenie bieżącej rozmowy („Nowa rozmowa”) |

- Współrzędnych osoby nigdy nie wolno przekazywać w parametrach URL, aby nie trafiały do logów serwera pośredniczącego (`NFR-57`).
- Punkty `/voice/turns` mają opcjonalną autoryzację (`permitAll()` z odrzuceniem błędnego tokenu `401`). Odczyt mapy z V1 działa także dla Gościa. Zgłoszenie szybkie głosem (`US19.1`, `BR-8`) przysługuje tylko rolom mającym V4. Gdy intencja zgłoszenia padnie na V1, Gość przechodzi do logowania (`L1`). Osoba zalogowana przechodzi na V4 ze wstępnie rozpoznanymi polami. Zdjęcie z aparatu V4, pozycja z V4 i jawne potwierdzenie zostają obowiązkowe (`US19.1`, `US19.3`, `BR-8`).
- Anonimowe wywołania `/voice/turns` dostają osobny limit (20 żądań na minutę z IP). Wywołania `whisper-server` ogranicza semafor równoległości, który przy przepełnieniu zwraca `503`.
- Kontroler `dialogue.web.VoiceTurnsController` pozostaje cienką warstwą HTTP (po jednym wywołaniu serwisu na metodę, bez logiki domenowej). Wpisy w `api/openapi.yaml` i reguły w `ApiSecurity` trafiają razem z kontrolerem w #4887, aby zachować parytet tras (`RouteParityIT`).

### Sesje dialogowe, historia i prywatność

- Sesje przechowuje adapter za portem `SessionStore` (izolacja właściciela po `ownerAccountId` z podpisanego JWT Keycloak — ochrona przed przejęciem IDOR, brak surowych nagrań i współrzędnych GPS w stanie sesji, `NFR-27`, `NFR-29`, `NFR-57`).
- Sesja zapisuje symbol ostatniego budynku (`lastBuilding`), częściową ramkę zgłoszenia, 3-turową pamięć emocji oraz lekką historię bieżącej rozmowy (czyszczoną przez `DELETE /voice/turns/current` oraz przy wycofaniu zgody `NFR-29`).
- Dla osoby zalogowanej sesja jest powiązana z kontem, dzięki czemu wejście z innego telefonu odczytuje bieżącą rozmowę przez `GET /voice/turns/current`. Wygasły `sessionId` otwiera nową sesję bez błędu `404` (`NFR-23`).

### Typy zamknięte bez `null` i strażnicy

- Wynik ASR ma typ zamknięty `AsrOutcome`: `Transcribed(text, confidence, noSpeechProb)`, `Silence` albo `Unavailable(reason)` (#4884).
- Wynik slotu NLU ma typ `SlotResolution`: `Confident`, `Uncertain`, `Ambiguous` albo `Missing` (#4886).
- Czynność klienta opisuje `ClientAction`: `StayInSheet`, `FocusBuilding`, `OpenBuildingCard`, `OpenEntrance`, `OpenRoomCard`, `RequestPhoto`, `SaveQuickReport`, `FallbackToReportForm`, `RequireSignIn` albo `OpenHelp`.
- `SaveQuickReport` zwraca propozycję pól z V4, a właściwy zapis wykonuje kolejka offline telefonu (`BR-9`, `NFR-5`). Zgłoszenie zainicjowane z V1 przekazuje rozpoznane pola do ścieżki V4 (`FallbackToReportForm`), aby zdjęcie i pozycja zawsze pochodziły z V4 (`US19.1`, `BR-8`).
- Istniejący test `NullabilityArchitectureIT` obejmie tematyczne pakiety `dialogue` (#4886). Reguła Konsist (#1534) zabroni logiki NLU w `feature:voice` i trzyma sieć wyłącznie w `:core:network`.

### Polityka dialogu, emocje i język odpowiedzi

- Silnik stosuje 3-strefowy `grounding` [1]: pewność `>= 0,80` akceptuje slot z niejawnym potwierdzeniem, `0,45–0,79` przechodzi do jawnego potwierdzenia, a wynik `< 0,45` lub cisza uruchamia ponowienie (`Repair`).
- Dwa nieudane rozpoznania z rzędu przełączają użytkownika na natywny formularz V4 (`FallbackToReportForm`).
- Detektor emocji łączy lokalny model `Visegrad Emotion RoBERTa` [2] (kontener `infra/nlp`) z deterministycznymi regułami ironii (słowo pozytywne obok awarii) oraz 3-turową pamięcią i dobiera ton odpowiedzi: `NEUTRAL`, `CALM` lub `REASSURING`.
- Komunikaty NLG dla Odwiedzającego stosują słownik użytkownika (`NFR-42`, bez technicznego żargonu) i przed syntezą w `Piper` przechodzą przez `TtsTextNormalizer`.

### Granica możliwości i interfejs klienta

- Asystent otwiera wyłącznie istniejące ekrany aplikacji: `MapFocus.Building`, `MapFocus.Entrance`, `BuildingRoute`, `ReportRoute` i `HelpRoute`. Przy prośbach spoza zakresu otwarcie odmawia i podpowiada dostępną czynność.
- Przycisk wejścia na V1 (`Primary-container`, ikona dymka i fal głosu) powstaje w `:core:designsystem` bez `FilledTonalButton` (#4889). Przy 100% stoi obok wyszukiwarki, przy 200% w wierszu `Pokaż listę`, a poziomo między wyszukiwarką i listą.
- Otwarty arkusz `VoiceSheet` ukrywa górny pasek i `Kampus główny` jak karta V2 (`isMapCovered`), zachowuje dolną nawigację i używa `SheetPlacement` (`Bottom`, `Full`, `Side`).
- Dolny pasek arkusza łączy pole tekstowe z jednym przyciskiem głosu lub wysyłki — użytkownik może pisać wyłącznie tekstem od pierwszej wiadomości. Gdy użytkownik mówi głosem albo ma włączony dźwięk, klient wysyła `wantAudio = true` i odtwarza zwrócone audio z `Piper`; w trybie tekstowym domyślnie wysyła `wantAudio = false`.
- Długowieczny kontroler `SpeechPlayback` i pigułka `Czytam kroki… · Zatrzymaj` działają w `AppShell` (#1540), aby zamknięcie `VoiceSheet` nie przerywało czytania kroków nad kartą sali.

### Lokalny kontener NLP i syntezy mowy (`infra/nlp`)

Lokalny kontener FastAPI (`infra/nlp`, profil `mowa-nlp`, #4890) uruchamia oba lekkie modele na własnej infrastrukturze bez zewnętrznego chmurowego API:
- `POST /emotion` na modelu `Visegrad Emotion RoBERTa` (`Emotion_RoBERTa_polish6`, MIT) [2],
- `POST /tts` na modelu `Piper` (`pl_PL-gosia-medium`, ONNX, MIT) [3] zwracający `audio/wav`.

Brak uruchomionego kontenera `nlp` lub przekroczenie krótkiego limitu czasu nie przerywa rozmowy: detektor emocji cofa się do reguł deterministycznych, a klient Android odczytuje znormalizowany `ttsText` systemowym syntezatorem mowy.

## Konsekwencje

- Dobrze: jedna logika NLU, wejść (`BR-25`), sal (`US18.2`), emocji (`Visegrad`) i syntezy (`Piper`) na serwerze, bez cyklu modułów i ze 100% PIT.
- Dobrze: jedno żądanie `POST /voice/turns` zwraca kompletną odpowiedź (tekst, opcjonalny WAV z `Piper`, podpowiedzi i czynność klienta), utrzymując cienkiego klienta Android bez `null`.
- Dobrze: całe przetwarzanie mowy i emocji zostaje na własnej infrastrukturze bez zapisu nagrań (`NFR-27`, `NFR-29`, `NFR-57`).
- Gorzej: rozmowa z asystentem wymaga sieci; bez sieci arkusz od razu kieruje do formularza V4 działającego offline.
- Gorzej: wdrożenie wymaga serii małych PR (po ≤ 350 linii) na serwerze i w aplikacji (#4884–#4890 oraz #1493–#1544).

## Źródła

1. [Jurafsky & Martin, Speech and Language Processing (3rd ed.), Appendix K: Frame-based Dialogue Systems](https://web.stanford.edu/~jurafsky/slp3/)
2. [Visegrad Emotion RoBERTa (MIT)](https://huggingface.co/visegradmedia-emotion/Emotion_RoBERTa_polish6)
3. [Piper Neural TTS (MIT)](https://github.com/OHF-Voice/piper1-gpl)
4. [whisper.cpp](https://github.com/ggml-org/whisper.cpp)
