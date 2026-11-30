#!/bin/sh
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

set -eu

model=${DK_SPEECH_MODEL:?}
expected=${DK_SPEECH_MODEL_SHA256:?}
case "$model" in
    *[!a-zA-Z0-9._-]*|.|..) exit 1 ;;
esac
case "$expected" in
    *[!a-f0-9]*) exit 1 ;;
esac
test "${#expected}" -eq 64

name="ggml-${model}.bin"
target="/models/${name}"
verified() {
    printf '%s  %s\n' "$expected" "$1" | sha256sum -c --status
}
if verified "$target" 2>/dev/null; then
    exit 0
fi

temp=$(mktemp /models/.pobieranie.XXXXXX)
trap 'rm -f "$temp"' EXIT
repo=https://huggingface.co/ggerganov/whisper.cpp
revision=5359861c739e955e79d9a303bcbc70fb988958b1
curl --fail --silent --show-error --location --retry 3 \
    --output "$temp" "${repo}/resolve/${revision}/${name}"
verified "$temp"
mv "$temp" "$target"
