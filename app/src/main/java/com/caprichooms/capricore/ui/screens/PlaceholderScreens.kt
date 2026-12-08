package com.caprichooms.capricore.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caprichooms.capricore.ui.components.CapriStatusPill
import com.caprichooms.capricore.ui.components.ChamferedHudPanel
import com.caprichooms.capricore.ui.components.ChamferedHudShape
import com.caprichooms.capricore.ui.components.CyberpunkBackdrop
import com.caprichooms.capricore.ui.theme.Exo2FontFamily
import com.caprichooms.capricore.ui.theme.LocalCapriPalette

@Composable
fun ApiVoiceSettingsScreen(onBack: () -> Unit) {
    SubScreenScaffold(
        title = "API & VOICE SETTINGS",
        badge = "STEP 1.3 PLACEHOLDER",
        onBack = onBack,
    ) {
        PlaceholderHudCard(
            heading = "External AI & Speech Pipeline",
            body = "Reserved for Step 1.3:\n" +
                "• OpenAI-compatible API endpoint profiles (OpenRouter, Gemini, ProxyAPI, custom /v1)\n" +
                "• ChatGPT Plan PKCE OAuth connection & encrypted keystore storage\n" +
                "• Android SpeechRecognizer (STT) & external / native TTS voice selection",
        )
    }
}

@Composable
fun PersonaSettingsScreen(onBack: () -> Unit) {
    SubScreenScaffold(
        title = "PERSONA SETTINGS",
        badge = "STEP 1.4 PLACEHOLDER",
        onBack = onBack,
    ) {
        PlaceholderHudCard(
            heading = "Communication Styles & Memory",
            body = "Reserved for Step 1.4:\n" +
                "• Communication style presets: Neutral, Romantic, Business, Wild\n" +
                "• Editable companion personality prompt & owner preferences (USER.md / MEMORY.md)\n" +
                "• Local FTS5 Knowledge Base & AES-256-GCM Private Memory",
        )
    }
}

@Composable
private fun SubScreenScaffold(
    title: String,
    badge: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalCapriPalette.current

    CyberpunkBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = ChamferedHudShape(5.dp),
                    color = palette.shadeMask,
                    border = BorderStroke(1.dp, palette.border),
                    onClick = onBack,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.cyan,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.brightCyan,
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp,
                    )
                }
                CapriStatusPill(label = badge, active = false)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun PlaceholderHudCard(
    heading: String,
    body: String,
) {
    val palette = LocalCapriPalette.current
    ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = heading,
                color = palette.cyan,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
            Text(
                text = body,
                color = palette.text,
                fontFamily = Exo2FontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
        }
    }
}
