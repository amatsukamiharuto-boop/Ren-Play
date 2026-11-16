package com.hitoya.renplay.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.hitoya.renplay.feature.library.UiMessage

/** Semua teks UI. Menambah teks baru WAJIB diisi di StrId dan StrEn (dicek kompilator). */
interface Str {
    // Navigasi
    val navLibrary: String
    val navSettings: String
    val navAbout: String

    // Pustaka
    val byDev: String
    val addFolder: String
    val emptyLibrary: String
    val play: String
    val manualSuffix: String
    val runtimeAuto: String
    val runtime7: String
    val runtime8: String
    val remove: String
    val cancel: String
    fun removeTitle(title: String): String
    val removeBody: String
    fun foundGames(n: Int): String
    val noGameFound: String
    val badFolder: String
    val folderMissing: String
    val unsupported7: String
    val storageTitle: String
    val storageBody: String
    val storageGrant: String

    // Pengaturan
    val settingsTitle: String
    val secDisplay: String
    val themeLabel: String
    val themeNames: List<String>
    val amoledLabel: String
    val amoledDesc: String
    val secControls: String
    val holdSkip: String
    val holdSkipDesc: String
    fun holdDuration(ms: Int): String
    val gestureHelp: String
    val secCheat: String
    val enableCheat: String
    val enableCheatDesc: String
    val secStorage: String
    val enableSaveSync: String
    val enableSaveSyncDesc: String
    val secLanguage: String
    val secPerformance: String
    val fpsLabel: String
    val fpsAuto: String
    val fpsNote: String

    // Tentang
    val aboutTitle: String
    val tagline: String
    val developerLabel: String
    val versionLabel: String
    val poweredBy: String
    val tosTitle: String
    val tosBody: String
    val licensesTitle: String
    val licensesBody: String
    val disclaimer: String
    val expand: String
    val collapse: String

    // Menu cheat dalam game
    val hudMenuTitle: String
    val hudConnected: String
    val hudWaiting: String
    val tabs: List<String>
    val holdingSkip: String

    // Tab Variabel
    val searchVar: String
    val noVars: String
    val filterAll: String
    val filterNumbers: String
    val filterFlags: String
    val filterText: String
    val filterChanged: String
    val stepLabel: String
    val snapshot: String
    val clearSnapshot: String
    val snapshotInfo: String
    val autoRefresh: String
    val btnSet: String

    // Tab Game
    val textSpeed: String
    val instant: String
    val autoForward: String
    val autoTime: String
    val transitions: String
    val transNone: String
    val transSome: String
    val transAll: String
    val rollbackEnable: String
    val skipTurbo: String
    val skipUnseen: String
    val skipAfter: String
    val skipTip: String

    // Tab Unlock / Lompat / Pilihan / Konsol
    val unlockMain: String
    val unlockFlags: String
    val persistentFlags: String
    val searchLabel: String
    fun jumpTitle(label: String): String
    val jumpBody: String
    val btnJump: String
    val choicesSwitch: String
    val choicesInfo: String
    val consoleHint: String
    val run: String
    val clear: String
}

object StrId : Str {
    override val navLibrary = "Pustaka"
    override val navSettings = "Pengaturan"
    override val navAbout = "Tentang"

