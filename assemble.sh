#!/usr/bin/env bash
# DINOVA: tekis (papkasiz) repo fayllarini standart Android Studio loyihasiga yig'adi.
#   bash assemble.sh            -> ./build-project
#   bash assemble.sh /yo'l/dir  -> ko'rsatilgan papkaga
# Qoidalar:
#   *.kt                 -> app/src/main/java/<package yo'li>/   (package qatoridan olinadi)
#   res__<papka>__<fayl> -> app/src/main/res/<papka>/<fayl>
#   app.build.gradle.kts -> app/build.gradle.kts
set -euo pipefail

SRC="$(cd "$(dirname "$0")" && pwd)"
OUT="${1:-$SRC/build-project}"

rm -rf "$OUT"
APP="$OUT/app"
MAIN="$APP/src/main"
mkdir -p "$MAIN/java" "$MAIN/res"

cp "$SRC/settings.gradle.kts" "$SRC/build.gradle.kts" "$SRC/gradle.properties" "$OUT/"
cp "$SRC/app.build.gradle.kts" "$APP/build.gradle.kts"
cp "$SRC/proguard-rules.pro" "$APP/"
cp "$SRC/AndroidManifest.xml" "$MAIN/"
if [ -f "$SRC/debug.keystore" ]; then cp "$SRC/debug.keystore" "$OUT/"; fi

kt=0
for f in "$SRC"/*.kt; do
  pkg=$(grep -m1 '^package ' "$f" | awk '{print $2}' | tr '.' '/')
  mkdir -p "$MAIN/java/$pkg"
  cp "$f" "$MAIN/java/$pkg/"
  kt=$((kt+1))
done

rs=0
for f in "$SRC"/res__*; do
  name=$(basename "$f")
  rel="${name#res__}"
  dir="${rel%%__*}"
  file="${rel#*__}"
  mkdir -p "$MAIN/res/$dir"
  cp "$f" "$MAIN/res/$dir/$file"
  rs=$((rs+1))
done

echo "DINOVA loyihasi tayyor: $OUT  (Kotlin: $kt, resurs: $rs)"
