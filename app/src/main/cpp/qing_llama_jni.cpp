#include <android/log.h>
#include <jni.h>

#include <algorithm>
#include <atomic>
#include <cmath>
#include <mutex>
#include <string>
#include <vector>

#include "common.h"
#include "llama.h"
#include "sampling.h"

#define TAG "QingLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

std::mutex g_mutex;
llama_model *g_model = nullptr;
llama_context *g_ctx = nullptr;
int g_n_ctx = 4096;
std::atomic<bool> g_stop_requested{false};
std::atomic<double> g_last_tok_per_sec{0.0};

void android_log_cb(ggml_log_level level, const char *text, void * /*user_data*/) {
    if (!text) return;
    switch (level) {
        case GGML_LOG_LEVEL_ERROR:
            LOGE("%s", text);
            break;
        case GGML_LOG_LEVEL_WARN:
            LOGW("%s", text);
            break;
        default:
            break;
    }
}

bool is_valid_utf8(const std::string &s) {
    const auto *bytes = reinterpret_cast<const unsigned char *>(s.c_str());
    while (*bytes != 0x00) {
        int num = 0;
        if ((*bytes & 0x80) == 0x00) num = 1;
        else if ((*bytes & 0xE0) == 0xC0) num = 2;
        else if ((*bytes & 0xF0) == 0xE0) num = 3;
        else if ((*bytes & 0xF8) == 0xF0) num = 4;
        else return false;
        bytes++;
        for (int i = 1; i < num; ++i) {
            if ((*bytes & 0xC0) != 0x80) return false;
            bytes++;
        }
    }
    return true;
}

void unload_locked() {
    if (g_ctx) {
        llama_free(g_ctx);
        g_ctx = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
}

} // namespace

extern "C" JNIEXPORT void JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeInit(JNIEnv * /*env*/, jobject /*thiz*/) {
    std::lock_guard<std::mutex> lock(g_mutex);
    llama_log_set(android_log_cb, nullptr);
    llama_backend_init();
    LOGI("Qing llama.cpp backend initialized");
}