    override val byDev = "HITOYA Interactive"
    override val addFolder = "Tambah Game"
    override val emptyLibrary = "Belum ada game.\nTekan “Tambah folder”, lalu pilih folder game Anda (yang berisi folder game/). Game dimainkan langsung dari folder itu, tanpa disalin."
    override val play = "Main"
    override val manualSuffix = " (manual)"
    override val runtimeAuto = "Runtime: otomatis"
    override val runtime7 = "Runtime: Ren'Py 7.x"
    override val runtime8 = "Runtime: Ren'Py 8.x"
    override val remove = "Hapus dari daftar"
    override val cancel = "Batal"
    override fun removeTitle(title: String) = "Hapus “$title” dari daftar?"
    override val removeBody = "Hanya menghapus dari daftar. File game dan save di folder Anda tidak dihapus."
    override fun foundGames(n: Int) = "Ditemukan $n game"
    override val noGameFound = "Tidak ada game Ren'Py (harus punya folder game/)"
    override val badFolder = "Folder ini tidak bisa dibaca langsung. Pilih folder di penyimpanan internal atau kartu SD."
    override val folderMissing = "Folder game tidak ditemukan. Mungkin dipindah atau dihapus."
    override val unsupported7 = "Game Ren'Py 7.x belum didukung. Saat ini hanya Ren'Py 8.x."
    override val storageTitle = "Izin akses file"
    override val storageBody = "Agar game bisa dimainkan langsung dari folder (tanpa disalin dan memakan ruang), Ren'Play butuh izin “Akses semua file”. Nyalakan izinnya, lalu kembali ke aplikasi."
    override val storageGrant = "Buka pengaturan izin"

    override val settingsTitle = "Pengaturan"
    override val secDisplay = "Tampilan"
    override val themeLabel = "Tema"
    override val themeNames = listOf("Neon Cyan", "Neon Magenta", "Neon Hijau", "Neon Oranye")
    override val amoledLabel = "Latar hitam pekat (AMOLED)"
    override val amoledDesc = "Hemat baterai di layar AMOLED."
    override val secControls = "Kontrol"
    override val holdSkip = "Tahan untuk skip"
    override val holdSkipDesc = "Tahan jari di layar game untuk skip, lepas untuk berhenti. Ketuk biasa untuk melanjutkan dialog."
    override fun holdDuration(ms: Int) = "Lama menahan: $ms ms"
    override val gestureHelp = "Gestur dalam game: tahan = skip • ketuk = lanjut • ketuk dua jari = buka/tutup menu cheat. Tidak ada tombol di layar."
    override val secCheat = "Cheat"
    override val enableCheat = "Aktifkan menu cheat"
    override val enableCheatDesc = "Mengaktifkan menu cheat (ketuk dua jari) saat bermain. Matikan untuk bermain tanpa fitur cheat."
    override val secStorage = "Penyimpanan & Save"
    override val enableSaveSync = "Simpan save di folder game"
    override val enableSaveSyncDesc = "Save disimpan langsung di <folder game>/game/saves sehingga tetap ada walau aplikasi dihapus. Jika dimatikan, save disimpan di penyimpanan aplikasi."
    override val secLanguage = "Bahasa"
    override val secPerformance = "Performa"
    override val fpsLabel = "Batas FPS"
    override val fpsAuto = "Otomatis"
    override val fpsNote = "Eksperimental: hasilnya tergantung game dan perangkat. Berlaku saat game dimulai berikutnya."

