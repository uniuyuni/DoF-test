#!/bin/bash
# リリース版 APK を作り、dist/DoFTest-<版>.apk に置く。
# リリースもデバッグ鍵で署名する設定 (app/build.gradle.kts) なので、そのまま端末に入れられる。
# 使い方: ./build_app.sh            → APK を作るだけ
#         ./build_app.sh --install  → つないだ端末にも入れる (adb)
set -euo pipefail
cd "$(dirname "$0")"

# システムに JDK が無ければ Android Studio 同梱のものを使う
if [ -z "${JAVA_HOME:-}" ] && ! /usr/libexec/java_home >/dev/null 2>&1; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi

./gradlew assembleRelease

version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
apk="dist/DoFTest-$version.apk"
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk "$apk"
echo "作成: $apk"

if [ "${1:-}" = "--install" ]; then
    adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
    "$adb" install -r "$apk"
fi
