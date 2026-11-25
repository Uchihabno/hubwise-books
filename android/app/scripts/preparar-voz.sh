#!/usr/bin/env bash
# Baixa a voz Piper faber (sherpa-onnx, tts-models) e coloca em voz-embutida/,
# de onde o Gradle empacota no APK (assets/vozes/piper-faber). Fora do Git.
# Uso: bash android/app/scripts/preparar-voz.sh
set -euo pipefail
APP="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$APP/voz-embutida/vozes/piper-faber"
PKG="vits-piper-pt_BR-faber-medium"
URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/$PKG.tar.bz2"
SHA="7add3f923ad6bc25ca8a192805fd1a64d1b3893e4611c4a9719545a825039a83"
if [ -f "$DEST/pt_BR-faber-medium.onnx" ] && [ -f "$DEST/espeak-ng-data/phontab" ]; then echo "Voz já preparada em $DEST"; exit 0; fi
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
echo "Baixando $URL"
curl -fsSL -o "$TMP/voz.tar.bz2" "$URL"
echo "$SHA  $TMP/voz.tar.bz2" | sha256sum -c -
tar -xjf "$TMP/voz.tar.bz2" -C "$TMP"
mkdir -p "$DEST"
cp "$TMP/$PKG/pt_BR-faber-medium.onnx" "$TMP/$PKG/tokens.txt" "$DEST/"
cp -r "$TMP/$PKG/espeak-ng-data" "$DEST/"
echo "Voz pronta em $DEST"
