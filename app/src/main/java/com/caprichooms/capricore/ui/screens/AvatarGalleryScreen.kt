package com.caprichooms.capricore.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caprichooms.capricore.BuildConfig
import com.caprichooms.capricore.audio.LipSyncState
import com.caprichooms.capricore.ui.assets.CharacterPackInventory
import com.caprichooms.capricore.ui.assets.CharacterPackSource
import com.caprichooms.capricore.ui.assets.DiscoveredSpriteEntry
import com.caprichooms.capricore.ui.avatar.CapriCharacterCanvas
import com.caprichooms.capricore.ui.avatar.CapriExpression
import com.caprichooms.capricore.ui.avatar.CapriPreviewAnimation
import com.caprichooms.capricore.ui.avatar.CapriRigController
import com.caprichooms.capricore.ui.components.CapriStatusPill
import com.caprichooms.capricore.ui.components.ChamferedHudPanel
import com.caprichooms.capricore.ui.components.ChamferedHudShape
import com.caprichooms.capricore.ui.components.CyberpunkBackdrop
import com.caprichooms.capricore.ui.theme.CapriThemePreset
import com.caprichooms.capricore.ui.theme.Exo2FontFamily
import com.caprichooms.capricore.ui.theme.LocalCapriPalette

private enum class GalleryTab(val label: String) {
    ANIMATIONS("Animations"),
    EXPRESSIONS("Expressions"),
    PACK("Pack & Poses"),
    SYSTEM("HUD & Rig"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarGalleryScreen(
    rigController: CapriRigController,
    inventory: CharacterPackInventory,
    lipSyncState: LipSyncState,
    importStatusMessage: String?,
    activePreset: CapriThemePreset,
    onSelectPreset: (CapriThemePreset) -> Unit,
    onTestLipSyncToggle: () -> Unit,
    onImportZipUri: (Uri) -> Unit,
    onClearImportedPack: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalCapriPalette.current
    var selectedTab by remember { mutableStateOf(GalleryTab.ANIMATIONS) }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportZipUri(uri)
        }
    }

    CyberpunkBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar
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
                Text(
                    text = "AVATAR GALLERY & RIG",
                    color = palette.brightCyan,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                CapriStatusPill(
                    label = if (rigController.autoMode) "AUTO MODE" else "LOCKED",
                    active = rigController.autoMode,
                )
            }

