# :feature:voice

## Zadanie

Obsługa dialogu głosowego i normalizacja tekstu z rozpoznawania mowy.

## Pakiety

- `feature.voice` — normalizacja tekstu, polecenia wspólne dla kroków, grupa barier z wypowiedzi,
  dialog zgłoszenia szybkiego i kontrakt rozpoznawania mowy.

## API

Funkcje `normalizeSpeechText`, `recognizeSpeechCommand` i `recognizeBarrierGroup`, typ `SpeechCommand`,
dialog `QuickReportDialog` (`startQuickReport`, `answer`, `takePhoto`, `spokenText`) z ramką `QuickReportFrame`
i portem aparatu `DialogCamera`,
interfejs `SpeechToText` i jego wynik `SpeechResult` w pakiecie `feature.voice`.
Atrapy `FakeSpeechToText` i `FakeDialogCamera` są w testach modułu.

Teksty odpowiedzi dialogu są w zasobach modułu `odpowiedzi.properties`.
Port `SpeechOutput` wypowiada je mową; adapter nad `TextToSpeech` jest w `app`.

Dostęp do mikrofonu daje port `MicrophonePermission`, a `startVoice` wybiera słuchanie albo V4 bez głosu.

Całą rozmowę prowadzi `VoiceDialogSession`: nagranie z portu `VoiceRecorder`, rozpoznanie, odpowiedź mową
i zdjęcie, ze stanami ekranu `VoiceScreenState` dla modelu widoku.

## Zależności

- `:core:model`

## Czego moduł nie robi

Nie zapisuje zgłoszeń ani danych konta i nie wywołuje bezpośrednio sieci ani bazy.
Nie zapisuje nagrań na dysk: `InMemoryRecording` trzyma nagranie ze źródła `PcmSource` tylko w pamięci.

## Kiedy dodawać tutaj

Kod związany z dialogiem głosowym: normalizacja wypowiedzi, rozpoznawanie intencji i kroki dialogu.
