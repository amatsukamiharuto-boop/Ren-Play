// Ren'Play native bridge.
//
// Kontrak dengan runtime Ren'Py (lihat docs/RUNTIME_INTEGRATION.md):
// library runtime per versi, yaitu librenpy_runtime7.so (Py2) dan librenpy_runtime8.so (Py3),
// harus meng-export:
//     int  renplay_runtime_main(const char* gameDir, const char* saveDir);   // wajib
//     void renplay_runtime_set_window(ANativeWindow* window);                // opsional
//     void renplay_runtime_stop(void);                                       // opsional
//
// Kode ini hanya meng-dlopen library tersebut. Jika tidak ada, kode error NOT_INSTALLED (100)
// dikembalikan dan UI menampilkan petunjuk integrasi.

#include <jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <dlfcn.h>
#include <string>
#include <thread>

#define TAG "RenPlayNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {
constexpr int kOk = 0;
constexpr int kNotInstalled = 100;
constexpr int kBadRuntime = 101;

using MainFn = int (*)(const char*, const char*);
using SetWindowFn = void (*)(ANativeWindow*);
using StopFn = void (*)();

void* g_handle = nullptr;
SetWindowFn g_setWindow = nullptr;
StopFn g_stop = nullptr;
ANativeWindow* g_window = nullptr;

std::string toStd(JNIEnv* env, jstring s) {
    const char* c = env->GetStringUTFChars(s, nullptr);
    std::string out(c ? c : "");
    if (c) env->ReleaseStringUTFChars(s, c);
    return out;
}
}  // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_hitoya_renplay_runtime_host_NativeBridge_nativeStart(JNIEnv* env, jclass, jstring runtimeDir,
                                                               jstring gameDir, jstring saveDir, jint major) {
    std::string dir = toStd(env, runtimeDir);
    std::string game = toStd(env, gameDir);
    std::string save = toStd(env, saveDir);
    std::string lib = dir + "/librenpy_runtime" + (major == 7 ? "7" : "8") + ".so";

    g_handle = dlopen(lib.c_str(), RTLD_NOW | RTLD_GLOBAL);
    if (!g_handle) {
        LOGE("dlopen(%s) failed: %s", lib.c_str(), dlerror());
        return kNotInstalled;
    }
    auto mainFn = reinterpret_cast<MainFn>(dlsym(g_handle, "renplay_runtime_main"));
    if (!mainFn) {
        LOGE("renplay_runtime_main missing in %s", lib.c_str());
        return kBadRuntime;
    }
    g_setWindow = reinterpret_cast<SetWindowFn>(dlsym(g_handle, "renplay_runtime_set_window"));
    g_stop = reinterpret_cast<StopFn>(dlsym(g_handle, "renplay_runtime_stop"));
    if (g_setWindow && g_window) g_setWindow(g_window);

    std::thread([mainFn, game, save]() {
        int rc = mainFn(game.c_str(), save.c_str());
        LOGI("renplay_runtime_main returned %d", rc);
    }).detach();
    return kOk;
}

JNIEXPORT void JNICALL
Java_com_hitoya_renplay_runtime_host_NativeBridge_nativeSetSurface(JNIEnv* env, jclass, jobject surface) {
    if (g_window) {
        ANativeWindow_release(g_window);
        g_window = nullptr;
    }
    if (surface) g_window = ANativeWindow_fromSurface(env, surface);
    if (g_setWindow) g_setWindow(g_window);
}

JNIEXPORT void JNICALL
Java_com_hitoya_renplay_runtime_host_NativeBridge_nativeStop(JNIEnv*, jclass) {
    if (g_stop) g_stop();
}

}  // extern "C"
