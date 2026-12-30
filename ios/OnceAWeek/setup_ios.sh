#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

echo "OnceAWeek – iOS-Projekt wird vorbereitet..."

if ! command -v xcodegen >/dev/null 2>&1; then
  if command -v brew >/dev/null 2>&1; then
    echo "Installiere XcodeGen über Homebrew..."
    brew install xcodegen
  else
    echo "Homebrew wurde nicht gefunden. Installiere Homebrew (https://brew.sh) oder XcodeGen manuell."
    exit 1
  fi
fi

xcodegen generate
echo "Fertig! Öffne OnceAWeek.xcodeproj in Xcode..."
open OnceAWeek.xcodeproj
