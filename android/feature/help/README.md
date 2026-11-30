# :feature:help

## Zadanie

Pomoc: ekran z krokami obsługi i jego pokazanie przy pierwszym uruchomieniu.

V5 zachowuje wspólną szerokość tekstu i czynności w szerokim oknie.
V5 korzysta ze wspólnego układu, który mierzy wysokość nagłówka i czynności w bieżącym oknie. Przewijane czynności są za treścią.

## Pakiety

- `feature.help` — ekran instrukcji, jej kroki i pierwsze uruchomienie.
- `feature.help.navigation` — trasa ekranu instrukcji.

## API

Trasa pomocy w pakiecie `navigation`.

## Zależności

- `:core:data`
- `:core:designsystem`
- `:core:model`

## Czego moduł nie robi

Nie zawiera instrukcji innych ekranów w ich kodzie i nie zapisuje niczego poza znacznikiem pierwszego uruchomienia.

## Kiedy dodawać tutaj

Treść i ekran pomocy. Podpowiedź przy jednym ekranie zostaje w module tego ekranu.
