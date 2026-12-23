set -e
export AI=${AI:-/tmp/ai}
export PATH="$AI/tools/cmake/data/bin:$PATH"
N=$AI/android-ndk-r27c
test -f "$N/build/cmake/android.toolchain.cmake"
cmake -S engine -B "$AI/arm" -DCMAKE_BUILD_TYPE=Release -DCMAKE_TOOLCHAIN_FILE="$N/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-28 -DANDROID_STL=c++_static -DGGML_CPU_ARM_ARCH=armv8-a
cmake --build "$AI/arm" --target llama -j4
cmake --build "$AI/arm" --target brain -j4
"$N/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" "$AI/arm/libbrain.so"
cmake -S engine -B "$AI/host" -DCMAKE_BUILD_TYPE=Release -DGGML_NATIVE=ON
cmake --build "$AI/host" --target brain -j4
