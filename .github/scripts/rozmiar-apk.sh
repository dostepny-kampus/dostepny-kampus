#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Mierzy plik APK i wypisuje jeden obiekt JSON: `apk_bajty` (rozmiar pliku), `metody` (suma `method_ids_size`
# z nagłówków wszystkich plików classes*.dex; to pula identyfikatorów metod zadeklarowanych i wywoływanych, jak
# w narzędziu dexcount) i `pliki_dex`. Inne pliki w archiwum, także o nazwie *.dex, się nie liczą.
# Użycie: rozmiar-apk.sh plik.apk. Kod wyjścia: 0 = pomiar, 1 = brak pliku, nie-APK albo brak poprawnego dex.
apk="${1:?Użycie: rozmiar-apk.sh plik.apk}"
"${PYTHON:-python3}" - "$apk" <<'PY'
import json
import os
import re
import struct
import sys
import zipfile

sys.stdout.reconfigure(encoding="utf-8")
DEX_HEADER_BYTES = 0x60
METHOD_IDS_SIZE_OFFSET = 0x58


def fail(text):
    print(f"::error title=Rozmiar APK::{text}", file=sys.stderr)
    sys.exit(1)


apk = sys.argv[1]
if not os.path.isfile(apk) or not zipfile.is_zipfile(apk):
    fail(f"{apk} nie jest archiwum APK.")

methods = 0
dex_files = 0
with zipfile.ZipFile(apk) as archive:
    for name in archive.namelist():
        if not re.fullmatch(r"classes\d*\.dex", name):
            continue
        with archive.open(name) as dex:
            header = dex.read(DEX_HEADER_BYTES)
        if len(header) < DEX_HEADER_BYTES or header[:4] != b"dex\n":
            fail(f"{name} nie jest plikiem dex.")
        methods += struct.unpack_from("<I", header, METHOD_IDS_SIZE_OFFSET)[0]
        dex_files += 1

if dex_files == 0:
    fail(f"{apk} nie zawiera plików classes*.dex.")
print(json.dumps({"apk_bajty": os.path.getsize(apk), "metody": methods, "pliki_dex": dex_files}, ensure_ascii=False))
PY
