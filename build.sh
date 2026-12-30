#!/bin/bash
set -eu
SDK=${SDK:-/tmp/sdk}
echo "eea36124087fed26c59996a4761519458e3bd185e8ea9d9865ad8760c4a1d989  assets/ko.zip" | sha256sum -c -
export PATH=$SDK/android-15:$PATH
J=$SDK/android-35/android.jar
mkdir -p out/v171classes out/lib/arm64-v8a
cp $SDK/libsherpa-onnx-jni.so out/lib/arm64-v8a/
cp $SDK/{jna,vosk}/jni/arm64-v8a/*.so out/lib/arm64-v8a/
cp ${AI:-/tmp/ai}/arm/libbrain.so out/lib/arm64-v8a/
cp ${AI:-/tmp/ai}/voice-arm/libvoice.so out/lib/arm64-v8a/
java -jar $SDK/ecj-3.38.0.jar -nowarn -1.8 -proc:none -bootclasspath "$J:$SDK/android-15/core-lambda-stubs.jar" -cp "$SDK/vosk/classes.jar:$SDK/jna/classes.jar:$SDK/jsoup.jar:$SDK/okhttp.jar:$SDK/okio.jar:$SDK/sherpa.jar" -d out/v171classes Second.java Witness.java Cross.java Main.java Research.java Followup.java Evidence.java Brain.java BuffyModel.java ModelFile.java LocalSpeech.java Utterance.java Visuals.java Web.java
d8 --min-api 28 --lib "$J" --output out out/v171classes/app/sidekick/guide/*.class $SDK/{jna,vosk}/classes.jar $SDK/jsoup.jar $SDK/okhttp.jar $SDK/okio.jar $SDK/sherpa.jar
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$J" -F out/raw.apk
cd out
zip -q raw.apk classes.dex lib/arm64-v8a/*.so
head_file=${BUFFY_ADAPTER:-/tmp/buffy-lm/buffy-head.bin}
if [[ -f "$head_file" ]]; then
 test "$(sha256sum "$head_file" | cut -d' ' -f1)" = d4a0c59e3a550021d8eadc9906558e27b602927eee34437cbdd6647d1621b567
 mkdir -p assets
 cp "$head_file" assets/buffy-head.bin
 zip -q -0 raw.apk assets/buffy-head.bin
fi
if [[ "${BUNDLE:-0}" = 1 ]]; then mkdir -p assets; ln -sf "${AI:-/tmp/ai}/q.gguf" assets/q.gguf; zip -q -0 raw.apk assets/q.gguf; fi
zipalign -f 4 raw.apk aligned.apk
apksigner sign --ks $SDK/side.jks --ks-pass file:$SDK/pass --out Buffy.apk aligned.apk
apksigner verify --verbose Buffy.apk
