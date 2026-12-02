package com.hitoya.renplay.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

data class OnbPage(val icon: String, val title: String, val body: String)

data class OnbText(
    val pages: List<OnbPage>,
    val skip: String,
    val next: String,
    val start: String,
    val tipAddGame: String,
    val tipMore: String,
    val replayTitle: String,
    val replayDesc: String,
    val replayBtn: String,
)

private val OnbId = OnbText(
    pages = listOf(
        OnbPage("🎮", "Selamat datang di Ren'Play", "Peluncur game Ren'Py untuk Android dengan menu cheat bawaan. Game dimainkan langsung dari folder Anda, tanpa disalin."),
        OnbPage("📁", "Tambah game", "Tekan “Tambah Game”, lalu pilih folder game (yang berisi folder game/). Satu folder induk bisa berisi banyak game. Saat pertama kali, izinkan “Akses semua file”."),
        OnbPage("👆", "Gestur di dalam game", "Ketuk = lanjut dialog\nTahan jari = skip (lepas untuk berhenti)\nKetuk dua jari = buka/tutup menu cheat\n\nTombol layar (Enter, Skip, dll) bisa dinyalakan lewat tombol ≡ di pojok layar."),
        OnbPage("🛠", "Menu cheat", "Edit variabel, buka galeri & ending, lompat ke label, sorot pilihan yang mengubah variabel, dan konsol Python. Hanya untuk game single-player offline."),
        OnbPage("💾", "Save & performa", "Save disimpan di <folder game>/game/saves. Atur tema, mode performa, dan FPS di tab Pengaturan. Panduan ini bisa dibuka lagi dari sana."),
    ),
    skip = "Lewati",
    next = "Lanjut",
    start = "Mulai",
    tipAddGame = "Pilih folder berisi game Ren'Py",
    tipMore = "Runtime & hapus dari daftar",
    replayTitle = "Panduan",
    replayDesc = "Tampilkan lagi panduan awal penggunaan aplikasi.",
    replayBtn = "Lihat panduan lagi",
)

private val OnbEn = OnbText(
    pages = listOf(
        OnbPage("🎮", "Welcome to Ren'Play", "A Ren'Py game launcher for Android with a built-in cheat menu. Games are played straight from your folder, with no copying."),
        OnbPage("📁", "Add games", "Tap “Add Game”, then pick the game folder (the one containing game/). One parent folder can hold many games. The first time, allow “All files access”."),
        OnbPage("👆", "In-game gestures", "Tap = continue dialogue\nHold a finger = skip (release to stop)\nTwo-finger tap = open/close the cheat menu\n\nOn-screen buttons (Enter, Skip, etc.) can be toggled from the ≡ button in the corner."),
        OnbPage("🛠", "Cheat menu", "Edit variables, unlock gallery & endings, jump to labels, highlight choices that change variables, and use the Python console. For offline single-player games only."),
        OnbPage("💾", "Saves & performance", "Saves are kept in <game folder>/game/saves. Set the theme, performance mode and FPS in the Settings tab. You can reopen this guide from there."),
    ),
    skip = "Skip",
    next = "Next",
    start = "Get started",
    tipAddGame = "Pick a folder with Ren'Py games",
    tipMore = "Runtime & remove from list",
    replayTitle = "Guide",
    replayDesc = "Show the intro guide again.",
    replayBtn = "View guide again",
)

fun onboardingFor(lang: String): OnbText = if (lang == "en") OnbEn else OnbId

val LocalOnb = staticCompositionLocalOf { onboardingFor("id") }
