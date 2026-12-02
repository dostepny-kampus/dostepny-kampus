# :feature:voice

## Zadanie

Cienki klient asystenta głosowego i tekstowego oraz porty sprzętowe mikrofonu, mowy i aparatu
(logika dialogu działa po stronie serwera według ADR-0018).

## Pakiety

- `feature.voice.speech` — porty mikrofonu, nagrywania PCM w pamięci, uprawnień, mowy i aparatu.

## API

Kontrakty `PcmSource`, `VoiceRecorder`, `InMemoryRecording`, `SPEECH_SAMPLE_RATE`, `MicrophonePermission`,
`VoiceStart`, `startVoice`, `SpeechOutput` oraz `DialogCamera` w pakiecie `feature.voice.speech`.

## Zależności

Brak.

## Czego moduł nie robi

Nie rozpoznaje intencji ani encji na telefonie, nie zapisuje nagrań na dysk i nie wywołuje bezpośrednio sieci ani bazy.

## Kiedy dodawać tutaj

Interfejs arkusza asystenta, obsługę stanu ekranu, nagrywanie w pamięci i odtwarzanie odpowiedzi głosowych.
