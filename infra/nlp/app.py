# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Lokalna usługa NLP i syntezy mowy: Visegrad Emotion RoBERTa (/emotion) oraz Piper (/tts)."""

from __future__ import annotations

import io
import os
import wave
from pathlib import Path
from typing import Any, Callable

from fastapi import FastAPI, HTTPException, Response
from pydantic import BaseModel, Field

EMOTION_MODEL_ID = os.environ.get(
    "DK_EMOTION_MODEL", "visegradmedia-emotion/Emotion_RoBERTa_polish6"
)
PIPER_VOICE = os.environ.get("DK_PIPER_VOICE", "pl_PL-gosia-medium")
MODELS_DIR = Path(os.environ.get("DK_NLP_MODELS", "/models"))
MAX_TEXT_LENGTH = 500

TONE_BY_LABEL = {
    "anger": "CALM",
    "disgust": "CALM",
    "sadness": "CALM",
    "fear": "REASSURING",
    "joy": "NEUTRAL",
    "neutral": "NEUTRAL",
    "none": "NEUTRAL",
}


class TextRequest(BaseModel):
    """Wejście tekstowe ograniczone długością bez logowania treści wypowiedzi (NFR-57)."""

    text: str = Field(min_length=1, max_length=MAX_TEXT_LENGTH)


class EmotionResponse(BaseModel):
    """Wynik klasyfikacji emocji wraz z tonem odpowiedzi silnika dialogu."""

    label: str
    score: float
    tone: str


class LocalModels:
    """Leniwe ładowanie lokalnych modeli RoBERTa i Piper do katalogu pamięci podręcznej."""

    def __init__(self) -> None:
        self._classifier: Any | None = None
        self._voice: Any | None = None

    def classify(self, text: str) -> tuple[str, float]:
        """Zwraca etykietę i pewność dla pojedynczej polskiej wypowiedzi."""
        if self._classifier is None:
            from transformers import pipeline

            self._classifier = pipeline(
                "text-classification",
                model=EMOTION_MODEL_ID,
                tokenizer=EMOTION_MODEL_ID,
                device=-1,
            )
        hit = self._classifier(text, truncation=True, max_length=256)[0]
        return str(hit["label"]).lower(), float(hit["score"])

    def synthesize(self, text: str) -> bytes:
        """Syntetyzuje znormalizowany polski tekst do nagrania PCM WAV w pamięci."""
        if self._voice is None:
            from huggingface_hub import hf_hub_download
            from piper import PiperVoice

            piper_dir = MODELS_DIR / "piper"
            piper_dir.mkdir(parents=True, exist_ok=True)
            onnx = hf_hub_download(
                repo_id="rhasspy/piper-voices",
                filename=f"pl/pl_PL/gosia/medium/{PIPER_VOICE}.onnx",
                local_dir=str(piper_dir),
            )
            hf_hub_download(
                repo_id="rhasspy/piper-voices",
                filename=f"pl/pl_PL/gosia/medium/{PIPER_VOICE}.onnx.json",
                local_dir=str(piper_dir),
            )
            self._voice = PiperVoice.load(onnx)
        buffer = io.BytesIO()
        with wave.open(buffer, "wb") as wav_file:
            self._voice.synthesize(text, wav_file)
        return buffer.getvalue()


def create_app(
    classify_fn: Callable[[str], tuple[str, float]] | None = None,
    synthesize_fn: Callable[[str], bytes] | None = None,
) -> FastAPI:
    """Tworzy aplikację FastAPI z możliwością wstrzyknięcia modeli w testach."""
    models = LocalModels()
    classify = classify_fn or models.classify
    synthesize = synthesize_fn or models.synthesize
    service = FastAPI(title="Dostępny Kampus NLP", docs_url=None, redoc_url=None)

    @service.get("/health")
    def health() -> dict[str, str]:
        return {"status": "ok", "emotionModel": EMOTION_MODEL_ID, "piperVoice": PIPER_VOICE}

    @service.post("/emotion", response_model=EmotionResponse)
    def emotion(body: TextRequest) -> EmotionResponse:
        cleaned = body.text.strip()
        if not cleaned:
            raise HTTPException(status_code=400, detail="Pusty tekst wypowiedzi")
        label, score = classify(cleaned)
        tone = TONE_BY_LABEL.get(label, "NEUTRAL")
        return EmotionResponse(label=label, score=round(score, 4), tone=tone)

    @service.post("/tts")
    def tts(body: TextRequest) -> Response:
        cleaned = body.text.strip()
        if not cleaned:
            raise HTTPException(status_code=400, detail="Pusty tekst do syntezy")
        return Response(content=synthesize(cleaned), media_type="audio/wav")

    return service


app = create_app()