            // Interactive top preview stage
            ChamferedHudPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp),
                cornerCut = 8.dp,
                borderColor = palette.borderStrong,
                containerColor = palette.shadeMask,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CapriCharacterCanvas(
                        rigController = rigController,
                        inventory = inventory,
                        lipSyncState = lipSyncState,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Top-left live rig state badge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HudBadgeChip(text = rigController.lastReactionLabel)
                        if (lipSyncState.isPlaying) {
                            HudBadgeChip(
                                text = "MOUTH: ${lipSyncState.mouthShape.name}",
                                accent = true,
                            )
                        }
                    }

                    // Bottom-right audio amplitude bar when speaking
                    if (lipSyncState.isPlaying) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .width(86.dp)
                                .height(6.dp)
                                .clip(ChamferedHudShape(2.dp))
                                .background(palette.panelRaised)
                                .border(1.dp, palette.border, ChamferedHudShape(2.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(lipSyncState.amplitude.coerceIn(0.05f, 1f))
                                    .background(palette.pink),
                            )
                        }
                    } else {
                        Text(
                            text = "Tap head to headpat · Tap body to react",
                            color = palette.muted.copy(alpha = 0.78f),
                            fontFamily = Exo2FontFamily,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp),
                        )
                    }
                }
            }

            // Primary rig action strip: Auto/Lock, Test Lip Sync, Import ZIP Pack
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButtonChip(
                    modifier = Modifier.weight(1f),
                    icon = if (rigController.autoMode) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                    label = if (rigController.autoMode) "Auto Mode" else "Pose Locked",
                    highlighted = !rigController.autoMode,
                    onClick = { rigController.setAutoModeEnabled(!rigController.autoMode) },
                )
                ActionButtonChip(
                    modifier = Modifier.weight(1f),
                    icon = if (lipSyncState.isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    label = if (lipSyncState.isPlaying) "Stop Audio" else "Test Lip Sync",
                    highlighted = lipSyncState.isPlaying,
                    onClick = onTestLipSyncToggle,
                )
                ActionButtonChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Archive,
                    label = "Import .zip",
                    highlighted = false,
                    onClick = {
                        zipPicker.launch(
                            arrayOf(
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/octet-stream",
                            ),
                        )
                    },
                )
            }

            if (!importStatusMessage.isNullOrBlank()) {
                ChamferedHudPanel(
                    modifier = Modifier.fillMaxWidth(),
                    cornerCut = 5.dp,
                    borderColor = palette.cyan.copy(alpha = 0.75f),
                    containerColor = palette.panelRaised,
                ) {
                    Text(
                        text = importStatusMessage,
                        color = palette.brightCyan,
                        fontFamily = Exo2FontFamily,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // Category Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GalleryTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = ChamferedHudShape(4.dp),
                        color = if (selected) palette.cyan.copy(alpha = 0.22f) else palette.shadeMask,
                        border = BorderStroke(1.dp, if (selected) palette.cyan else palette.border),
                        onClick = { selectedTab = tab },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = tab.label.uppercase(),
                                color = if (selected) palette.brightCyan else palette.muted,
                                fontFamily = Exo2FontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Scrollable Tab Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (selectedTab) {
                    GalleryTab.ANIMATIONS -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 2,
                        ) {
                            CapriPreviewAnimation.entries.forEach { anim ->
                                val selected = rigController.lockedAnimation == anim && rigController.lockedSpriteId == null
                                GalleryOptionCard(
                                    title = anim.title,
                                    subtitle = anim.subtitle,
                                    selected = selected,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        rigController.selectAnimationPreview(
                                            animation = anim,
                                            lockPose = !rigController.autoMode,
                                            onRequestTestLipSync = onTestLipSyncToggle,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    GalleryTab.EXPRESSIONS -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 2,
                        ) {
                            CapriExpression.entries.forEach { expr ->
                                val selected = rigController.lockedExpression == expr && rigController.lockedSpriteId == null
                                GalleryOptionCard(
                                    title = expr.title,
                                    subtitle = "Aliases: ${expr.spriteAliases.joinToString(", ")}",
                                    selected = selected,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        rigController.selectExpressionPreview(
                                            expression = expr,
                                            lockPose = !rigController.autoMode,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    GalleryTab.PACK -> {
                        ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "HYBRID SPRITE LOADER",
                                    color = palette.cyan,
                                    fontFamily = Exo2FontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.1.sp,
                                )
                                Text(
                                    text = "Source: ${inventory.source.label}",
                                    color = palette.text,
                                    fontFamily = Exo2FontFamily,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = inventory.statusNote,
                                    color = palette.muted,
                                    fontFamily = Exo2FontFamily,
                                    fontSize = 12.sp,
                                )
                                if (inventory.source == CharacterPackSource.IMPORTED_ZIP) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = ChamferedHudShape(4.dp),
                                        color = palette.warningSurface,
                                        border = BorderStroke(1.dp, palette.warningBorder),
                                        onClick = onClearImportedPack,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Clear imported pack",
                                                tint = palette.warningBorder,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "REMOVE IMPORTED PACK",
                                                color = palette.warningBorder,
                                                fontFamily = Exo2FontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (inventory.sprites.isEmpty()) {
                            ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "No External Sprites Imported Yet",
                                        color = palette.brightCyan,
                                        fontFamily = Exo2FontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = "Tap \"Import .zip\" above to load compressed WebP/PNG Capri sprites into internal storage, or run scripts/import-capri-assets.sh before building.",
                                        color = palette.muted,
                                        fontFamily = Exo2FontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 2,
                            ) {
                                inventory.sprites.values.forEach { entry ->
                                    ImportedSpriteCard(
                                        entry = entry,
                                        selected = rigController.lockedSpriteId == entry.id,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            rigController.selectImportedSprite(
                                                entry = entry,
                                                lockPose = !rigController.autoMode,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    GalleryTab.SYSTEM -> {
                        ChamferedHudPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "HUD THEME PRESET",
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
                                        Surface(
                                            shape = ChamferedHudShape(5.dp),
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
                                    text = "RIG & BUILD DIAGNOSTICS",
                                    color = palette.cyan,
                                    fontFamily = Exo2FontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.2.sp,
                                )
                                GalleryDebugRow("Port Baseline", "CapriCore v1.4.2 (Step 1.2)")
                                GalleryDebugRow("Rig Renderer", inventory.source.label)
                                GalleryDebugRow("Loaded Images", inventory.sprites.size.toString())
                                GalleryDebugRow("Manifest Frames", inventory.manifestFrameCount.toString())
                                GalleryDebugRow("Lip Sync Engine", "AudioTrack PCM RMS @ 24kHz")
                                GalleryDebugRow("App Version", BuildConfig.VERSION_NAME)
                                GalleryDebugRow("Android SDK", "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                                GalleryDebugRow("Device ABI", Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HudBadgeChip(
    text: String,
    accent: Boolean = false,
) {
    val palette = LocalCapriPalette.current
    val shape = ChamferedHudShape(4.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (accent) palette.pink.copy(alpha = 0.22f) else palette.panelRaised.copy(alpha = 0.86f))
            .border(1.dp, if (accent) palette.pink else palette.border, shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = if (accent) palette.brightCyan else palette.cyan,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun ActionButtonChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    Surface(
        modifier = modifier,
        shape = ChamferedHudShape(5.dp),
        color = if (highlighted) palette.cyan.copy(alpha = 0.20f) else palette.panelRaised,
        border = BorderStroke(1.dp, if (highlighted) palette.cyan else palette.border),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) palette.brightCyan else palette.cyan,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = if (highlighted) palette.brightCyan else palette.text,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GalleryOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    Surface(
        modifier = modifier,
        shape = ChamferedHudShape(6.dp),
        color = if (selected) palette.cyan.copy(alpha = 0.18f) else palette.panel,
        border = BorderStroke(1.dp, if (selected) palette.cyan else palette.border),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title.uppercase(),
                color = if (selected) palette.brightCyan else palette.cyan,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = palette.muted,
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ImportedSpriteCard(
    entry: DiscoveredSpriteEntry,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    Surface(
        modifier = modifier,
        shape = ChamferedHudShape(6.dp),
        color = if (selected) palette.cyan.copy(alpha = 0.18f) else palette.panel,
        border = BorderStroke(1.dp, if (selected) palette.cyan else palette.border),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                bitmap = entry.bitmap,
                contentDescription = entry.title,
                modifier = Modifier
                    .size(44.dp)
                    .clip(ChamferedHudShape(4.dp))
                    .background(palette.shadeMask),
                contentScale = ContentScale.Fit,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = palette.text,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.category,
                    color = palette.muted,
                    fontFamily = Exo2FontFamily,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun GalleryDebugRow(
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
            fontSize = 12.sp,
        )
        Text(
            text = value,
            color = palette.text,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
        )
    }
}