    override val aboutTitle = "Tentang"
    override val tagline = "Peluncur dan pemutar game Ren'Py untuk Android dengan menu cheat bawaan."
    override val developerLabel = "Pengembang"
    override val versionLabel = "Versi"
    override val poweredBy = "Ditenagai Ren'Py 8.x"
    override val tosTitle = "Syarat & Ketentuan"
    override val tosBody = """
1. Penerimaan
Dengan memasang dan memakai Ren'Play Anda menyetujui syarat ini. Jika tidak setuju, hentikan penggunaan dan hapus aplikasi.

2. Penggunaan yang diizinkan
Ren'Play adalah pemutar untuk game Ren'Py yang Anda miliki atau berhak Anda gunakan. Aplikasi ini tidak menyediakan, menjual, atau mendistribusikan game apa pun. Dilarang memakainya untuk membajak, menyalin, atau menyebarkan game tanpa izin pembuatnya.

3. Fitur cheat
Menu cheat ditujukan untuk game single-player offline milik Anda. Jangan memakainya pada layanan online, kompetitif, atau berbayar. Mengubah variabel, save, dan alur cerita dapat merusak save atau membuat game tidak berjalan normal; risikonya ditanggung pengguna.

4. Data dan privasi
Ren'Play tidak meminta izin internet serta tidak mengumpulkan atau mengirim data pribadi. Daftar game, pengaturan, dan salinan game tersimpan di perangkat Anda.

5. Penyimpanan dan save
Aplikasi menyalin game ke penyimpanan aplikasi dan dapat menyalin save ke folder game Anda. Buat cadangan data yang penting. Pengembang tidak bertanggung jawab atas kehilangan atau kerusakan data.

6. Hak kekayaan intelektual
Setiap game adalah milik pembuat atau penerbitnya. Ren'Py, SDL, Python, dan pustaka lain memakai lisensi masing-masing (lihat Lisensi pihak ketiga). Ren'Play bukan produk resmi dan tidak berafiliasi dengan proyek Ren'Py.

7. Tanpa jaminan
Aplikasi disediakan “apa adanya” tanpa jaminan apa pun. Sejauh diizinkan hukum, HITOYA Interactive tidak bertanggung jawab atas kerugian yang timbul dari penggunaan aplikasi.

8. Perubahan
Syarat ini dapat diperbarui bersama versi aplikasi baru. Melanjutkan penggunaan berarti menerima perubahan tersebut.
""".trimIndent()
    override val licensesTitle = "Lisensi pihak ketiga"
    override val licensesBody = """
• Ren'Py — MIT License (renpy.org)
• SDL2 — zlib License
• Python — PSF License
• AndroidX, Jetpack Compose, Room, Hilt — Apache License 2.0
• kotlinx.coroutines — Apache License 2.0
""".trimIndent()
    override val disclaimer = "Ren'Play tidak berafiliasi dengan proyek Ren'Py. Semua merek dagang adalah milik pemiliknya masing-masing."
    override val expand = "Tampilkan"
    override val collapse = "Sembunyikan"

    override val hudMenuTitle = "Menu Cheat"
    override val hudConnected = "● terhubung"
    override val hudWaiting = "○ menunggu game…"
    override val tabs = listOf("Variabel", "Game", "Unlock", "Lompat", "Pilihan", "Konsol")
    override val holdingSkip = "▶▶ SKIP"

    override val searchVar = "Cari nama atau nilai"
    override val noVars = "Belum ada variabel. Mulai atau muat game dulu."
    override val filterAll = "Semua"
    override val filterNumbers = "Angka"
    override val filterFlags = "Flag"
    override val filterText = "Teks"
    override val filterChanged = "Berubah"
    override val stepLabel = "Langkah"
    override val snapshot = "Snapshot"
    override val clearSnapshot = "Hapus snapshot"
    override val snapshotInfo = "Snapshot aktif: mainkan game, lalu buka filter “Berubah” untuk melihat variabel yang ikut berubah."
    override val autoRefresh = "Auto"
    override val btnSet = "Set"

    override val textSpeed = "Kecepatan teks"
    override val instant = "Instan"
    override val autoForward = "Auto-forward"
    override val autoTime = "Jeda auto-forward"
    override val transitions = "Transisi"
    override val transNone = "Mati"
    override val transSome = "Sebagian"
    override val transAll = "Semua"
    override val rollbackEnable = "Paksa aktifkan rollback"
    override val skipTurbo = "Turbo skip (abaikan kunci skip)"
    override val skipUnseen = "Lewati teks yang belum dibaca"
    override val skipAfter = "Lanjutkan skip setelah pilihan"
    override val skipTip = "Tips: tahan jari di layar game untuk skip."

    override val unlockMain = "Buka galeri, music room & replay"
    override val unlockFlags = "…dan aktifkan semua flag persistent"
    override val persistentFlags = "Flag persistent"
    override val searchLabel = "Cari label"
    override fun jumpTitle(label: String) = "Lompat ke “$label”?"
    override val jumpBody = "Progres yang belum disimpan di adegan ini akan hilang."
    override val btnJump = "Lompat"
    override val choicesSwitch = "Sorot pilihan yang mengubah variabel"
    override val choicesInfo = "Petunjuk muncul di atas layar saat menu pilihan tampil (★ = mengubah variabel)."
    override val consoleHint = "Ketik kode Python, mis. money = 9999  atau  player.love += 5"
    override val run = "Jalankan"
    override val clear = "Bersihkan"
}

