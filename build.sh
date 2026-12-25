#!/bin/bash
# Ubuntu 24.04: sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk-headless
# Пароль ключа спрашивается при сборке.
set -e
cd "$(dirname "$0")"
[ -f a33.jar ] || curl -sSfL -o a33.jar https://raw.githubusercontent.com/Sable/android-platforms/master/android-33/android.jar
if [ ! -f key.jks ]; then
  echo "key.jks не найден, создаю новый ключ. Такой APK не установится поверх официального релиза."
  keytool -genkeypair -keystore key.jks -alias k -keyalg RSA -validity 10000 -dname CN=dev
fi
rm -rf obj bin gen out; mkdir obj bin gen out
aapt package -f -m -J gen -M AndroidManifest.xml -S res -A assets -I a33.jar -F bin/u.apk
javac -encoding utf-8 -source 8 -target 8 -bootclasspath a33.jar -d obj src/me/ya/app/*.java src/org/chromium/support_lib_boundary/*.java gen/me/ya/app/R.java
dalvik-exchange --dex --min-sdk-version=24 --output=bin/classes.dex obj
(cd bin && aapt add u.apk classes.dex)
zipalign -f 4 bin/u.apk bin/a.apk
apksigner sign --ks key.jks --out out/YammyAnime.apk bin/a.apk
apksigner verify out/YammyAnime.apk && echo "Готово: out/YammyAnime.apk"
