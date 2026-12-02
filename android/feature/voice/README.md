# :feature:voice

## Zadanie

Cienki klient asystenta głosowego i tekstowego oraz porty sprzętowe mikrofonu, mowy i aparatu
(logika dialogu działa po stronie serwera według ADR-0018).

## Pakiety

- `feature.voice` — model widoku, stan ekranu, fazy i kody błędów cienkiego klienta asystenta głosowego i tekstowego.
- `feature.voice.speech` — porty mikrofonu, nagrywania PCM w pamięci, uprawnień, mowy i aparatu.
- `feature.voice.submission` — zgłoszenie szybkie z dialogu: zdjęcie, treść z fabryki V4 i zapis do kolejki zgłoszeń.

## API

Model widoku `VoiceViewModel`, stan ekranu `VoiceUiState`, `VoicePhase`, `VoiceError`, `ChatEntry` i `DEFAULT_VOICE_CHIPS` w pakiecie `feature.voice`
oraz kontrakty nagrywania i mowy w pakiecie `feature.voice.speech`. Zapis zgłoszenia z dialogu: `VoiceQuickReport`,
`VoiceSubmissionQueue` i `VoiceSaveResult` w pakiecie `feature.voice.submission`.

## Zależności

- `:core:data`
- `:core:model`

## Czego moduł nie robi

Nie rozpoznaje intencji ani encji na telefonie, nie zapisuje nagrań na dysk i nie wywołuje bezpośrednio sieci ani bazy;
zgłoszenie zapisuje przez kolejkę z `:core:data`.

## Kiedy dodawać tutaj

Interfejs arkusza asystenta, obsługę stanu ekranu, nagrywanie w pamięci i odtwarzanie odpowiedzi głosowych.
