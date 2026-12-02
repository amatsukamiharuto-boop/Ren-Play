package com.hitoya.renplay.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

data class HudText(
    val menu: String,
    val gamepad: String,
    val cheat: String,
    val exit: String,
    val exitTitle: String,
    val exitBody: String,
    val exitConfirm: String,
    val cancel: String,
)

private val HudId = HudText(
    menu = "Menu",
    gamepad = "Gamepad",
    cheat = "Cheat",
    exit = "Keluar",
    exitTitle = "Keluar dari game?",
    exitBody = "Progres yang belum disimpan akan hilang. Anda kembali ke launcher.",
    exitConfirm = "Keluar",
    cancel = "Batal",
)

private val HudEn = HudText(
    menu = "Menu",
    gamepad = "Gamepad",
    cheat = "Cheat",
    exit = "Exit",
    exitTitle = "Exit the game?",
    exitBody = "Unsaved progress will be lost. You will return to the launcher.",
    exitConfirm = "Exit",
    cancel = "Cancel",
)

fun hudTextFor(lang: String): HudText = if (lang == "en") HudEn else HudId

val LocalHud = staticCompositionLocalOf { hudTextFor("id") }
