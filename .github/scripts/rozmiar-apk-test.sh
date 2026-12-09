#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -uo pipefail

# Test pomiaru APK (rozmiar-apk.sh) na tymczasowych archiwach zip z nagłówkami dex.
# Wpis `nazwa=N` to plik dex z method_ids_size = N, wpis `nazwa=@tekst` to zwykły plik.
script="$(cd "$(dirname "$0")" && pwd)/rozmiar-apk.sh"
workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT
failures=0

make_apk() {
  local out="$1"
  shift
  python3 - "$out" "$@" <<'PY'
import struct
import sys
import zipfile

out, entries = sys.argv[1], sys.argv[2:]
with zipfile.ZipFile(out, "w") as archive:
    for entry in entries:
        name, _, value = entry.partition("=")
        if value.startswith("@"):
            archive.writestr(name, value[1:])
            continue
        header = bytearray(0x70)
        header[0:8] = b"dex\n035\x00"
        struct.pack_into("<I", header, 0x58, int(value))
        archive.writestr(name, bytes(header))
PY
}

# check <nazwa> <oczekiwany kod> <fragment wyniku> <argumenty skryptu…>
check() {
  local name="$1" want="$2" text="$3" out status=0
  shift 3
  out="$(bash "$script" "$@" 2>&1)" || status=$?
  if ((status == want)) && [[ $out == *"$text"* ]]; then
    echo "OK: ${name}"
  else
    echo "BŁĄD: ${name}: kod ${status} (oczekiwano ${want}), szukano „${text}” w: ${out//$'\n'/ | }"
    failures=$((failures + 1))
  fi
}

make_apk "$workdir/a.apk" classes.dex=1000 classes2.dex=234 assets/inny.dex=99999 res/plik.txt=@tekst
rozmiar="$(wc -c <"$workdir/a.apk" | tr -d ' ')"
check "sumuje method_ids_size z classes*.dex i pomija pozostałe pliki" 0 '"metody": 1234,' "$workdir/a.apk"
check "pliki dex liczą się osobno" 0 '"pliki_dex": 2}' "$workdir/a.apk"
check "rozmiar to rozmiar pliku APK" 0 "\"apk_bajty\": ${rozmiar}," "$workdir/a.apk"

make_apk "$workdir/bez-dex.apk" res/plik.txt=@tekst
check "APK bez classes.dex nie przechodzi" 1 "nie zawiera plików classes" "$workdir/bez-dex.apk"

make_apk "$workdir/zly-dex.apk" classes.dex=@zepsuty
check "classes.dex bez nagłówka dex nie przechodzi" 1 "nie jest plikiem dex" "$workdir/zly-dex.apk"

printf 'to nie zip' >"$workdir/nie-apk.apk"
check "plik, który nie jest zip, nie przechodzi" 1 "nie jest archiwum APK" "$workdir/nie-apk.apk"
check "brak pliku nie przechodzi" 1 "nie jest archiwum APK" "$workdir/brak.apk"
check "brak argumentu nie przechodzi" 1 "Użycie: rozmiar-apk.sh"

exit "$((failures > 0 ? 1 : 0))"
