#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Start emulatora w CI (#743): pobranie pakietów SDK, utworzenie AVD i oczekiwanie na koniec uruchomienia systemu.
# Emulator nie wstawał z dwóch powodów spoza testów: przerwane pobranie pakietu („Premature EOF”, „digest-mismatch”)
# i system, który nie kończył uruchomienia. Pobranie ma jedno ponowienie po usunięciu niepełnego obrazu, a start
# jedno ponowienie z czystymi danymi AVD. Druga porażka kończy krok błędem, więc problem dalej widać w CI.
# Użycie: uruchom-emulator.sh <api> <obraz systemu> <gpu> <plik logu>.
# Zmienne: ANDROID_HOME, ANDROID_AVD_HOME; CZEKAJ_S (domyślnie 420) to limit jednego startu w sekundach.
# Kod wyjścia: 0 = emulator gotowy, 1 = nie wstał albo pakietów nie da się pobrać.
api="$1"
image="$2"
gpu="$3"
log="$4"
wait_seconds="${CZEKAJ_S:-420}"
sdk="$ANDROID_HOME/cmdline-tools/latest/bin"
adb="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"

download() {
  (yes || true) | "$sdk/sdkmanager" --licenses > /dev/null
  "$sdk/sdkmanager" emulator platform-tools "$image" > /dev/null
}

if ! download; then
  echo "::warning title=Emulator::Pobranie pakietów SDK dla API ${api} nie powiodło się; ponawiam po usunięciu obrazu."
  rm -rf "$ANDROID_HOME/system-images/android-${api}"
  if ! download; then
    echo "::error title=Emulator::Nie udało się pobrać pakietów SDK dla API ${api} (dwie próby)."
    exit 1
  fi
fi

mkdir -p "$ANDROID_AVD_HOME"
echo no | "$sdk/avdmanager" create avd --force -n kampus -k "$image"
"$emulator" -accel-check

# boot <dodatkowe argumenty emulatora>: startuje emulator w tle i czeka na sys.boot_completed. Zatrzymanie przed
# drugim startem dotyczy tylko procesu uruchomionego tutaj.
emulator_pid=""
boot() {
  nohup "$emulator" -avd kampus -no-window -no-audio -no-boot-anim -no-snapshot -gpu "$gpu" \
    -camera-back none "$@" >> "$log" 2>&1 &
  emulator_pid=$!
  timeout "$wait_seconds" bash -c "\"$adb\" wait-for-device && until [[ \"\$(\"$adb\" shell getprop sys.boot_completed | tr -d '\r')\" == 1 ]]; do sleep 5; done"
}

if boot; then
  exit 0
fi
echo "::warning title=Emulator::Emulator API ${api} nie uruchomił się w ${wait_seconds} s; drugi start z czystymi danymi."
"$adb" emu kill > /dev/null 2>&1 || true
kill "$emulator_pid" > /dev/null 2>&1 || true
sleep "${PRZERWA_S:-5}"
if boot -wipe-data; then
  exit 0
fi
echo "::error title=Emulator::Emulator API ${api} nie uruchomił się w dwóch próbach po ${wait_seconds} s."
cat "$log"
exit 1
