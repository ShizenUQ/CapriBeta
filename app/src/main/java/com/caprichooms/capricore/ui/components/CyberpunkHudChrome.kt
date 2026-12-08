package com.caprichooms.capricore.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caprichooms.capricore.ui.theme.Exo2FontFamily
import com.caprichooms.capricore.ui.theme.LocalCapriPalette

/**
 * Cut-corner HUD polygon matching CapriCore's `.composer` CSS:
 * `clip-path: polygon(6px 0, 100% 0, 100% calc(100% - 6px), calc(100% - 6px) 100%, 0 100%, 0 6px)`.
 */
class ChamferedHudShape(
    private val cornerCut: Dp = 8.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cut = with(density) { cornerCut.toPx() }
            .coerceAtMost(minOf(size.width, size.height) / 2f)
        val path = Path().apply {
            moveTo(cut, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - cut)
            lineTo(size.width - cut, size.height)
            lineTo(0f, size.height)
            lineTo(0f, cut)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Full-screen cyberpunk HUD backdrop:
 * deep gradient + subtle grid + horizontal scanline texture + feathered center vignette
 * inspired by `cyberpunk.css` and `dimming-mask.mjs`.
 */
@Composable
fun CyberpunkBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalCapriPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.deepBackdrop,
                        palette.background,
                        palette.deepBackdrop,
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStepPx = 30.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = palette.gridLine,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f,
                )
                x += gridStepPx
            }

            var y = 0f
            while (y <= size.height) {
                drawLine(
                    color = palette.gridLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += gridStepPx
            }

            // Subtle CRT/signal scanlines
            val scanStep = 4.dp.toPx()
            var sy = 0f
            while (sy <= size.height) {
                drawLine(
                    color = palette.scanline,
                    start = Offset(0f, sy),
                    end = Offset(size.width, sy),
                    strokeWidth = 1.dp.toPx(),
                )
                sy += scanStep
            }

            // Soft HUD ambient glow behind the companion stage
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.cyan.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = minOf(size.width, size.height) * 0.52f,
                ),
                radius = minOf(size.width, size.height) * 0.52f,
                center = Offset(size.width * 0.5f, size.height * 0.42f),
            )
        }

        content()
    }
}

@Composable
fun ChamferedHudPanel(
    modifier: Modifier = Modifier,
    cornerCut: Dp = 8.dp,
    borderColor: Color = LocalCapriPalette.current.border,
    containerColor: Color = LocalCapriPalette.current.panel,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = ChamferedHudShape(cornerCut)
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(content = content)
    }
}

@Composable
fun CapriStatusPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    val dotColor = if (active) palette.cyan else palette.pink
    val shape = ChamferedHudShape(5.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.shadeMask)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label.uppercase(),
            color = palette.brightCyan,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.1.sp,
            maxLines = 1,
        )
    }
}
