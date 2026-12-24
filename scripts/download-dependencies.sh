#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p app/libs app/src/main/assets/model
curl -fL --retry 2 https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/sherpa-onnx-2.0.4.aar -o app/libs/sherpa-onnx-2.0.4.aar
curl -fL --retry 2 https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/1.9.24/kotlin-stdlib-1.9.24.jar -o app/libs/kotlin-stdlib-1.9.24.jar
BASE=https://huggingface.co/ivrit-ai/zipformer2-66m-streaming-he/resolve/0b00d14f8f0f84bd2cd3cbc5dfcea364a5be43d1/sherpa-onnx
for file in encoder.int8.onnx decoder.int8.onnx joiner.int8.onnx tokens.txt; do
  curl -fL --retry 2 "$BASE/$file" -o "app/src/main/assets/model/$file"
done
sha256sum -c dependencies.sha256
