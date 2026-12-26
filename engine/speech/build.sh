set -e
export AI=${AI:-/tmp/ai}
export PATH="$AI/tools/cmake/data/bin:$PATH"
N=$AI/android-ndk-r27c
test -f "$N/build/cmake/android.toolchain.cmake"
cmake -S engine/speech -B "$AI/voice-arm" -DCMAKE_BUILD_TYPE=Release -DCMAKE_TOOLCHAIN_FILE="$N/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-28 -DANDROID_STL=c++_static -DGGML_CPU_ARM_ARCH=armv8-a
cmake --build "$AI/voice-arm" --target whisper -j4
cmake --build "$AI/voice-arm" --target voice -j4
"$N/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" "$AI/voice-arm/libvoice.so"
