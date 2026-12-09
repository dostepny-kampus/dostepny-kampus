#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -uo pipefail

# Test kontroli regresji rozmiaru (wydajnosc-regresja.sh) na plikach tymczasowych: wynik PR i historia z gałęzi danych.
script="$(cd "$(dirname "$0")" && pwd)/wydajnosc-regresja.sh"
workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT
failures=0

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

pr="$workdir/pr.json"
historia="$workdir/historia.jsonl"
printf '{"apk_bajty": 1000000, "metody": 1000, "pliki_dex": 2}\n' >"$pr"
baza='{"sha": "abcdef0123456789", "data": "2026-11-16", "apk_bajty": 1000000, "metody": 1000}'

rm -f "$historia"
check "brak historii nie przerywa kontroli" 0 "Brak wartości bazowej" "$pr" "$historia"

printf '%s\n' '{"sha": "a", "data": "2026-11-01", "start_ms": {"p50": 900}}' >"$historia"
check "historia bez miar rozmiaru nie daje bazy" 0 "Brak wartości bazowej" "$pr" "$historia"

printf '%s\n' "$baza" >"$historia"
check "wzrost w progu przechodzi" 0 "Miary w progu 10%" "$pr" "$historia"

printf '%s\n' '{"apk_bajty": 1110000, "metody": 1000, "pliki_dex": 2}' >"$workdir/duzy.json"
check "wzrost APK ponad 10% nie przechodzi" 1 "Rozmiar APK (bajty): +11.0% (próg 10%)" "$workdir/duzy.json" "$historia"

printf '%s\n' '{"apk_bajty": 1000000, "metody": 1101, "pliki_dex": 2}' >"$workdir/metody.json"
check "wzrost liczby metod ponad 10% nie przechodzi" 1 "Liczba metod: +10.1%" "$workdir/metody.json" "$historia"

printf '%s\n' '{"apk_bajty": 1100000, "metody": 1100, "pliki_dex": 2}' >"$workdir/rowno.json"
check "wzrost dokładnie 10% przechodzi" 0 "Miary w progu" "$workdir/rowno.json" "$historia"

printf '%s\n' '{"apk_bajty": 500000, "metody": 500, "pliki_dex": 2}' >"$workdir/spadek.json"
check "spadek poniżej bazy nie jest błędem" 0 "Miary w progu" "$workdir/spadek.json" "$historia"

printf '%s\n' '{"sha": "stara", "data": "2026-10-01", "apk_bajty": 500, "metody": 100}' >"$historia"
printf '%s\n' "$baza" >>"$historia"
printf '%s\n' '{uszkodzony' >>"$historia"
printf '%s\n' '{"apk_bajty": 1000000, "metody": 1050, "pliki_dex": 2}' >"$workdir/pr5.json"
check "bazą jest ostatni poprawny wpis, uszkodzone linie są pomijane" 0 "| Liczba metod | 1000 | 1050 | +5.0% |" "$workdir/pr5.json" "$historia"
check "komunikat podaje commit bazy" 0 "Baza: commit abcdef012345" "$workdir/pr5.json" "$historia"

exit "$((failures > 0 ? 1 : 0))"
