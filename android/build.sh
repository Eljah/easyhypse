#!/usr/bin/env bash
set -euo pipefail
root=$PWD
sdk=${ANDROID_HOME:?Set ANDROID_HOME}
bt=$sdk/build-tools/35.0.0
api=$sdk/platforms/android-36/android.jar
v=1.13.1
central=https://repo.maven.apache.org/maven2/com/badlogicgames/gdx
out=$root/target/site
mkdir -p target/android
cd target/android
mkdir -p src classes dex res/drawable
cp "$out/icon192.png" res/drawable/icon.png
# Use libGDX's standard Activity keyboard provider. This game has no text
# fields, Fragment or AndroidX view hierarchy.
curl -fsSL --retry 3 "$central/gdx-backend-android/$v/gdx-backend-android-$v-sources.jar" -o backend.jar
echo '8eab75e5a60dfcb359d9a5a7c4cc8d08735986503bc97c7eb45d2e546b5d55a1  backend.jar' | sha256sum -c -
unzip -qo backend.jar '*.java' -x '*AndroidFragmentApplication.java' '*AndroidXKeyboardHeightProvider.java' -d src
sed -i '/^import .*AndroidXKeyboardHeightProvider;/d;s/new AndroidXKeyboardHeightProvider(/new StandardKeyboardHeightProvider(/' src/com/badlogic/gdx/backends/android/AndroidApplication.java
repo=$HOME/.m2/repository/com/badlogicgames/gdx
core=$repo/gdx/$v/gdx-$v.jar
loader=$(find "$repo/gdx-jnigen-loader" -name 'gdx-jnigen-loader-[0-9]*.jar' ! -name '*-sources.jar' |sort -V|tail -1)
test -s "$loader"
curl -fsSL --retry 3 "$central/gdx-backend-android/$v/gdx-backend-android-$v.aar" -o backend.aar
echo '8ec3def7d7c26c0104e0edfdd78ffddefe63f84f84374a9aaa2e11ad4ac2a093  backend.aar' | sha256sum -c -
unzip -qo backend.aar 'res/*'
"$bt/aapt2" compile --dir res -o res.zip
"$bt/aapt2" link -I "$api" -A "$root/assets" --manifest "$root/android/AndroidManifest.xml" --version-code "${GITHUB_RUN_NUMBER:-1}" --java src --extra-packages com.badlogic.gdx.backends.android -o raw.apk res.zip
javac -encoding UTF-8 -source 11 -target 11 -proc:none -cp "$core:$loader:$api" -d classes $(find src "$root/src/main/java/org/easyhypse/game" -name '*.java') "$root/android/AndroidGame.java"
jar cf app.jar -C classes .
"$bt/d8" --min-api 26 --lib "$api" --output dex app.jar "$core" "$loader"
for abi in armeabi-v7a arm64-v8a x86 x86_64; do
 mkdir -p "lib/$abi"
 curl -fsSL --retry 3 "$central/gdx-platform/$v/gdx-platform-$v-natives-$abi.jar" -o "$abi.jar"
 unzip -p "$abi.jar" libgdx.so >"lib/$abi/libgdx.so"
 test -s "lib/$abi/libgdx.so"
done
zip -q raw.apk lib/*/*.so
zip -qj raw.apk dex/classes*.dex
"$bt/zipalign" -f -P 16 4 raw.apk aligned.apk
if [[ -n "${ANDROID_KEYSTORE_B64:-}" ]]; then
 printf '%s' "$ANDROID_KEYSTORE_B64" | base64 -d >sign.p12
else
 export ANDROID_PASS=$(openssl rand -hex 24)
 keytool -genkeypair -alias easyhypse -keyalg RSA -keysize 3072 -validity 10000 -keystore sign.p12 -storepass:env ANDROID_PASS -dname "CN=Easyhypse Android, O=Eljah"
fi
apk=$out/easyhypse.apk
"$bt/apksigner" sign --ks sign.p12 --ks-pass env:ANDROID_PASS --out "$apk" aligned.apk
"$bt/apksigner" verify --verbose --print-certs "$apk"
"$bt/aapt" dump badging "$apk" >badging
grep -E '^(package:|native-code:|launchable-activity:)' badging
grep -q "launchable-activity: name='org.easyhypse.AndroidGame'" badging
cd "$out"
sha256sum easyhypse.apk >>SHA256SUMS

# Build an upload bundle separately from the direct download APK.
cd "$root/target/android"
"$bt/aapt2" link --proto-format -I "$api" -A "$root/assets" --manifest "$root/android/AndroidManifest.xml" --version-code "${GITHUB_RUN_NUMBER:-1}" -o proto.zip res.zip
unzip -qo proto.zip -d base
mkdir -p base/manifest
mv base/AndroidManifest.xml base/manifest/
cp -r lib dex base/
(cd base && zip -qr ../base.zip .)
curl -fsSL --retry 3 https://github.com/google/bundletool/releases/download/1.18.2/bundletool-all-1.18.2.jar -o bundletool.jar
echo '378b5434cd1378bef6b2bc527b8c7f0ff2584b273830335bce54d6d0813c8584  bundletool.jar' | sha256sum -c -
java -jar bundletool.jar build-bundle --modules=base.zip --output=../easyhypse.aab --overwrite
java -jar bundletool.jar validate --bundle=../easyhypse.aab
if [[ -n "${ANDROID_KEYSTORE_B64:-}" ]]; then
 jarsigner -keystore sign.p12 -storepass:env ANDROID_PASS ../easyhypse.aab easyhypse
 jarsigner -verify ../easyhypse.aab
fi

cd "$root"
bash quest/build.sh