extern "C" JNIEXPORT jint JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeLoadModel(
        JNIEnv *env,
        jobject /*thiz*/,
        jstring jModelPath,
        jint nCtx,
        jint nThreads,
        jboolean useQ8Kv,
        jboolean useFlashAttn
) {
    std::lock_guard<std::mutex> lock(g_mutex);
    unload_locked();

    const char *path = env->GetStringUTFChars(jModelPath, nullptr);
    if (!path) return -1;

    llama_model_params mparams = llama_model_default_params();
    // One UI 7 (8GB RAM) safety invariant: use pure mmap (never mlock) so SystemUI never starves.
    mparams.load_mode = LLAMA_LOAD_MODE_MMAP;
    mparams.n_gpu_layers = 0;

    LOGI("Loading GGUF: %s (ctx=%d, threads=%d, q8kv=%d, fa=%d)",
         path, nCtx, nThreads, (int) useQ8Kv, (int) useFlashAttn);
    g_model = llama_model_load_from_file(path, mparams);
    env->ReleaseStringUTFChars(jModelPath, path);

    if (!g_model) {
        LOGE("Failed to load GGUF model");
        return -2;
    }

    const int safe_ctx = std::max(512, std::min(static_cast<int>(nCtx), 8192));
    const int safe_threads = std::max(1, std::min(static_cast<int>(nThreads), 8));
    g_n_ctx = safe_ctx;

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(safe_ctx);
    cparams.n_batch = 256;
    cparams.n_ubatch = 128;
    cparams.n_threads = safe_threads;
    cparams.n_threads_batch = safe_threads;
    cparams.flash_attn_type = useFlashAttn
            ? LLAMA_FLASH_ATTN_TYPE_ENABLED
            : LLAMA_FLASH_ATTN_TYPE_DISABLED;
    if (useQ8Kv) {
        cparams.type_k = GGML_TYPE_Q8_0;
        cparams.type_v = GGML_TYPE_Q8_0;
    }

    g_ctx = llama_init_from_model(g_model, cparams);
    if (!g_ctx) {
        LOGE("Failed to initialize llama context");
        llama_model_free(g_model);
        g_model = nullptr;
        return -3;
    }

    LOGI("Model loaded successfully (ctx=%d, threads=%d)", g_n_ctx, safe_threads);
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeStop(JNIEnv * /*env*/, jobject /*thiz*/) {
    g_stop_requested.store(true);
}

extern "C" JNIEXPORT jdouble JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeLastTokensPerSec(JNIEnv * /*env*/, jobject /*thiz*/) {
    return g_last_tok_per_sec.load();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeGenerate(
        JNIEnv *env,
        jobject /*thiz*/,
        jstring jPrompt,
        jint maxTokens,
        jfloat temperature,
        jfloat topP,
        jint topK,
        jfloat repeatPenalty,
        jobject callbackObj
) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_ctx) {
        return -1;
    }

    g_stop_requested.store(false);
    g_last_tok_per_sec.store(0.0);

    const char *prompt_c = env->GetStringUTFChars(jPrompt, nullptr);
    if (!prompt_c) return -2;
    std::string prompt(prompt_c);
    env->ReleaseStringUTFChars(jPrompt, prompt_c);

    jclass cbClass = env->GetObjectClass(callbackObj);
    jmethodID onTokenMethod = env->GetMethodID(cbClass, "onToken", "(Ljava/lang/String;)V");
    if (!onTokenMethod) {
        LOGE("TokenCallback.onToken(String) not found");
        return -3;
    }

    // Clear KV cache cleanly for deterministic multi-turn ChatML prompts
    llama_memory_clear(llama_get_memory(g_ctx), false);

    // Tokenize formatted Qwen3 ChatML prompt (special tokens enabled)
    std::vector<llama_token> prompt_tokens = common_tokenize(g_ctx, prompt, /*add_special=*/true, /*parse_special=*/true);
    const int max_prompt_tokens = std::max(128, g_n_ctx - 128);
    if (static_cast<int>(prompt_tokens.size()) > max_prompt_tokens) {
        // Trim oldest tokens while preserving the most recent turns
        const size_t excess = prompt_tokens.size() - static_cast<size_t>(max_prompt_tokens);
        prompt_tokens.erase(prompt_tokens.begin(), prompt_tokens.begin() + static_cast<long>(excess));
    }

    common_batch batch(g_ctx);
    const int batch_size = 256;
    for (int i = 0; i < static_cast<int>(prompt_tokens.size()); i += batch_size) {
        if (g_stop_requested.load()) return 0;
        const int cur = std::min(static_cast<int>(prompt_tokens.size()) - i, batch_size);
        batch.clear();
        for (int j = 0; j < cur; ++j) {
            const bool want_logit = (i + j == static_cast<int>(prompt_tokens.size()) - 1);
            batch.add(prompt_tokens[i + j], i + j, 0, want_logit);
        }
        if (llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) {
            LOGE("Prompt decode failed");
            return -4;
        }
    }

    common_params_sampling sparams;
    sparams.temp = temperature;
    sparams.top_p = topP;
    sparams.top_k = topK;
    sparams.penalty_repeat = repeatPenalty;
    common_sampler *sampler = common_sampler_init(g_model, sparams);
    if (!sampler) return -5;

    const llama_vocab *vocab = llama_model_get_vocab(g_model);
    int cur_pos = static_cast<int>(prompt_tokens.size());
    const int limit_pos = std::min(g_n_ctx - 4, cur_pos + std::max(1, static_cast<int>(maxTokens)));
    std::string utf8_buf;
    int generated = 0;
    const int64_t t_start = ggml_time_us();

    while (cur_pos < limit_pos && !g_stop_requested.load()) {
        const llama_token next_id = common_sampler_sample(sampler, g_ctx, -1);
        common_sampler_accept(sampler, next_id, true);

        if (llama_vocab_is_eog(vocab, next_id)) {
            break;
        }

        utf8_buf += common_token_to_piece(g_ctx, next_id);
        if (!utf8_buf.empty() && is_valid_utf8(utf8_buf)) {
            jstring jChunk = env->NewStringUTF(utf8_buf.c_str());
            if (jChunk) {
                env->CallVoidMethod(callbackObj, onTokenMethod, jChunk);
                env->DeleteLocalRef(jChunk);
            }
            utf8_buf.clear();
        }

        batch.clear();
        batch.add(next_id, cur_pos, 0, true);
        if (llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) {
            LOGE("Token decode failed at pos=%d", cur_pos);
            break;
        }

        cur_pos++;
        generated++;
    }

    if (!utf8_buf.empty() && is_valid_utf8(utf8_buf)) {
        jstring jChunk = env->NewStringUTF(utf8_buf.c_str());
        if (jChunk) {
            env->CallVoidMethod(callbackObj, onTokenMethod, jChunk);
            env->DeleteLocalRef(jChunk);
        }
    }

    const int64_t elapsed_us = std::max<int64_t>(1, ggml_time_us() - t_start);
    if (generated > 0) {
        g_last_tok_per_sec.store(static_cast<double>(generated) * 1e6 / static_cast<double>(elapsed_us));
    }

    common_sampler_free(sampler);
    return generated;
}

extern "C" JNIEXPORT void JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeUnload(JNIEnv * /*env*/, jobject /*thiz*/) {
    std::lock_guard<std::mutex> lock(g_mutex);
    g_stop_requested.store(true);
    unload_locked();
    LOGI("Model unloaded");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_qing_localai_engine_QingNativeEngine_nativeSystemInfo(JNIEnv *env, jobject /*thiz*/) {
    return env->NewStringUTF(llama_print_system_info());
}
