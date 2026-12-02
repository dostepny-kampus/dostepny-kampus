# :feature:voice

## Zadanie

Cienki klient asystenta głosowego i tekstowego oraz porty sprzętowe mikrofonu, mowy i aparatu
(logika dialogu działa po stronie serwera według ADR-0018).

## Pakiety

- `feature.voice` — model widoku, stan ekranu, fazy i kody błędów cienkiego klienta asystenta głosowego i tekstowego.
- `feature.voice.speech` — porty mikrofonu, nagrywania PCM w pamięci, uprawnień, mowy i aparatu.

## API

Model widoku `VoiceViewModel`, stan ekranu `VoiceUiState`, `VoicePhase`, `VoiceError`, `ChatEntry` i `DEFAULT_VOICE_CHIPS` w pakiecie `feature.voice`
oraz kontrakty nagrywania i mowy w pakiecie `feature.voice.speech`.

## Zależności

- :core:model`n- :core:data do wymiany tur i historii z serwerem

## Czego moduł nie robi

Nie rozpoznaje intencji ani encji na telefonie, nie zapisuje nagrań na dysk i nie wywołuje bezpośrednio sieci ani bazy.

## Kiedy dodawać tutaj

Interfejs arkusza asystenta, obsługę stanu ekranu, nagrywanie w pamięci i odtwarzanie odpowiedzi głosowych.
