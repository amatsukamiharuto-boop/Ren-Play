# Integrasi runtime Ren'Py

`NativeBridge` (cpp/renplay_jni.cpp) memuat library per versi dari `nativeLibraryDir`:

| File | Untuk |
|---|---|
| `librenpy_runtime8.so` | Ren'Py 8.x (Python 3) |
| `librenpy_runtime7.so` | Ren'Py 7.x (Python 2) |

Setiap library harus meng-export:

```c
int  renplay_runtime_main(const char* gameDir, const char* saveDir);  // wajib: boot Python + Ren'Py
void renplay_runtime_set_window(ANativeWindow* window);               // opsional
void renplay_runtime_stop(void);                                      // opsional
```

Sebelum `renplay_runtime_main` dipanggil, Kotlin sudah mengatur environment berikut
(dibaca oleh hook `.rpy` lewat `os.environ`):

- `RENPLAY_SOCKET`  path Unix socket untuk server IPC hook
- `RENPLAY_SAVEDIR` `<workDir>/game/saves`
- `RENPLAY_GAMEDIR` `<workDir>`

## Cara mendapatkan runtime
Ini bagian terbesar yang belum ada di paket ini. Pendekatan yang disarankan:

1. Ambil komponen Android dari Ren'Py SDK versi yang ingin didukung (build Android resmi memakai SDL2, CPython,
   modul native Ren'Py, dan `PythonSDLActivity`). Periksa isi `rapt/` pada SDK Anda; struktur bisa berbeda antar versi.
2. Bungkus entry point-nya menjadi library `renpy_runtime{7,8}` yang meng-export fungsi di atas
   (atau, jika memakai `SDLActivity` bawaan, ganti `NativeGameRuntime` dengan implementasi `GameRuntime`
   yang membuat `SDLSurface` dan meneruskan `dispatchKeyEvent` ke SDL).
3. Letakkan hasilnya di `app/src/main/jniLibs/<abi>/` (arm64-v8a, armeabi-v7a), dan data Python/engine sebagai aset
   yang diekstrak ke penyimpanan privat saat pertama jalan.
4. Pastikan Python menyetel `config.savedir` ke `RENPLAY_SAVEDIR`; hook juga mencoba melakukannya.

Android 10+ melarang `exec` dari penyimpanan yang bisa ditulis, jadi semua kode native harus ada di `jniLibs`
(sudah diatur `useLegacyPackaging = true`).

Perhatikan lisensi: Ren'Py (MIT) dan SDL2 (zlib) boleh didistribusikan, tetapi periksa lisensi library Python/modul
tambahan yang Anda sertakan.


## Yang sudah disiapkan di repo ini
- `runtime-wrapper/` — proyek NDK terpisah yang menghasilkan `librenpy_runtime{7,8}.so` (CPython tertanam + `renplay_boot.py`).
  Bangun per ABI dengan: `-DPY_MAJOR=8 -DPY_INCLUDE_DIR=<Python.h dir> -DPY_LIB=<libpython.so>` lalu salin hasilnya ke
  `app/src/main/jniLibs/<abi>/`.
- `RuntimeInstaller.kt` — mengekstrak `assets/runtime/py{7,8}/python-stdlib.zip` dan `renpy-engine.zip` ke `filesDir/runtime/<major>/`
  saat pertama jalan, lalu mengisi env `RENPLAY_RUNTIME_DIR`.

## Yang masih harus Anda sediakan (tidak bisa dibuat tanpa internet + toolchain)
1. Python (2.7 untuk 7.x, 3.x untuk 8.x) hasil cross-compile untuk arm64-v8a dan armeabi-v7a (`libpython`, header, `lib-dynload`).
2. `python-stdlib.zip` dan `renpy-engine.zip` (paket `renpy`, `pygame_sdl2`, modul native Ren'Py yang di-cross-compile) per versi.
3. SDL2 + glue Java `SDLActivity` + `JNI_OnLoad` SDL. Ren'Py membuat jendela lewat SDL, jadi `SurfaceView` pada `NativeGameRuntime`
   kemungkinan perlu diganti implementasi `GameRuntime` berbasis `SDLActivity`/`SDLSurface`.
Cara termudah mendapatkan 1-3: ambil dari build Android resmi Ren'Py (rapt) pada versi yang ingin didukung.
