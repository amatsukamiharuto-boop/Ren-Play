package com.hitoya.renplay.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.ui.i18n.LocalOnb
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.theme.AccentTheme
import com.hitoya.renplay.ui.theme.Neon

@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    val s = LocalStr.current
    val o = LocalOnb.current
    val st by vm.settings.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Text(s.settingsTitle, color = Neon.Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Section(s.secDisplay) {
            Text(s.themeLabel, color = Neon.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentTheme.values().forEachIndexed { i, t ->
                    FilterChip(
                        selected = st.themeId == t.id,
                        onClick = { vm.setTheme(t.id) },
                        label = { Text(s.themeNames[i]) },
                        leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(t.accent)) },
                    )
                }
            }
            SwitchRow(s.amoledLabel, s.amoledDesc, st.amoled) { vm.setAmoled(it) }
        }

        Section(s.secControls) {
            SwitchRow(s.holdSkip, s.holdSkipDesc, st.holdSkip) { vm.setHoldSkip(it) }
            if (st.holdSkip) {
                Text(s.holdDuration(st.holdMs), color = Neon.Dim, fontSize = 12.sp)
                Slider(
                    value = st.holdMs.toFloat(),
                    onValueChange = { vm.setHoldMs(it.toInt()) },
                    valueRange = 250f..1000f,
                )
            }
            Text(s.gestureHelp, color = Neon.Dim, fontSize = 11.sp)
        }

        Section(s.secCheat) {
            SwitchRow(s.enableCheat, s.enableCheatDesc, st.cheatEnabled) { vm.setCheat(it) }
        }

        Section(s.secStorage) {
            SwitchRow(s.enableSaveSync, s.enableSaveSyncDesc, st.saveSync) { vm.setSaveSync(it) }
        }

        Section(s.secLanguage) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = st.lang == "id", onClick = { vm.setLang("id") }, label = { Text("Bahasa Indonesia") })
                FilterChip(selected = st.lang == "en", onClick = { vm.setLang("en") }, label = { Text("English") })
            }
        }

        Section(s.secPerformance) {
            Text(s.perfLabel, color = Neon.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.perfNames.forEachIndexed { i, name ->
                    FilterChip(
                        selected = st.perf == i,
                        onClick = { vm.setPerf(i) },
                        label = { Text(name) },
                    )
                }
            }
            Text(s.perfDesc, color = Neon.Dim, fontSize = 11.sp)

            Spacer(Modifier.height(4.dp))
            Text(s.fpsLabel, color = Neon.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSettings.FPS_OPTIONS.forEach { f ->
                    FilterChip(
                        selected = st.fps == f,
                        onClick = { vm.setFps(f) },
                        label = { Text(if (f == 0) s.fpsAuto else "$f") },
                    )
                }
            }
            Text(s.fpsNote, color = Neon.Dim, fontSize = 11.sp)
        }

        Section(o.replayTitle) {
            Text(o.replayDesc, color = Neon.Dim, fontSize = 11.sp)
            OutlinedButton(onClick = { vm.setOnboardingDone(false) }, modifier = Modifier.fillMaxWidth()) {
                Text(o.replayBtn)
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Neon.Surface),
        border = BorderStroke(1.dp, Neon.Outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Neon.Cyan, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SwitchRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Neon.Text)
            if (desc != null) Text(desc, color = Neon.Dim, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
