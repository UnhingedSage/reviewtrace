#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" backend/src/main/java/com/reviewtrace/detection/DetectionEngine.java backend/src/test/java/com/reviewtrace/detection/DetectionEvaluation.java
java -cp "$tmp" com.reviewtrace.detection.DetectionEvaluation
