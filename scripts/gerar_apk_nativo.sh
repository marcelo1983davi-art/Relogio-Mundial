#!/usr/bin/env bash
set -euo pipefail

# Gera o APK Android nativo (alarme toca com o app fechado) e publica na Release.
VERSAO_NOME="1.2.3"
VERSAO_CODE="5"
APK_NOME="relogio-mundial-${VERSAO_NOME}-${VERSAO_CODE}.apk"
TAG="apk-v${VERSAO_NOME}-${VERSAO_CODE}"

KS_PASS="$(printf '%s' "${ANDROID_KEYSTORE_PASSWORD}" | tr -d '\r\n' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
printf '%s' "${ANDROID_KEYSTORE_BASE64}" | tr -d '\r\n ' | base64 -d > /tmp/android.keystore
export KEYSTORE_PATH=/tmp/android.keystore
export KEYSTORE_PASSWORD="${KS_PASS}"

# Ícone do app a partir do ícone publicado do site.
mkdir -p android-native/app/src/main/res/drawable-nodpi
cp icons/icon-512.png android-native/app/src/main/res/drawable-nodpi/ic_launcher.png

cd android-native
gradle assembleRelease --no-daemon
cd ..

APK_PATH="android-native/app/build/outputs/apk/release/app-release.apk"
cp "${APK_PATH}" "/tmp/${APK_NOME}"

# Publica na Release (cria ou substitui o arquivo).
if gh release view "${TAG}" >/dev/null 2>&1; then
  gh release upload "${TAG}" "/tmp/${APK_NOME}" --clobber
else
  gh release create "${TAG}" "/tmp/${APK_NOME}" \
    --title "Relógio Mundial ${VERSAO_NOME} (APK Android)" \
    --notes "APK Android do Relógio Mundial: o alarme toca mesmo com o aplicativo fechado."
fi
echo "APK publicado: ${APK_NOME}"
