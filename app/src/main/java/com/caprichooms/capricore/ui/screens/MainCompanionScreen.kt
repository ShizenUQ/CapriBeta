package com.caprichooms.capricore.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caprichooms.capricore.BuildConfig
import com.caprichooms.capricore.R
import com.caprichooms.capricore.ui.assets.LoadedCapriSprite
import com.caprichooms.capricore.ui.components.CapriStatusPill
import com.caprichooms.capricore.ui.components.ChamferedHudPanel
import com.caprichooms.capricore.ui.components.ChamferedHudShape
import com.caprichooms.capricore.ui.components.CyberpunkBackdrop
import com.caprichooms.capricore.ui.state.ReplyPageView
import com.caprichooms.capricore.ui.theme.Exo2FontFamily
import com.caprichooms.capricore.ui.theme.LocalCapriPalette

@Composable
fun MainCompanionScreen(
    sprite: LoadedCapriSprite,
    replyView: ReplyPageView,
    onStepReplyPage: (Int) -> Unit,
    onSendPreviewMessage: (String) -> Unit,
    onOpenApiVoiceSettings: () -> Unit,
    onOpenPersonaSettings: () -> Unit,
    onOpenCharacterDebug: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val submitDraft = {
        val trimmed = draft.trim()
        if (trimmed.isNotEmpty()) {
            onSendPreviewMessage(trimmed)
            draft = ""
        }
    }

    CyberpunkBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CapriTopBar(
                onOpenApiVoiceSettings = onOpenApiVoiceSettings,
                onOpenPersonaSettings = onOpenPersonaSettings,
                onOpenCharacterDebug = onOpenCharacterDebug,
            )

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AvatarStage(
                        sprite = sprite,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        PagedReplyBubble(
                            replyView = replyView,
                            onStep = onStepReplyPage,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MessageComposerBar(
                            value = draft,
                            onValueChange = { draft = it },
                            onSend = submitDraft,
                        )
                    }
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val compactHeight = maxHeight < 420.dp
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        AvatarStage(
                            sprite = sprite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        PagedReplyBubble(
                            replyView = replyView,
                            onStep = onStepReplyPage,
                            compact = compactHeight,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MessageComposerBar(
                            value = draft,
                            onValueChange = { draft = it },
                            onSend = submitDraft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapriTopBar(
    onOpenApiVoiceSettings: () -> Unit,
    onOpenPersonaSettings: () -> Unit,
    onOpenCharacterDebug: () -> Unit,
) {
    val palette = LocalCapriPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.cyan),
            )
            Image(
                painter = painterResource(id = R.drawable.capri_wordmark),
                contentDescription = "CapriCore",
                modifier = Modifier.height(18.dp),
                contentScale = ContentScale.FillHeight,
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME.substringBefore('-')}",
                color = palette.muted,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CapriStatusPill(
                label = "LOCAL UI",
                active = true,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HudIconAction(
                icon = Icons.Outlined.Tune,
                label = "API & Voice Settings",
                onClick = onOpenApiVoiceSettings,
            )
            HudIconAction(
                icon = Icons.Outlined.Psychology,
                label = "Persona Settings",
                onClick = onOpenPersonaSettings,
            )
            HudIconAction(
                icon = Icons.Outlined.BugReport,
                label = "Character & Debug Status",
                onClick = onOpenCharacterDebug,
            )
        }
    }
}

@Composable
private fun HudIconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = LocalCapriPalette.current
    val shape = ChamferedHudShape(5.dp)

    Surface(
        modifier = Modifier
            .size(36.dp)
            .semantics { contentDescription = label },
        shape = shape,
        color = palette.shadeMask,
        border = BorderStroke(1.dp, palette.border),
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.cyan,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun AvatarStage(
    sprite: LoadedCapriSprite,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "capri-idle-breath")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "capri-breath-y",
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Soft floor glow ring matching CapriCore's transparent stage anchor
        Box(
            modifier = Modifier
                .size(width = 210.dp, height = 36.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.cyan.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        val spriteModifier = Modifier
            .fillMaxHeight(0.92f)
            .graphicsLayer {
                translationY = floatOffset
            }

        if (sprite.bitmap != null) {
            Image(
                bitmap = sprite.bitmap,
                contentDescription = "Capri 2D avatar",
                modifier = spriteModifier,
                contentScale = ContentScale.Fit,
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.capri_fallback),
                contentDescription = "Capri fallback avatar",
                modifier = spriteModifier,
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun PagedReplyBubble(
    replyView: ReplyPageView,
    onStep: (Int) -> Unit,
    compact: Boolean = false,
) {
    val palette = LocalCapriPalette.current
    val textShadow = Shadow(
        color = Color.Black,
        offset = Offset(0f, 2f),
        blurRadius = 6f,
    )

    ChamferedHudPanel(
        modifier = Modifier.fillMaxWidth(),
        cornerCut = 8.dp,
        borderColor = palette.border,
        containerColor = palette.shadeMask,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = replyView.text.ifEmpty { "Signal idle." },
                color = palette.subtitleText,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 15.sp else 17.sp,
                lineHeight = if (compact) 21.sp else 23.sp,
                style = TextStyle(shadow = textShadow),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = replyView.stateLabel,
                    color = palette.cyan,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    style = TextStyle(shadow = textShadow),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PagerStepButton(
                        icon = Icons.Outlined.ChevronLeft,
                        label = "Previous reply page",
                        enabled = replyView.hasPrevious,
                        onClick = { onStep(-1) },
                    )
                    Text(
                        text = if (replyView.total > 0) "${replyView.index + 1} / ${replyView.total}" else "0 / 0",
                        color = palette.text,
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    PagerStepButton(
                        icon = Icons.Outlined.ChevronRight,
                        label = "Next reply page",
                        enabled = replyView.hasNext,
                        onClick = { onStep(1) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PagerStepButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalCapriPalette.current
    Box(
        modifier = Modifier
            .size(width = 30.dp, height = 26.dp)
            .clip(ChamferedHudShape(4.dp))
            .background(if (enabled) palette.panelRaised else palette.shadeMask.copy(alpha = 0.45f))
            .border(
                1.dp,
                if (enabled) palette.border else palette.border.copy(alpha = 0.35f),
                ChamferedHudShape(4.dp),
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) palette.cyan else palette.muted.copy(alpha = 0.38f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MessageComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val palette = LocalCapriPalette.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = ChamferedHudShape(7.dp)
    val borderColor = if (isFocused) palette.cyan else palette.border
    val bgBrush = if (isFocused) {
        Brush.horizontalGradient(
            listOf(Color(0xD907121C), Color(0xBD0B1D27)),
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xB807121C), Color(0x9407121C)),
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = ">",
            color = palette.pink,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Message Capri...",
                    color = palette.muted.copy(alpha = 0.7f),
                    fontFamily = Exo2FontFamily,
                    fontSize = 15.sp,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                textStyle = TextStyle(
                    color = palette.text,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                cursorBrush = SolidColor(palette.cyan),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(
                    onSend = { onSend() },
                ),
            )
        }

        val canSend = value.isNotBlank()
        IconButton(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier
                .size(38.dp)
                .clip(ChamferedHudShape(5.dp))
                .background(if (canSend) palette.cyan.copy(alpha = 0.16f) else Color.Transparent),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send message",
                tint = if (canSend) palette.cyan else palette.muted.copy(alpha = 0.4f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
