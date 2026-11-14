package com.hitoya.renplay.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import com.hitoya.renplay.core.storage.rememberFolderPicker
import com.hitoya.renplay.feature.about.AboutScreen
import com.hitoya.renplay.feature.library.LibraryScreen
import com.hitoya.renplay.feature.library.LibraryViewModel
import com.hitoya.renplay.feature.settings.SettingsScreen
import com.hitoya.renplay.feature.settings.SettingsViewModel
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.i18n.render
import com.hitoya.renplay.ui.i18n.strFor
import com.hitoya.renplay.ui.theme.Neon
import com.hitoya.renplay.ui.theme.RenPlayTheme

/** Tiga tab utama: Pustaka, Pengaturan, Tentang. */
@Composable
fun AppRoot() {
    val settingsVm: SettingsViewModel = hiltViewModel()
    val libraryVm: LibraryViewModel = hiltViewModel()
    val settings by settingsVm.settings.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }

    // Ganti tema -> bangun ulang seluruh UI agar Neon.* terbaca ulang.
    key(settings.themeId, settings.amoled) {
        Neon.apply(settings.themeId, settings.amoled)
        val s = strFor(settings.lang)
        RenPlayTheme {
            CompositionLocalProvider(LocalStr provides s) {
                val snackbar = remember { SnackbarHostState() }
                val message by libraryVm.message.collectAsState()
                val pickFolder = rememberFolderPicker { libraryVm.onFolderPicked(it) }

                LaunchedEffect(message) {
                    message?.let {
                        snackbar.showSnackbar(s.render(it))
                        libraryVm.consumeMessage()
                    }
                }

                Scaffold(
                    containerColor = Neon.Bg,
                    snackbarHost = { SnackbarHost(snackbar) },
                    floatingActionButton = {
                        if (tab == 0) {
                            ExtendedFloatingActionButton(
                                onClick = pickFolder,
                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                text = { Text(s.addFolder) },
                                containerColor = Neon.Cyan,
                                contentColor = Color.Black,
                            )
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = Neon.Surface) {
                            val colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.Black,
                                selectedTextColor = Neon.Cyan,
                                indicatorColor = Neon.Cyan,
                                unselectedIconColor = Neon.Dim,
                                unselectedTextColor = Neon.Dim,
                            )
                            NavigationBarItem(
                                selected = tab == 0, onClick = { tab = 0 }, colors = colors,
                                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                label = { Text(s.navLibrary) },
                            )
                            NavigationBarItem(
                                selected = tab == 1, onClick = { tab = 1 }, colors = colors,
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text(s.navSettings) },
                            )
                            NavigationBarItem(
                                selected = tab == 2, onClick = { tab = 2 }, colors = colors,
                                icon = { Icon(Icons.Default.Info, contentDescription = null) },
                                label = { Text(s.navAbout) },
                            )
                        }
                    },
                ) { pad ->
                    Box(Modifier.padding(pad)) {
                        when (tab) {
                            0 -> LibraryScreen(libraryVm)
                            1 -> SettingsScreen(settingsVm)
                            else -> AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
