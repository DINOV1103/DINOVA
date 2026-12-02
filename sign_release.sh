#!/usr/bin/env bash
# DINOVA release imzolash: APK Signature Scheme v3 kalit almashtirish (key rotation).
#
#   bash sign_release.sh <imzosiz.apk> <chiqish.apk>
#
# Kalitlar manbai (bittasi):
#   DINOVA_SIGNING_PASSPHRASE  — repo'dagi shifrlangan signing.enc ni ochadi (GitHub Secret)
#   SIGNING_DIR                — tayyor papka: old/new keystore va signing.properties (faqat test uchun)
#
# Natija: Android 9+ qurilmalar yangi kalitni (lineage orqali) ko'radi, Android 8.x esa eski kalitni —
# shuning uchun 1.0/2.0 o'rnatilgan telefonlar ma'lumotni yo'qotmasdan yangilanadi.
set -euo pipefail

IN="$1"
OUT="$2"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[ -n "$SDK" ] || { echo "ANDROID_HOME topilmadi" >&2; exit 1; }
BT="$SDK/build-tools/$(ls "$SDK/build-tools" | sort -V | tail -1)"
APKSIGNER="$BT/apksigner"
ZIPALIGN="$BT/zipalign"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

if [ -n "${DINOVA_SIGNING_PASSPHRASE:-}" ]; then
  openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -in "$(dirname "$0")/signing.enc" -out "$WORK/bundle.tgz" \
    -pass env:DINOVA_SIGNING_PASSPHRASE
  tar xzf "$WORK/bundle.tgz" -C "$WORK"
elif [ -n "${SIGNING_DIR:-}" ]; then
  cp -r "$SIGNING_DIR"/. "$WORK/"
else
  echo "Imzo kaliti yo'q: DINOVA_SIGNING_PASSPHRASE yoki SIGNING_DIR kerak" >&2
  exit 2
fi

# shellcheck disable=SC1091
set -a; . "$WORK/signing.properties"; set +a

"$ZIPALIGN" -f -p 4 "$IN" "$WORK/aligned.apk"

# Eski kalit → yangi kalit zanjiri. Eski kalitga "rollback" huquqi berilmaydi:
# yangilangan telefon endi faqat eski kalit bilan imzolangan APK'ni qabul qilmaydi.
"$APKSIGNER" rotate --out "$WORK/lineage" \
  --old-signer --ks "$WORK/$OLD_KS" --ks-key-alias "$OLD_ALIAS" --ks-pass env:OLD_PASS --key-pass env:OLD_PASS \
  --new-signer --ks "$WORK/$NEW_KS" --ks-key-alias "$NEW_ALIAS" --ks-pass env:NEW_PASS --key-pass env:NEW_PASS

"$APKSIGNER" sign \
  --ks "$WORK/$OLD_KS" --ks-key-alias "$OLD_ALIAS" --ks-pass env:OLD_PASS --key-pass env:OLD_PASS \
  --next-signer --ks "$WORK/$NEW_KS" --ks-key-alias "$NEW_ALIAS" --ks-pass env:NEW_PASS --key-pass env:NEW_PASS \
  --lineage "$WORK/lineage" --rotation-min-sdk-version 28 \
  --out "$OUT" "$WORK/aligned.apk"

"$APKSIGNER" verify --verbose --print-certs "$OUT"
echo "--- lineage ---"
"$APKSIGNER" lineage --in "$OUT" --print-certs -v || true
