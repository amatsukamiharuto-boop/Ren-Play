# Ren'Play — HiToYa Interactive

Launcher + runtime wrapper Android 10+ untuk game Ren'Py, dengan menu cheat melayang bawaan.
Kotlin + Jetpack Compose + Hilt + Room, runtime Ren'Py lewat JNI.

## STATUS (baca dulu)

| Bagian | Status |
|---|---|
| Launcher, SAF picker, scanner, metadata, impor, sinkronisasi save | Kode lengkap, **belum dikompilasi/diuji** |
| Menu cheat (variabel, skip, unlock, jump, petunjuk pilihan), tombol virtual, HUD & preset | Kode lengkap, **belum dikompilasi/diuji** |
| Hook `.rpy` (server IPC di dalam game) | Sintaks Python lolos kompilasi; **belum diuji di Ren'Py asli** |
| Jembatan JNI | Lengkap, tetapi hanya memuat `librenpy_runtime{7,8}.so` |
| Installer runtime (`RuntimeInstaller`), wrapper C++ (`runtime-wrapper/`), boot script | Kode ada, **belum dikompilasi/diuji** |
| **Binary runtime: Python cross-compile, engine Ren'Py, SDL2 + SDLActivity** | **BELUM ADA — harus Anda sediakan** (lihat `docs/RUNTIME_INTEGRATION.md`) |

Tanpa runtime tersebut, tombol Play akan menampilkan pesan "runtime is not installed".

## Build
```
gradle wrapper --gradle-version 8.9      # sekali saja (wrapper jar tidak disertakan)
./gradlew :app:assembleDebug
```
Butuh JDK 17, Android SDK 35, NDK 26.1.10909125, CMake 3.22.1. CI: `.github/workflows/build.yml`.

## Struktur (single module `app`, paket mengikuti arsitektur yang disetujui)
```
app/src/main/
  AndroidManifest.xml
  assets/hook/hitoya_cheat_hook.rpy      # hook yang disuntikkan ke salinan kerja game
  cpp/                                    # JNI: dlopen librenpy_runtime{7,8}.so
  kotlin/com/hitoya/renplay/
    core/storage/    SafPicker, GameImporter, SaveSync, GameImportService
    feature/library/ Room, scanner, metadata, LibraryScreen
    feature/launcher/ RuntimeDetector, HookInstaller, LaunchCoordinator
    feature/cheatmenu/ CheatController, GameHud (UI cheat)
    feature/controls/  VirtualKeys, HudStore (preset layout)
    runtime/host/    GameActivity (8.x, proses :game), LegacyGameActivity (7.x, proses :game_legacy)
    runtime/bridge/  CheatClient (Unix socket, JSON-lines)
```
Untuk memecah jadi multi-module Gradle nanti, tiap paket di atas sudah dipisah menurut lapisan.

## Keputusan desain
- **Semua versi Ren'Py:** dua runtime (7.x Python 2, 8.x Python 3) di dua proses terpisah. Versi dideteksi otomatis (`lib/py2-*`/`py3-*` atau `renpy/__init__.py`) dan bisa dipaksa dari menu kartu game.
- **Save:** game diimpor ke penyimpanan kerja aplikasi; hook memaksa save ke `game/saves` di salinan itu, lalu setelah game ditutup disalin balik ke `<folder game asli>/game/saves` lewat SAF (supaya tidak hilang saat uninstall). Folder asli tidak disentuh selain `game/saves`.
- **Tanpa izin khusus:** menu cheat digambar di dalam `GameActivity` (tidak memakai `SYSTEM_ALERT_WINDOW`).
- **Hook non-destruktif:** hanya disalin ke salinan kerja (`game/zz_hitoya_cheat_hook.rpy`) dan dihapus saat game ditutup.

## Batasan yang perlu diketahui
- Android 11+ tidak mengizinkan memilih root penyimpanan atau folder `Download` lewat SAF; pilih sub-folder.
- Impor game besar menyalin seluruh isinya (bisa lama dan memakan ruang dua kali lipat).
- Jump label hanya andal saat berada di dalam game (bukan di main menu).
- Petunjuk pilihan berasal dari analisis statis `$ var += n` di blok menu; efek yang diatur lewat fungsi/`call` tidak terdeteksi. Fitur ini mengandalkan hook ke fungsi `menu` di store dan bersifat best-effort.
- Penggunaan cheat di game multiplayer/online tidak didukung; ini untuk game single-player milik Anda sendiri.
