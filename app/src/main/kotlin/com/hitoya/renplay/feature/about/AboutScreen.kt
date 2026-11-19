package com.hitoya.renplay.feature.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.BuildConfig
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.theme.Neon

private val PaperBg = Color(0xFFF7F7F7)
private val PaperInk = Color(0xFF0A0A0A)
private val PaperDim = Color(0xFF55595F)

private const val REPORT_URL = "https://hitoya-interactive-devlogs.vercel.app"

@Composable
fun AboutScreen() {
    val s = LocalStr.current
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Text(s.aboutTitle, color = Neon.Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = PaperBg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HitoyaLogo(size = 78.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("HITOYA Interactive", color = PaperInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(s.logoTagline, color = PaperDim, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("REN'PLAY", color = PaperInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text(s.tagline, color = PaperInk, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                InfoRow(s.developerLabel, "HITOYA Interactive")
                InfoRow(s.versionLabel, BuildConfig.VERSION_NAME)
                Text(s.poweredBy, color = PaperDim, fontSize = 12.sp)
            }
        }

        Expandable(s.tosTitle, s.tosBody, s.expand, s.collapse, startOpen = false)
        Expandable(s.licensesTitle, s.licensesBody, s.expand, s.collapse, startOpen = false)

        Card(
            colors = CardDefaults.cardColors(containerColor = Neon.Surface),
            border = BorderStroke(1.dp, Neon.Outline),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.reportTitle, color = Neon.Cyan, fontWeight = FontWeight.SemiBold)
                Text(s.reportDesc, color = Neon.Dim, fontSize = 12.sp)
                Button(
                    onClick = { runCatching { uriHandler.openUri(REPORT_URL) } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(s.reportBtn) }
            }
        }

        Text(s.disclaimer, color = Neon.Dim, fontSize = 11.sp)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PaperDim, fontSize = 13.sp)
        Text(value, color = PaperInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Expandable(title: String, body: String, expand: String, collapse: String, startOpen: Boolean) {
    var open by rememberSaveable(title) { mutableStateOf(startOpen) }
    Card(
        colors = CardDefaults.cardColors(containerColor = Neon.Surface),
        border = BorderStroke(1.dp, Neon.Outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Neon.Cyan, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { open = !open }) { Text(if (open) collapse else expand) }
            }
            if (open) {
                Spacer(Modifier.height(6.dp))
                Text(body, color = Neon.Text, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}
