#include <jni.h>
#include <atomic>
#include <algorithm>
#include <vector>
#include <string>
#include "whisper.h"
#include "webrtc/common_audio/vad/include/webrtc_vad.h"

#define JNI(type,name) extern "C" JNIEXPORT type JNICALL Java_app_sidekick_guide_LocalSpeech_##name
struct Engine {
    std::atomic<bool> stopped{false};
    whisper_context *model = nullptr;
    VadInst *vad = nullptr;
    ~Engine() {
        if (vad) WebRtcVad_Free(vad);
        if (model) whisper_free(model);
    }
};

JNI(jlong,open)(JNIEnv *env, jclass, jstring path) {
    const char *file = env->GetStringUTFChars(path, nullptr);
    auto params = whisper_context_default_params();
    params.use_gpu = false;
    auto *e = new Engine;
    e->model = whisper_init_from_file_with_params(file, params);
    env->ReleaseStringUTFChars(path, file);
    if (!e->model || WebRtcVad_Create(&e->vad) || WebRtcVad_Init(e->vad) || WebRtcVad_set_mode(e->vad, 2)) {
        delete e;
        return 0;
    }
    return reinterpret_cast<jlong>(e);
}
JNI(void,cancelDecode)(JNIEnv *, jclass, jlong ptr) {
    reinterpret_cast<Engine *>(ptr)->stopped.store(true);
}
JNI(void,freeEngine)(JNIEnv *, jclass, jlong ptr) {
    delete reinterpret_cast<Engine *>(ptr);
}
JNI(jboolean,voiced)(JNIEnv *env, jclass, jlong ptr, jshortArray frame) {
    short pcm[320];
    env->GetShortArrayRegion(frame, 0, 320, pcm);
    return WebRtcVad_Process(reinterpret_cast<Engine *>(ptr)->vad, 16000, pcm, 320) == 1;
}
JNI(jbyteArray,decode)(JNIEnv *env, jclass, jlong ptr, jshortArray audio, jstring words, jint threads, jint min_context) {
    auto *ctx = reinterpret_cast<Engine *>(ptr)->model;
    int n = env->GetArrayLength(audio);
    std::vector<float> pcm(n);
    auto *samples = env->GetShortArrayElements(audio, nullptr);
    for (int i=0; i<n; ++i) pcm[i] = samples[i] / 32768.f;
    env->ReleaseShortArrayElements(audio, samples, JNI_ABORT);
    auto p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.abort_callback = [](void *data) { return static_cast<Engine *>(data)->stopped.load(); };
    p.abort_callback_user_data = reinterpret_cast<Engine *>(ptr);
    p.language = "ko";
    p.no_context = p.no_timestamps = p.single_segment = p.suppress_nst = true;
    p.print_progress = p.print_realtime = p.print_timestamps = false;
    p.greedy.best_of = 1;
    p.temperature_inc = 0;
    p.n_threads = threads;
    // Reserve more acoustic context for longer questions.
    p.audio_ctx = std::max<int>(min_context, n/320 + 64);
    p.max_tokens = 80;
    p.initial_prompt = env->GetStringUTFChars(words, nullptr);
    int rc = whisper_full(ctx, p, pcm.data(), n);
    env->ReleaseStringUTFChars(words, p.initial_prompt);
    if (rc) return nullptr;
    std::string text;
    for (int i=0; i<whisper_full_n_segments(ctx); ++i)
        if (whisper_full_get_segment_no_speech_prob(ctx,i) < .65f)
            text += whisper_full_get_segment_text(ctx,i);
    auto result = env->NewByteArray(text.size());
    env->SetByteArrayRegion(result,0,text.size(),reinterpret_cast<const jbyte *>(text.data()));
    return result;
}
