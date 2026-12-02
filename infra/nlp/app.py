# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Lokalna usługa NLP i syntezy mowy: Visegrad Emotion RoBERTa (/emotion) oraz Piper (/tts)."""

from __future__ import annotations

import array
import io
import os
import tarfile
import urllib.request
import wave
from pathlib import Path
from typing import Any, Callable

from fastapi import FastAPI, HTTPException, Response
from pydantic import BaseModel, Field

EMOTION_MODEL_ID = os.environ.get(
    "DK_EMOTION_MODEL", "visegradmedia-emotion/Emotion_RoBERTa_polish6"
)
PIPER_VOICE = os.environ.get("DK_PIPER_VOICE", "vits-piper-pl_PL-gosia-medium")
PIPER_URL = os.environ.get(
    "DK_PIPER_URL",
    "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"
    f"{PIPER_VOICE}.tar.bz2",
)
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


def _encode_pcm16_wav(samples: list[float], sample_rate: int) -> bytes:
    """Koduje próbki zmiennoprzecinkowe -1..1 do 16-bitowego PCM WAV w pamięci."""
    pcm = array.array("h", (max(-32768, min(32767, int(s * 32767.0))) for s in samples))
    buffer = io.BytesIO()
    with wave.open(buffer, "wb") as wav_file:
        wav_file.setnchannels(1)
        wav_file.setsampwidth(2)
        wav_file.setframerate(sample_rate)
        wav_file.writeframes(pcm.tobytes())
    return buffer.getvalue()


class LocalModels:
    """Leniwe ładowanie lokalnych modeli RoBERTa i Piper (ONNX) do katalogu modeli."""

    def __init__(self) -> None:
        self._classifier: Any | None = None
        self._tts: Any | None = None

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
        if self._tts is None:
            self._tts = self._load_piper()
        audio = self._tts.generate(text, sid=0, speed=1.0)
        return _encode_pcm16_wav(list(audio.samples), int(audio.sample_rate))

    def _load_piper(self) -> Any:
        import sherpa_onnx

        voice_dir = MODELS_DIR / "piper" / PIPER_VOICE
        if not voice_dir.is_dir():
            piper_root = MODELS_DIR / "piper"
            piper_root.mkdir(parents=True, exist_ok=True)
            archive = piper_root / f"{PIPER_VOICE}.tar.bz2"
            urllib.request.urlretrieve(PIPER_URL, archive)
            with tarfile.open(archive, "r:bz2") as tar:
                tar.extractall(path=piper_root, filter="data")
            archive.unlink(missing_ok=True)
        model_file = next(voice_dir.glob("*.onnx"))
        config = sherpa_onnx.OfflineTtsConfig(
            model=sherpa_onnx.OfflineTtsModelConfig(
                vits=sherpa_onnx.OfflineTtsVitsModelConfig(
                    model=str(model_file),
                    tokens=str(voice_dir / "tokens.txt"),
                    data_dir=str(voice_dir / "espeak-ng-data"),
                ),
                num_threads=2,
            )
        )
        return sherpa_onnx.OfflineTts(config)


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
