# Buffy 빌드

Linux x86_64에서 Bash, JDK 17, Python 3, CMake, zip, unzip, curl을 사용합니다. Gradle 없이 Android 도구를 호출합니다. 서명 키와 모델은 Git에서 제외합니다.

## 빌드 입력

- `SDK` 기본값은 `/tmp/sdk`입니다. Android SDK 플랫폼 35의 android.jar를 `$SDK/android-35/`에, Build Tools 35의 aapt, d8, zipalign, apksigner 및 라이브러리를 `$SDK/android-15/`에 둡니다. 디렉터리 이름은 build.sh 기준입니다.
- Maven Central의 org.eclipse.jdt:ecj:3.38.0은 `ecj-3.38.0.jar`, org.jsoup:jsoup:1.18.3은 `jsoup.jar`, com.squareup.okhttp3:okhttp:3.14.9는 `okhttp.jar`, com.squareup.okio:okio:1.17.5는 `okio.jar`로 SDK 폴더에 저장합니다.
- com.alphacephei:vosk-android:0.3.70 및 net.java.dev.jna:jna:5.17.0의 AAR을 각각 SDK 폴더의 vosk, jna 하위 폴더에 풉니다. classes.jar와 jni/arm64-v8a가 필요합니다.
- `AI` 기본값은 `/tmp/ai`입니다. [Android NDK r27c](https://developer.android.com/ndk/downloads/older_releases)와 [llama.cpp b6000](https://github.com/ggml-org/llama.cpp/releases/tag/b6000)을 각각 AI 폴더의 android-ndk-r27c, llama.cpp-b6000에 풉니다.

## 실행

저장소 루트에서 실행합니다. 본인 소유의 키를 사용하세요. 공식 APK와 서명이 다른 빌드는 공식 앱을 덮어쓸 수 없습니다.

```bash
export SDK=/tmp/sdk AI=/tmp/ai
# sherpa-onnx JNI와 Java API는 같은 버전을 사용합니다.
base=https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.12.26
curl -fsSL "$base/sherpa-onnx-v1.12.26.jar" -o "$SDK/sherpa.jar"
curl -fsSL "$base/sherpa-onnx-v1.12.26-android-static-link-onnxruntime.tar.bz2" -o "$SDK/sherpa.tar.bz2"
echo "6ecc577069e451602b080164d5699a70a354d73395682c887881bad2c56bf846  $SDK/sherpa.jar" | sha256sum -c -
echo "7e8c758dc306ad88eb5a45c31f4d22a149f88677d4e7402bbad22320d09be696  $SDK/sherpa.tar.bz2" | sha256sum -c - &&
 tar -xOjf "$SDK/sherpa.tar.bz2" ./jniLibs/arm64-v8a/libsherpa-onnx-jni.so >"$SDK/libsherpa-onnx-jni.so"
curl -fL https://alphacephei.com/vosk/models/vosk-model-small-ko-0.22.zip -o assets/ko.zip
bash engine/build.sh
curl -fL https://codeload.github.com/ggml-org/whisper.cpp/tar.gz/refs/tags/v1.8.3 -o "$AI/whisper.tgz"
curl -fL https://files.pythonhosted.org/packages/89/34/e2de2d97f3288512b9ea56f92e7452f8207eb5a0096500badf9dfd48f5e6/webrtcvad-2.0.10.tar.gz -o "$AI/vad.tgz"
echo "870ba21409cdf66697dc4db15ebdb13bc67037d76c7cc63756c81471d8f1731a  $AI/whisper.tgz" | sha256sum -c - && tar -xzf "$AI/whisper.tgz" -C "$AI"
echo "f1bed2fb25b63fb7b1a55d64090c993c9c9167b28485ae0bcdd81cf6ede96aea  $AI/vad.tgz" | sha256sum -c - && tar -xzf "$AI/vad.tgz" -C "$AI"
bash engine/speech/build.sh
# 최초 1회만 실행합니다. pass는 줄 하나로 작성하고 키와 같은 암호를 사용합니다.
umask 077
test -e "$SDK/pass" || openssl rand -hex 24 > "$SDK/pass"
test -e "$SDK/side.jks" || keytool -genkeypair -keystore "$SDK/side.jks" -alias buffy -keyalg RSA -keysize 3072 -validity 10000 -storepass:file "$SDK/pass" -dname "CN=Buffy Local"
bash build.sh
```

결과는 `out/Buffy.apk`입니다. 빌드 시 [Vosk 한국어 모델](https://alphacephei.com/vosk/models)의 해시를 확인합니다. 언어 모델은 앱에서 받아 사용합니다. `release.sh`는 공식 저장소와 서명용 배포 도구입니다. 개인 빌드에서는 실행하지 마세요.

### Buffy 전용 모델

공식 APK의 `assets/buffy-head.bin`은 Qwen3 1.7B용 rank-4 출력 가중치입니다. 모델 파일은 저장소에 넣지 않습니다. 동일한 빌드에는 공식 APK에서 이 파일을 추출하고 `BUFFY_ADAPTER` 환경 변수에 절대 경로를 지정하세요. 기본 경로는 `/tmp/buffy-lm/buffy-head.bin`입니다. 빌드 시 SHA-256이 다르면 중단합니다. 파일이 없으면 전용 모델 없이 빌드됩니다. JNI가 바뀌었으므로 `bash engine/build.sh`로 네이티브 라이브러리도 다시 만드세요.

## 테스트

테스트는 /tmp/sdk, /tmp/ai를 가정합니다. SDK 폴더에 org.json:json의 json.jar를 두고 Playwright Python과 /usr/bin/chromium을 설치합니다. `python3 -m http.server 8868 --bind 127.0.0.1 -d assets` 실행 중 별도 셸에서 `bash tests/regress.sh`를 실행합니다.

실제 검색 테스트는 tests/host.sh의 프록시를 환경에 맞게 설정하고 /tmp/ai/host/brain을 같은 폴더의 sidekick-cli로 연결합니다. README의 GGUF 파일을 /tmp/ai/q.gguf로 저장하고 캡처 폴더 /workspace/shared를 준비한 후 `bash tests/live.sh local '앞 대화' '질문'`을 실행합니다. 모의 음성 입력의 일부가 외부 웹 검색으로 전송되므로 개인정보를 사용하지 마세요.

## 공식 배포

검증한 소스를 main에 올리고 `bash release.sh`를 실행합니다. GitHub CLI, jq, Python 3와 공식 서명이 필요합니다. 새 버전의 초안에 APK를 올리고 GitHub가 계산한 SHA-256과 로컬 파일의 해시가 같은지 확인한 다음 공개합니다. 새 릴리스가 최신으로 조회된 뒤에만 이전 정식 버전의 릴리스를 정리합니다. 소스 태그는 유지합니다.

일반 업로드가 실패하고 초안이 비어 있으면 `stage-release.sh`가 공개용으로 서명된 APK와 체크섬을 임시 브랜치로 전달합니다. GitHub Actions가 이를 초안에 업로드하면 브랜치를 삭제합니다. main에는 APK를 커밋하지 않습니다. 임시 브랜치를 삭제해도 Git 객체가 즉시 제거되지는 않으므로 비공개 자료는 이 경로로 전달하면 안 됩니다.
