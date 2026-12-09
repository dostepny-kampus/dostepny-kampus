#!/usr/bin/env python3
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Dostępny Kampus — zaczep MkDocs: strona pokrycia scenariuszy testami i tabele macierzy śledzenia powstają przy
każdej budowie dokumentacji."""

from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_ids  # noqa: E402  (ścieżka do skryptu dodana wyżej)

MATRIX_PAGE = "wymagania/sledzenie.md"
_corpus: list[check_ids.Corpus] = []


def on_pre_build(config: object) -> None:
    """Zapisuje stronę pokrycia z bieżących scenariuszy i testów, zanim MkDocs zbierze pliki dokumentacji.

    Gwarantuje: strona odpowiada plikom w katalogu roboczym; nie jest przechowywana w repozytorium.
    Wyjątki: OSError/UnicodeDecodeError przy błędzie odczytu albo zapisu zatrzymują budowę.
    """
    docs = Path(config["docs_dir"])
    root = check_ids.ROOT
    corpus = check_ids.collect(docs, root / "specs", root / "android", root / "backend")
    _corpus[:] = [corpus]
    check_ids.write_coverage(docs, corpus)


def on_page_markdown(markdown: str, page: object, **_: object) -> str:
    """Wstawia tabele macierzy śledzenia w puste bloki strony MATRIX_PAGE; inne strony zwraca bez zmian.

    Gwarantuje: tabele odpowiadają plikom z tej samej budowy (on_pre_build); w repozytorium bloki zostają puste,
    więc PR z nowymi scenariuszami nie mają konfliktu w tej stronie (#3271).
    """
    if page.file.src_uri != MATRIX_PAGE or not _corpus:
        return markdown
    return check_ids.fill_matrix(markdown, _corpus[0])
