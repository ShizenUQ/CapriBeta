package com.caprichooms.capricore.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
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
import com.caprichooms.capricore.BuildConfig
import com.caprichooms.capricore.ui.assets.LoadedCapriSprite
import com.caprichooms.capricore.ui.components.CapriStatusPill
import com.caprichooms.capricore.ui.components.ChamferedHudPanel
import com.caprichooms.capricore.ui.components.ChamferedHudShape
import com.caprichooms.capricore.ui.components.CyberpunkBackdrop
import com.caprichooms.capricore.ui.theme.CapriThemePreset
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterDebugScreen(
    sprite: LoadedCapriSprite,
    activePreset: CapriThemePreset,
    onSelectPreset: (CapriThemePreset) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalCapriPalette.current

    SubScreenScaffold(
        title = "CHARACTER & DEBUG STATUS",
        badge = "STEP 1.1 DIAGNOSTICS",
        onBack = onBack,
    ) {
        ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "CAPRI 2D SPRITE PACK",
                    color = palette.cyan,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp,
                )
                DebugRow(
                    label = "Mode",
                    value = if (sprite.status.usingFallback) "Bundled Fallback Silhouette" else "Imported 2D Sprite Pack",
                )
                DebugRow(
                    label = "Imported v1 Files",
                    value = sprite.status.importedSpriteCount.toString(),
                )
                DebugRow(
                    label = "Active Asset",
                    value = sprite.status.activeAssetPath ?: "res/drawable-nodpi/capri_fallback.png",
                )
                Text(
                    text = "Run scripts/import-capri-assets.sh to import full 2D Capri sprites from CapriCore v1.4.2.",
                    color = palette.muted,
                    fontFamily = Exo2FontFamily,
                    fontSize = 12.sp,
                )
            }
        }

        ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "HUD THEME PRESET PREVIEW",
                    color = palette.cyan,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CapriThemePreset.entries.forEach { preset ->
                        val selected = preset == activePreset
                        val chipShape = ChamferedHudShape(5.dp)
                        Surface(
                            shape = chipShape,
                            color = if (selected) palette.cyan.copy(alpha = 0.22f) else palette.panelRaised,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.cyan else palette.border,
                            ),
                            onClick = { onSelectPreset(preset) },
                        ) {
                            Text(
                                text = preset.displayName.uppercase(),
                                color = if (selected) palette.brightCyan else palette.text,
                                fontFamily = Exo2FontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "BUILD & RUNTIME",
                    color = palette.cyan,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp,
                )
                DebugRow("Port Baseline", "CapriCore v1.4.2")
                DebugRow("App Version", BuildConfig.VERSION_NAME)
                DebugRow("Android SDK", "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                DebugRow("Device ABI", Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown")
                DebugRow("Native C++/NDK", "Disabled (Step 1.1 pure Kotlin)")
            }
        }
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.All))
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

@Composable
private fun DebugRow(
    label: String,
    value: String,
) {
    val palette = LocalCapriPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.muted,
            fontFamily = Exo2FontFamily,
            fontSize = 13.sp,
        )
        Text(
            text = value,
            color = palette.text,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
        )
    }
}