object StrEn : Str {
    override val navLibrary = "Library"
    override val navSettings = "Settings"
    override val navAbout = "About"

    override val byDev = "HITOYA Interactive"
    override val addFolder = "Add Game"
    override val emptyLibrary = "No games yet.\nTap “Add folder”, then pick your game folder (the one that contains game/). Games are played straight from that folder, with no copying."
    override val play = "Play"
    override val manualSuffix = " (manual)"
    override val runtimeAuto = "Runtime: auto"
    override val runtime7 = "Runtime: Ren'Py 7.x"
    override val runtime8 = "Runtime: Ren'Py 8.x"
    override val remove = "Remove from list"
    override val cancel = "Cancel"
    override fun removeTitle(title: String) = "Remove “$title” from the list?"
    override val removeBody = "This only removes it from the list. Your game files and saves are not deleted."
    override fun foundGames(n: Int) = "Found $n game(s)"
    override val noGameFound = "No Ren'Py game found (it needs a game/ folder)"
    override val badFolder = "This folder cannot be read directly. Pick a folder on internal storage or an SD card."
    override val folderMissing = "Game folder not found. It may have been moved or deleted."
    override val unsupported7 = "Ren'Py 7.x games are not supported yet. Only Ren'Py 8.x for now."
    override val storageTitle = "File access permission"
    override val storageBody = "To play games straight from their folder (no copying, no extra storage), Ren'Play needs the “All files access” permission. Turn it on, then come back to the app."
    override val storageGrant = "Open permission settings"

    override val settingsTitle = "Settings"
    override val secDisplay = "Display"
    override val themeLabel = "Theme"
    override val themeNames = listOf("Neon Cyan", "Neon Magenta", "Neon Green", "Neon Orange")
    override val amoledLabel = "Pure black background (AMOLED)"
    override val amoledDesc = "Saves battery on AMOLED screens."
    override val secControls = "Controls"
    override val holdSkip = "Hold to skip"
    override val holdSkipDesc = "Hold a finger on the game screen to skip, release to stop. A normal tap advances the dialogue."
    override fun holdDuration(ms: Int) = "Hold time: $ms ms"
    override val gestureHelp = "In-game gestures: hold = skip • tap = continue • two-finger tap = open/close the cheat menu. There are no on-screen buttons."
    override val secCheat = "Cheat"
    override val enableCheat = "Enable cheat menu"
    override val enableCheatDesc = "Enables the cheat menu (two-finger tap) while playing. Turn off to play without cheat features."
    override val secStorage = "Storage & Saves"
    override val enableSaveSync = "Keep saves in the game folder"
    override val enableSaveSyncDesc = "Saves are written straight to <game folder>/game/saves so they survive uninstalling the app. When off, saves are kept in the app's storage."
    override val secLanguage = "Language"
    override val secPerformance = "Performance"
    override val fpsLabel = "FPS limit"
    override val fpsAuto = "Auto"
    override val fpsNote = "Experimental: results depend on the game and device. Applies the next time a game starts."

