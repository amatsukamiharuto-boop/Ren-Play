// Implementasi kontrak runtime Ren'Play (lihat docs/RUNTIME_INTEGRATION.md).
// BELUM DIKOMPILASI/DIUJI. Menyalakan CPython tertanam lalu menjalankan renplay_boot.py.
//
// Catatan penting: Ren'Py memakai SDL2 (lewat pygame_sdl2) untuk jendela, input, dan audio. Di Android
// SDL2 butuh glue Java (SDLActivity) dan JNI_OnLoad dari SDL. Bagian itu TIDAK ada di sini; lihat dokumen.

#include <Python.h>
#include <android/log.h>
#include <android/native_window.h>
#include <cstdlib>
#include <string>

#define TAG "RenPlayRuntime"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static ANativeWindow* g_window = nullptr;

extern "C" {

__attribute__((visibility("default")))
void renplay_runtime_set_window(ANativeWindow* w) { g_window = w; }

__attribute__((visibility("default")))
void renplay_runtime_stop(void) {
    // Interpreter Python tidak bisa di-restart; proses :game dimatikan oleh GameActivity.
}

__attribute__((visibility("default")))
int renplay_runtime_main(const char* gameDir, const char* saveDir) {
    const char* runtime = getenv("RENPLAY_RUNTIME_DIR");
    if (!runtime) { LOGE("RENPLAY_RUNTIME_DIR not set"); return 2; }
    setenv("RENPLAY_GAMEDIR", gameDir, 1);
    setenv("RENPLAY_SAVEDIR", saveDir, 1);

    std::string home = std::string(runtime) + "/python-stdlib";
    setenv("PYTHONHOME", home.c_str(), 1);
    setenv("PYTHONPATH", (home + ":" + home + "/lib-dynload").c_str(), 1);
    setenv("PYTHONDONTWRITEBYTECODE", "1", 1);

#if PY_MAJOR >= 8
    // Python 3: PyConfig lebih aman, tetapi env di atas cukup untuk bootstrap sederhana.
    Py_Initialize();
#else
    Py_NoSiteFlag = 1;
    Py_Initialize();
#endif
    if (!Py_IsInitialized()) { LOGE("Py_Initialize failed"); return 3; }

    std::string boot = std::string(runtime) + "/renplay_boot.py";
    FILE* f = fopen(boot.c_str(), "r");
    if (!f) { LOGE("boot script missing: %s", boot.c_str()); return 4; }
    int rc = PyRun_SimpleFile(f, boot.c_str());
    fclose(f);
    if (rc != 0) LOGE("renplay_boot.py failed (%d)", rc);
    Py_Finalize();
    return rc;
}

}  // extern "C"
