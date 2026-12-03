#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IOS_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
REPO_ROOT="$(cd "$IOS_ROOT/.." && pwd)"
ANDROID_MAIN="$REPO_ROOT/app/src/main"
RES_DIR="$IOS_ROOT/MindTwist/Resources"

mkdir -p "$RES_DIR/Sprites" "$RES_DIR/Sounds" "$RES_DIR/Fonts"

cp "$ANDROID_MAIN/assets/puzzles_en.json" "$RES_DIR/puzzles_en.json"
cp "$ANDROID_MAIN/assets/sprites/"*.png "$RES_DIR/Sprites/"
cp "$ANDROID_MAIN/assets/sounds/"*.wav "$RES_DIR/Sounds/"
cp "$ANDROID_MAIN/res/font/fredoka.ttf" "$RES_DIR/Fonts/fredoka.ttf"
cp "$ANDROID_MAIN/res/font/patrick_hand.ttf" "$RES_DIR/Fonts/patrick_hand.ttf"

echo "Synced assets from $ANDROID_MAIN to $RES_DIR"