    override val aboutTitle = "About"
    override val tagline = "A Ren'Py game launcher and player for Android with a built-in cheat menu."
    override val developerLabel = "Developer"
    override val versionLabel = "Version"
    override val poweredBy = "Powered by Ren'Py 8.x"
    override val tosTitle = "Terms of Service"
    override val tosBody = """
1. Acceptance
By installing and using Ren'Play you agree to these terms. If you do not agree, stop using the app and uninstall it.

2. Permitted use
Ren'Play is a player for Ren'Py games that you own or are otherwise allowed to use. It does not provide, sell, or distribute any games. You must not use it to pirate, copy, or share games without the creator's permission.

3. Cheat features
The cheat menu is intended for your own offline single-player games. Do not use it on online, competitive, or paid services. Changing variables, saves, and story flow can corrupt saves or make a game misbehave; you use these features at your own risk.

4. Data and privacy
Ren'Play does not request internet permission and does not collect or send personal data. The game list, settings, and game copies are stored on your device.

5. Storage and saves
The app copies games into its own storage and can copy saves to your game folder. Back up important data. The developer is not responsible for lost or damaged data.

6. Intellectual property
Every game belongs to its creator or publisher. Ren'Py, SDL, Python, and other libraries are under their own licenses (see Third-party licenses). Ren'Play is not an official product and is not affiliated with the Ren'Py project.

7. No warranty
The app is provided “as is” without warranty of any kind. To the extent permitted by law, HITOYA Interactive is not liable for any loss arising from using the app.

8. Changes
These terms may be updated with new versions of the app. Continuing to use the app means you accept the changes.
""".trimIndent()
    override val licensesTitle = "Third-party licenses"
    override val licensesBody = """
• Ren'Py — MIT License (renpy.org)
• SDL2 — zlib License
• Python — PSF License
• AndroidX, Jetpack Compose, Room, Hilt — Apache License 2.0
• kotlinx.coroutines — Apache License 2.0
""".trimIndent()
    override val disclaimer = "Ren'Play is not affiliated with the Ren'Py project. All trademarks belong to their respective owners."
    override val expand = "Show"
    override val collapse = "Hide"

    override val hudMenuTitle = "Cheat Menu"
    override val hudConnected = "● connected"
    override val hudWaiting = "○ waiting for game…"
    override val tabs = listOf("Variables", "Game", "Unlock", "Jump", "Choices", "Console")
    override val holdingSkip = "▶▶ SKIP"

    override val searchVar = "Search name or value"
    override val noVars = "No variables yet. Start or load a game first."
    override val filterAll = "All"
    override val filterNumbers = "Numbers"
    override val filterFlags = "Flags"
    override val filterText = "Text"
    override val filterChanged = "Changed"
    override val stepLabel = "Step"
    override val snapshot = "Snapshot"
    override val clearSnapshot = "Clear snapshot"
    override val snapshotInfo = "Snapshot active: play the game, then open the “Changed” filter to see which variables changed."
    override val autoRefresh = "Auto"
    override val btnSet = "Set"

    override val textSpeed = "Text speed"
    override val instant = "Instant"
    override val autoForward = "Auto-forward"
    override val autoTime = "Auto-forward delay"
    override val transitions = "Transitions"
    override val transNone = "Off"
    override val transSome = "Some"
    override val transAll = "All"
    override val rollbackEnable = "Force-enable rollback"
    override val skipTurbo = "Turbo skip (ignore skip locks)"
    override val skipUnseen = "Skip unread text"
    override val skipAfter = "Keep skipping after choices"
    override val skipTip = "Tip: hold a finger on the game screen to skip."

    override val unlockMain = "Unlock gallery, music room & replays"
    override val unlockFlags = "…and enable every persistent flag"
    override val persistentFlags = "Persistent flags"
    override val searchLabel = "Search label"
    override fun jumpTitle(label: String) = "Jump to “$label”?"
    override val jumpBody = "Unsaved progress in the current scene will be lost."
    override val btnJump = "Jump"
    override val choicesSwitch = "Highlight choices that change variables"
    override val choicesInfo = "Hints appear at the top of the screen while a choice menu is showing (★ = changes a variable)."
    override val consoleHint = "Type Python code, e.g. money = 9999  or  player.love += 5"
    override val run = "Run"
    override val clear = "Clear"
}

fun strFor(lang: String): Str = if (lang == "en") StrEn else StrId

val LocalStr = staticCompositionLocalOf<Str> { StrId }

fun Str.render(m: UiMessage): String = when (m) {
    is UiMessage.Found -> foundGames(m.n)
    UiMessage.NoGame -> noGameFound
    UiMessage.NeedStorage -> storageBody
    UiMessage.BadFolder -> badFolder
    UiMessage.FolderMissing -> folderMissing
    UiMessage.Unsupported7 -> unsupported7
    is UiMessage.Error -> m.text
}
