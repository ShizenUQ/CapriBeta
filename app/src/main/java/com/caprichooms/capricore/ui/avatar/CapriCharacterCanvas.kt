package com.caprichooms.capricore.ui.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.caprichooms.capricore.audio.LipSyncState
import com.caprichooms.capricore.audio.MouthShape
import com.caprichooms.capricore.ui.assets.CharacterPackInventory
import com.caprichooms.capricore.ui.theme.CapriPalette
import com.caprichooms.capricore.ui.theme.LocalCapriPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * 60fps 2D Layered Capri Character Renderer.
 *
 * Mirrors CapriCore v1.4.2's `avatar-layered-blink.mjs`, `avatar-face-expressions.mjs`,
 * `avatar-headpat.mjs`, and `avatar-mouth.mjs`:
 * - Uses imported `.webp`/`.png` sprites from `filesDir` or `assets` when available
 * - Renders a clean multi-layered cyberpunk Compose vector rig as seamless fallback
 * - Drives mouth shapes strictly from active [LipSyncState] audio playback
 * - Supports headpat vs body tap detection with bounce physics and particle bursts
 */
@Composable
fun CapriCharacterCanvas(
    rigController: CapriRigController,
    inventory: CharacterPackInventory,
    lipSyncState: LipSyncState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCapriPalette.current
    var frameNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Randomized layered blink scheduler matching CapriCore's 1710ms blink envelope
    var blinkStartMs by remember { mutableLongStateOf(-10_000L) }
    var nextAutoBlinkMs by remember { mutableLongStateOf(System.currentTimeMillis() + 1800L) }

    LaunchedEffect(rigController.forcedBlinkTriggerMs) {
        if (rigController.forcedBlinkTriggerMs > 0L) {
            blinkStartMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                frameNowMs = now
                rigController.tickPrune(now)

                val previewLockedBlink = !rigController.autoMode &&
                    rigController.lockedAnimation == CapriPreviewAnimation.BLINK
                if (now >= nextAutoBlinkMs && (rigController.autoMode || previewLockedBlink)) {
                    blinkStartMs = now
                    val nextDelay = if (previewLockedBlink) 2000L else Random.nextLong(2700L, 5400L)
                    nextAutoBlinkMs = now + nextDelay
                }
            }
        }
    }

    val blinkClosure = computeLayeredBlinkClosure(
        nowMs = frameNowMs,
        blinkStartMs = blinkStartMs,
    )
    val expression = rigController.activeExpression(
        nowMs = frameNowMs,
        isSpeaking = lipSyncState.isPlaying,
    )
    val activeMouthId = if (lipSyncState.isPlaying) {
        when (lipSyncState.mouthShape) {
            MouthShape.CLOSED -> null
            MouthShape.SMALL -> "small"
            MouthShape.ROUND -> "round"
            MouthShape.WIDE -> "wide"
        }
    } else {
        null
    }

    val activeSprite = rigController.resolveActiveSprite(
        inventory = inventory,
        expression = expression,
        isBlinking = blinkClosure > 0.52f,
        mouthShapeId = activeMouthId,
    )

    Box(
        modifier = modifier
            .semantics { contentDescription = "Capri interactive 2D companion rig" }
            .pointerInput(rigController) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    val norm = Offset(
                        x = (offset.x / width).coerceIn(0f, 1f),
                        y = (offset.y / height).coerceIn(0f, 1f),
                    )
                    // Crown / face sits in upper ~45% of the stage frame
                    val region = if (norm.y < 0.46f) {
                        CapriTouchRegion.HEAD
                    } else {
                        CapriTouchRegion.BODY
                    }
                    rigController.onTouchRegion(region, norm)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nowSec = (frameNowMs % 600_000L) / 1000f
            val breathWave = sin(nowSec * (2f * PI.toFloat() / 2.85f))
            val swayWave = sin(nowSec * (2f * PI.toFloat() / 5.4f))

            // Damped spring bounce impulse from headpat / tap
            val bounceElapsed = (frameNowMs - rigController.bounceTriggerMs).coerceAtLeast(0L)
            val bounceOffset = if (bounceElapsed in 0L..540L) {
                val p = bounceElapsed / 540f
                val decay = (1f - p) * (1f - p)
                sin(p * PI.toFloat() * 2.5f) * decay * rigController.bounceStrength * (size.height * 0.025f)
            } else {
                0f
            }

            val breathY = breathWave * (size.height * 0.011f) - bounceOffset
            val swayX = swayWave * (size.width * 0.008f)
            val tiltDeg = swayWave * 1.1f + if (expression == CapriExpression.THINKING) -2.4f else 0f

            // Ground holographic glow ring
            val haloRadius = minOf(size.width, size.height) * 0.34f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.cyan.copy(alpha = if (lipSyncState.isPlaying) 0.34f else 0.22f),
                        palette.pink.copy(alpha = if (expression == CapriExpression.AFFECTIONATE) 0.14f else 0.05f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.90f),
                    radius = haloRadius,
                ),
                topLeft = Offset(size.width * 0.5f - haloRadius, size.height * 0.82f),
                size = Size(haloRadius * 2f, size.height * 0.15f),
            )

            if (activeSprite != null) {
                // Imported WebP / PNG Sprite Mode
                val bmp = activeSprite.bitmap
                val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val maxH = size.height * 0.92f
                val maxW = size.width * 0.92f
                var drawW = maxH * imgAspect
                var drawH = maxH
                if (drawW > maxW) {
                    drawW = maxW
                    drawH = drawW / imgAspect
                }
                val dstX = ((size.width - drawW) / 2f + swayX).toInt()
                val dstY = (size.height * 0.94f - drawH + breathY).toInt()

                withTransform({
                    rotate(
                        degrees = tiltDeg * 0.6f,
                        pivot = Offset(size.width * 0.5f, size.height * 0.85f),
                    )
                }) {
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(drawW.toInt().coerceAtLeast(1), drawH.toInt().coerceAtLeast(1)),
                    )
                }
            } else {
                // Built-in 60fps Stylized Compose Vector Capri Rig
                drawStylizedCapriRig(
                    palette = palette,
                    expression = expression,
                    blinkClosure = blinkClosure,
                    lipSyncState = lipSyncState,
                    breathY = breathY,
                    swayX = swayX,
                    tiltDeg = tiltDeg,
                    nowSec = nowSec,
                )
            }

            // Floating heart & neon spark particles from headpats and taps
            drawParticles(
                particles = rigController.particles,
                nowMs = frameNowMs,
                palette = palette,
            )
        }
    }
}

/**
 * Mirrors CapriCore's `avatar-layered-blink.mjs` timing:
 * `layeredBlinkDuration = 1710`, `blinkOffset(ms) = ms / 1.5`,
 * smooth closure ramp starting at 410ms.
 */
private fun computeLayeredBlinkClosure(nowMs: Long, blinkStartMs: Long): Float {
    val elapsed = (nowMs - blinkStartMs).toFloat()
    if (elapsed < 0f || elapsed > 1710f) return 0f

    fun smoothRamp(start: Float, duration: Float): Float {
        val t = ((elapsed - start) / duration).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    val closeStart = 410f
    val closeDur = 230f / 1.5f
    val openStart = 410f + 320f / 1.5f
    val openDur = 270f / 1.5f
    return (smoothRamp(closeStart, closeDur) - smoothRamp(openStart, openDur)).coerceIn(0f, 1f)
}

private fun DrawScope.drawStylizedCapriRig(
    palette: CapriPalette,
    expression: CapriExpression,
    blinkClosure: Float,
    lipSyncState: LipSyncState,
    breathY: Float,
    swayX: Float,
    tiltDeg: Float,
    nowSec: Float,
) {
    val unit = minOf(size.width * 0.92f, size.height * 0.92f)
    val cx = size.width * 0.5f + swayX
    val baseY = size.height * 0.92f + breathY

    val hairDark = Color(0xFF14212B)
    val hairMid = Color(0xFF1E3746)
    val jacketDark = Color(0xFF0E1822)
    val jacketMid = Color(0xFF172B38)
    val skinBase = Color(0xFFF6DFD8)
    val skinShade = Color(0xFFE0BEB6)
    val blushColor = Color(0xFFFF6D94)

    withTransform({
        rotate(
            degrees = tiltDeg,
            pivot = Offset(cx, baseY - unit * 0.25f),
        )
    }) {
        // 1. Back hair silhouette
        val backHairPath = Path().apply {
            moveTo(cx - unit * 0.21f, baseY - unit * 0.68f)
            cubicTo(
                cx - unit * 0.25f, baseY - unit * 0.48f,
                cx - unit * 0.23f, baseY - unit * 0.34f,
                cx - unit * 0.14f, baseY - unit * 0.31f,
            )
            lineTo(cx + unit * 0.15f, baseY - unit * 0.31f)
            cubicTo(
                cx + unit * 0.24f, baseY - unit * 0.35f,
                cx + unit * 0.26f, baseY - unit * 0.49f,
                cx + unit * 0.22f, baseY - unit * 0.68f,
            )
            cubicTo(
                cx + unit * 0.16f, baseY - unit * 0.88f,
                cx - unit * 0.16f, baseY - unit * 0.88f,
                cx - unit * 0.21f, baseY - unit * 0.68f,
            )
            close()
        }
        drawPath(backHairPath, color = hairDark)

        // 2. Torso & cyberpunk high-collar jacket
        val torsoPath = Path().apply {
            moveTo(cx - unit * 0.25f, baseY)
            lineTo(cx - unit * 0.22f, baseY - unit * 0.25f)
            cubicTo(
                cx - unit * 0.19f, baseY - unit * 0.37f,
                cx - unit * 0.11f, baseY - unit * 0.41f,
                cx - unit * 0.055f, baseY - unit * 0.42f,
            )
            lineTo(cx + unit * 0.055f, baseY - unit * 0.42f)
            cubicTo(
                cx + unit * 0.11f, baseY - unit * 0.41f,
                cx + unit * 0.19f, baseY - unit * 0.37f,
                cx + unit * 0.22f, baseY - unit * 0.25f,
            )
            lineTo(cx + unit * 0.25f, baseY)
            close()
        }
        drawPath(
            path = torsoPath,
            brush = Brush.verticalGradient(
                colors = listOf(jacketMid, jacketDark),
                startY = baseY - unit * 0.42f,
                endY = baseY,
            ),
        )
        drawPath(
            path = torsoPath,
            color = palette.cyan.copy(alpha = 0.65f),
            style = Stroke(width = (unit * 0.0055f).coerceAtLeast(1.8f)),
        )

        // Inner neon jacket lapel V + chest core emblem
        val lapelPath = Path().apply {
            moveTo(cx - unit * 0.075f, baseY - unit * 0.41f)
            lineTo(cx, baseY - unit * 0.18f)
            lineTo(cx + unit * 0.075f, baseY - unit * 0.41f)
            close()
        }
        drawPath(lapelPath, color = Color(0xFF0A121A))
        drawPath(
            path = lapelPath,
            color = palette.cyan,
            style = Stroke(width = (unit * 0.0045f).coerceAtLeast(1.4f)),
        )

        // Pulsing chest node (intensifies during audio lip-sync)
        val coreGlowAlpha = if (lipSyncState.isPlaying) {
            0.45f + 0.5f * lipSyncState.amplitude
        } else {
            0.35f + 0.15f * abs(sin(nowSec * 2.1f))
        }
        drawCircle(
            color = palette.cyan.copy(alpha = coreGlowAlpha),
            radius = unit * 0.020f,
            center = Offset(cx, baseY - unit * 0.26f),
        )
        drawCircle(
            color = palette.pink.copy(alpha = 0.85f),
            radius = unit * 0.009f,
            center = Offset(cx, baseY - unit * 0.26f),
        )

        // 3. High cyber collar wings
        val leftCollar = Path().apply {
            moveTo(cx - unit * 0.08f, baseY - unit * 0.40f)
            lineTo(cx - unit * 0.155f, baseY - unit * 0.49f)
            lineTo(cx - unit * 0.09f, baseY - unit * 0.49f)
            lineTo(cx - unit * 0.045f, baseY - unit * 0.41f)
            close()
        }
        val rightCollar = Path().apply {
            moveTo(cx + unit * 0.08f, baseY - unit * 0.40f)
            lineTo(cx + unit * 0.155f, baseY - unit * 0.49f)
            lineTo(cx + unit * 0.09f, baseY - unit * 0.49f)
            lineTo(cx + unit * 0.045f, baseY - unit * 0.41f)
            close()
        }
        drawPath(leftCollar, color = jacketMid)
        drawPath(rightCollar, color = jacketMid)
        drawPath(leftCollar, color = palette.pink.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
        drawPath(rightCollar, color = palette.pink.copy(alpha = 0.7f), style = Stroke(width = 1.6f))

        // 4. Neck & cyber choker
        drawRect(
            color = skinShade,
            topLeft = Offset(cx - unit * 0.042f, baseY - unit * 0.52f),
            size = Size(unit * 0.084f, unit * 0.12f),
        )
        drawRoundRect(
            color = Color(0xFF0B141D),
            topLeft = Offset(cx - unit * 0.045f, baseY - unit * 0.455f),
            size = Size(unit * 0.090f, unit * 0.022f),
            cornerRadius = CornerRadius(unit * 0.01f, unit * 0.01f),
        )
        drawCircle(
            color = palette.cyan,
            radius = unit * 0.007f,
            center = Offset(cx, baseY - unit * 0.444f),
        )

        // 5. Head / Face contour
        val headYOffset = when (expression) {
            CapriExpression.HAPPY, CapriExpression.AFFECTIONATE -> -unit * 0.006f
            CapriExpression.THINKING -> -unit * 0.003f
            else -> 0f
        }
        val headCenterY = baseY - unit * 0.625f + headYOffset

        val facePath = Path().apply {
            moveTo(cx - unit * 0.132f, headCenterY - unit * 0.06f)
            cubicTo(
                cx - unit * 0.136f, headCenterY + unit * 0.05f,
                cx - unit * 0.085f, headCenterY + unit * 0.132f,
                cx, headCenterY + unit * 0.148f,
            )
            cubicTo(
                cx + unit * 0.085f, headCenterY + unit * 0.132f,
                cx + unit * 0.136f, headCenterY + unit * 0.05f,
                cx + unit * 0.132f, headCenterY - unit * 0.06f,
            )
            cubicTo(
                cx + unit * 0.128f, headCenterY - unit * 0.165f,
                cx - unit * 0.128f, headCenterY - unit * 0.165f,
                cx - unit * 0.132f, headCenterY - unit * 0.06f,
            )
            close()
        }
        drawPath(facePath, color = skinBase)

        // Cheek blush (intensifies for Happy & Affectionate / Headpat)
        val blushAlpha = when (expression) {
            CapriExpression.AFFECTIONATE -> 0.42f
            CapriExpression.HAPPY -> 0.28f
            CapriExpression.SURPRISED -> 0.22f
            else -> 0.12f
        }
        drawOval(
            color = blushColor.copy(alpha = blushAlpha),
            topLeft = Offset(cx - unit * 0.098f, headCenterY + unit * 0.022f),
            size = Size(unit * 0.044f, unit * 0.022f),
        )
        drawOval(
            color = blushColor.copy(alpha = blushAlpha),
            topLeft = Offset(cx + unit * 0.054f, headCenterY + unit * 0.022f),
            size = Size(unit * 0.044f, unit * 0.022f),
        )

        // Subtle anime nose shadow
        drawLine(
            color = skinShade,
            start = Offset(cx + unit * 0.002f, headCenterY + unit * 0.020f),
            end = Offset(cx - unit * 0.003f, headCenterY + unit * 0.036f),
            strokeWidth = (unit * 0.004f).coerceAtLeast(1.3f),
            cap = StrokeCap.Round,
        )

        // 6. Layered Eyes & Blink Eyelids
        val gazeShift = when (expression) {
            CapriExpression.THINKING -> Offset(unit * 0.008f, -unit * 0.007f)
            CapriExpression.ANNOYED -> Offset(-unit * 0.004f, -unit * 0.002f)
            CapriExpression.HAPPY -> Offset(0f, -unit * 0.003f)
            else -> Offset(0f, 0f)
        }

        drawCapriEyes(
            cx = cx,
            eyeY = headCenterY - unit * 0.004f,
            unit = unit,
            palette = palette,
            expression = expression,
            blinkClosure = blinkClosure,
            gazeShift = gazeShift,
            skinColor = skinBase,
        )

        // 7. Layered Eyebrows
        drawCapriEyebrows(
            cx = cx,
            browY = headCenterY - unit * 0.055f,
            unit = unit,
            hairColor = hairDark,
            expression = expression,
        )

        // 8. Layered Mouth (strictly audio-driven when speaking, expression-driven when silent)
        drawCapriMouth(
            cx = cx,
            mouthY = headCenterY + unit * 0.078f,
            unit = unit,
            palette = palette,
            expression = expression,
            lipSyncState = lipSyncState,
        )

        // 9. Front sculpted cyber-bob hair bangs & glowing neon hair highlights
        drawCapriFrontHair(
            cx = cx,
            headCenterY = headCenterY,
            unit = unit,
            hairDark = hairDark,
            hairMid = hairMid,
            palette = palette,
        )
    }
}

private fun DrawScope.drawCapriEyes(
    cx: Float,
    eyeY: Float,
    unit: Float,
    palette: CapriPalette,
    expression: CapriExpression,
    blinkClosure: Float,
    gazeShift: Offset,
    skinColor: Color,
) {
    val eyeSpacing = unit * 0.058f
    val eyeW = unit * 0.052f
    val eyeH = when (expression) {
        CapriExpression.SURPRISED -> unit * 0.054f
        CapriExpression.ANNOYED -> unit * 0.036f
        else -> unit * 0.046f
    }

    val happyCrescent = expression == CapriExpression.AFFECTIONATE || expression == CapriExpression.HAPPY
    val closedEnough = blinkClosure > 0.78f

    for (side in listOf(-1f, 1f)) {
        val ex = cx + side * eyeSpacing

        if (happyCrescent && blinkClosure < 0.4f) {
            // Joyful arched crescent eye
            val arc = Path().apply {
                moveTo(ex - eyeW * 0.48f, eyeY + eyeH * 0.12f)
                quadraticTo(
                    ex,
                    eyeY - eyeH * 0.45f,
                    ex + eyeW * 0.48f,
                    eyeY + eyeH * 0.12f,
                )
            }
            drawPath(
                path = arc,
                color = Color(0xFF111822),
                style = Stroke(
                    width = (unit * 0.0085f).coerceAtLeast(2.4f),
                    cap = StrokeCap.Round,
                ),
            )
            continue
        }

        val effectiveH = (eyeH * (1f - blinkClosure * 0.88f)).coerceAtLeast(unit * 0.005f)

        if (closedEnough) {
            // Closed eyelash line
            val seam = Path().apply {
                moveTo(ex - eyeW * 0.48f, eyeY + unit * 0.004f)
                quadraticTo(ex, eyeY + unit * 0.016f, ex + eyeW * 0.48f, eyeY + unit * 0.004f)
            }
            drawPath(
                path = seam,
                color = Color(0xFF101620),
                style = Stroke(
                    width = (unit * 0.0075f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round,
                ),
            )
            continue
        }

        // Sclera
        val eyeRect = Rect(
            left = ex - eyeW * 0.5f,
            top = eyeY - effectiveH * 0.5f,
            right = ex + eyeW * 0.5f,
            bottom = eyeY + effectiveH * 0.5f,
        )
        val socketClip = Path().apply {
            addOval(eyeRect)
        }
        drawPath(socketClip, color = Color(0xFFFDFEFE))

        clipPath(socketClip) {
            val irisCenter = Offset(ex + gazeShift.x, eyeY + gazeShift.y)
            val irisRadius = minOf(eyeW, eyeH) * 0.43f

            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A4958), palette.cyan, Color(0xFFA7FFF5)),
                    startY = irisCenter.y - irisRadius,
                    endY = irisCenter.y + irisRadius,
                ),
                radius = irisRadius,
                center = irisCenter,
            )
            // Pupil
            drawCircle(
                color = Color(0xFF07131D),
                radius = irisRadius * if (expression == CapriExpression.SURPRISED) 0.42f else 0.52f,
                center = irisCenter,
            )
            // Dual specular catchlights
            drawCircle(
                color = Color.White,
                radius = irisRadius * 0.23f,
                center = Offset(irisCenter.x - irisRadius * 0.34f, irisCenter.y - irisRadius * 0.34f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = irisRadius * 0.11f,
                center = Offset(irisCenter.x + irisRadius * 0.30f, irisCenter.y + irisRadius * 0.28f),
            )

            // Eyelid skin mask descending cleanly with blinkClosure
            if (blinkClosure > 0.04f) {
                drawRect(
                    color = skinColor,
                    topLeft = Offset(eyeRect.left - 2f, eyeRect.top - 2f),
                    size = Size(eyeRect.width + 4f, eyeRect.height * blinkClosure * 0.55f),
                )
            }
        }

        // Upper lash line
        val lash = Path().apply {
            moveTo(eyeRect.left - unit * 0.004f, eyeY - effectiveH * 0.18f)
            quadraticTo(ex, eyeRect.top - unit * 0.003f, eyeRect.right + unit * 0.004f, eyeY - effectiveH * 0.12f)
        }
        drawPath(
            path = lash,
            color = Color(0xFF0A1018),
            style = Stroke(
                width = (unit * 0.0075f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round,
            ),
        )
    }
}

private fun DrawScope.drawCapriEyebrows(
    cx: Float,
    browY: Float,
    unit: Float,
    hairColor: Color,
    expression: CapriExpression,
) {
    val spacing = unit * 0.058f
    val halfLen = unit * 0.025f
    val strokeW = (unit * 0.006f).coerceAtLeast(1.8f)

    for (side in listOf(-1f, 1f)) {
        val bx = cx + side * spacing
        val (innerOffsetY, outerOffsetY) = when (expression) {
            CapriExpression.ANNOYED -> unit * 0.009f to -unit * 0.007f
            CapriExpression.SURPRISED -> -unit * 0.012f to -unit * 0.008f
            CapriExpression.THINKING -> if (side < 0f) -unit * 0.008f to 0f else unit * 0.004f to -unit * 0.002f
            CapriExpression.HAPPY, CapriExpression.AFFECTIONATE -> -unit * 0.005f to 0f
            else -> 0f to 0f
        }
        val innerX = bx - side * halfLen
        val outerX = bx + side * halfLen
        val path = Path().apply {
            moveTo(innerX, browY + innerOffsetY)
            quadraticTo(bx, browY - unit * 0.006f + (innerOffsetY + outerOffsetY) * 0.4f, outerX, browY + outerOffsetY)
        }
        drawPath(
            path = path,
            color = hairColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCapriMouth(
    cx: Float,
    mouthY: Float,
    unit: Float,
    palette: CapriPalette,
    expression: CapriExpression,
    lipSyncState: LipSyncState,
) {
    val lipStroke = Color(0xFF281722)
    val mouthInterior = Color(0xFF56182E)
    val tongueColor = Color(0xFFE9708D)
    val strokeW = (unit * 0.0055f).coerceAtLeast(1.8f)

    if (lipSyncState.isPlaying) {
        when (lipSyncState.mouthShape) {
            MouthShape.CLOSED -> {
                val p = Path().apply {
                    moveTo(cx - unit * 0.024f, mouthY)
                    quadraticTo(cx, mouthY + unit * 0.004f, cx + unit * 0.024f, mouthY)
                }
                drawPath(p, color = lipStroke, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            }

            MouthShape.SMALL -> {
                val w = unit * 0.026f
                val h = unit * 0.015f
                val p = Path().apply {
                    addOval(Rect(cx - w * 0.5f, mouthY - h * 0.4f, cx + w * 0.5f, mouthY + h * 0.6f))
                }
                drawPath(p, color = mouthInterior)
                drawPath(p, color = lipStroke, style = Stroke(width = strokeW))
            }

            MouthShape.ROUND -> {
                val w = unit * 0.030f
                val h = unit * 0.026f
                val rect = Rect(cx - w * 0.5f, mouthY - h * 0.35f, cx + w * 0.5f, mouthY + h * 0.65f)
                val p = Path().apply { addOval(rect) }
                drawPath(p, color = mouthInterior)
                clipPath(p) {
                    drawOval(
                        color = tongueColor,
                        topLeft = Offset(cx - w * 0.34f, mouthY + h * 0.16f),
                        size = Size(w * 0.68f, h * 0.55f),
                    )
                }
                drawPath(p, color = lipStroke, style = Stroke(width = strokeW))
            }

            MouthShape.WIDE -> {
                val w = unit * 0.048f
                val h = unit * 0.028f
                val p = Path().apply {
                    moveTo(cx - w * 0.5f, mouthY - h * 0.18f)
                    quadraticTo(cx, mouthY - h * 0.32f, cx + w * 0.5f, mouthY - h * 0.18f)
                    cubicTo(
                        cx + w * 0.45f, mouthY + h * 0.72f,
                        cx - w * 0.45f, mouthY + h * 0.72f,
                        cx - w * 0.5f, mouthY - h * 0.18f,
                    )
                    close()
                }
                drawPath(p, color = mouthInterior)
                clipPath(p) {
                    drawOval(
                        color = tongueColor,
                        topLeft = Offset(cx - w * 0.32f, mouthY + h * 0.14f),
                        size = Size(w * 0.64f, h * 0.58f),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(cx - w * 0.36f, mouthY - h * 0.32f),
                        size = Size(w * 0.72f, h * 0.24f),
                    )
                }
                drawPath(p, color = lipStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            }
        }
        return
    }

    // Idle / Expression mouth (closed audio channel -> never animates arbitrarily)
    when (expression) {
        CapriExpression.NEUTRAL -> {
            val smile = Path().apply {
                moveTo(cx - unit * 0.025f, mouthY)
                quadraticTo(cx, mouthY + unit * 0.008f, cx + unit * 0.027f, mouthY - unit * 0.002f)
            }
            drawPath(smile, color = lipStroke, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }

        CapriExpression.THINKING -> {
            val flat = Path().apply {
                moveTo(cx - unit * 0.014f, mouthY + unit * 0.002f)
                quadraticTo(cx + unit * 0.004f, mouthY - unit * 0.001f, cx + unit * 0.022f, mouthY)
            }
            drawPath(flat, color = lipStroke, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }

        CapriExpression.ANNOYED -> {
            val frown = Path().apply {
                moveTo(cx - unit * 0.024f, mouthY + unit * 0.006f)
                quadraticTo(cx, mouthY - unit * 0.006f, cx + unit * 0.024f, mouthY + unit * 0.005f)
            }
            drawPath(frown, color = lipStroke, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }

        CapriExpression.SURPRISED -> {
            val o = Path().apply {
                addOval(
                    Rect(
                        cx - unit * 0.015f,
                        mouthY - unit * 0.010f,
                        cx + unit * 0.015f,
                        mouthY + unit * 0.020f,
                    ),
                )
            }
            drawPath(o, color = mouthInterior)
            drawPath(o, color = lipStroke, style = Stroke(width = strokeW))
        }

        CapriExpression.HAPPY, CapriExpression.AFFECTIONATE -> {
            val w = unit * if (expression == CapriExpression.AFFECTIONATE) 0.046f else 0.042f
            val h = unit * if (expression == CapriExpression.AFFECTIONATE) 0.026f else 0.020f
            val grin = Path().apply {
                moveTo(cx - w * 0.5f, mouthY - h * 0.15f)
                quadraticTo(cx, mouthY - h * 0.08f, cx + w * 0.5f, mouthY - h * 0.22f)
                cubicTo(
                    cx + w * 0.38f, mouthY + h * 0.72f,
                    cx - w * 0.38f, mouthY + h * 0.72f,
                    cx - w * 0.5f, mouthY - h * 0.15f,
                )
                close()
            }
            drawPath(grin, color = mouthInterior)
            clipPath(grin) {
                drawOval(
                    color = tongueColor,
                    topLeft = Offset(cx - w * 0.32f, mouthY + h * 0.16f),
                    size = Size(w * 0.64f, h * 0.54f),
                )
            }
            drawPath(grin, color = lipStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawCapriFrontHair(
    cx: Float,
    headCenterY: Float,
    unit: Float,
    hairDark: Color,
    hairMid: Color,
    palette: CapriPalette,
) {
    // Crown & sculpted asymmetric cyber-bob bangs
    val frontHair = Path().apply {
        moveTo(cx - unit * 0.155f, headCenterY - unit * 0.03f)
        cubicTo(
            cx - unit * 0.16f, headCenterY - unit * 0.175f,
            cx - unit * 0.08f, headCenterY - unit * 0.225f,
            cx, headCenterY - unit * 0.225f,
        )
        cubicTo(
            cx + unit * 0.09f, headCenterY - unit * 0.225f,
            cx + unit * 0.168f, headCenterY - unit * 0.175f,
            cx + unit * 0.162f, headCenterY - unit * 0.02f,
        )
        // Right temple framing lock
        lineTo(cx + unit * 0.15f, headCenterY + unit * 0.14f)
        quadraticTo(cx + unit * 0.128f, headCenterY + unit * 0.05f, cx + unit * 0.125f, headCenterY - unit * 0.045f)
        // Right bang sweep
        quadraticTo(cx + unit * 0.085f, headCenterY - unit * 0.075f, cx + unit * 0.048f, headCenterY - unit * 0.032f)
        quadraticTo(cx + unit * 0.052f, headCenterY - unit * 0.095f, cx + unit * 0.012f, headCenterY - unit * 0.042f)
        // Center forelock
        quadraticTo(cx - unit * 0.016f, headCenterY - unit * 0.105f, cx - unit * 0.048f, headCenterY - unit * 0.038f)
        // Left bang sweep
        quadraticTo(cx - unit * 0.092f, headCenterY - unit * 0.092f, cx - unit * 0.122f, headCenterY - unit * 0.040f)
        // Left temple framing lock
        quadraticTo(cx - unit * 0.128f, headCenterY + unit * 0.06f, cx - unit * 0.152f, headCenterY + unit * 0.135f)
        close()
    }

    drawPath(
        path = frontHair,
        brush = Brush.verticalGradient(
            colors = listOf(hairMid, hairDark),
            startY = headCenterY - unit * 0.22f,
            endY = headCenterY + unit * 0.14f,
        ),
    )

    // Glowing cyan cyber-hair streak & hairpin clip
    val streak = Path().apply {
        moveTo(cx - unit * 0.118f, headCenterY - unit * 0.065f)
        quadraticTo(cx - unit * 0.135f, headCenterY + unit * 0.04f, cx - unit * 0.148f, headCenterY + unit * 0.132f)
    }
    drawPath(
        path = streak,
        color = palette.cyan.copy(alpha = 0.85f),
        style = Stroke(width = (unit * 0.007f).coerceAtLeast(2.2f), cap = StrokeCap.Round),
    )

    // Hairpin cyber bar on right temple
    drawLine(
        color = palette.pink,
        start = Offset(cx + unit * 0.092f, headCenterY - unit * 0.112f),
        end = Offset(cx + unit * 0.132f, headCenterY - unit * 0.092f),
        strokeWidth = (unit * 0.0075f).coerceAtLeast(2.5f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = palette.cyan,
        start = Offset(cx + unit * 0.096f, headCenterY - unit * 0.098f),
        end = Offset(cx + unit * 0.128f, headCenterY - unit * 0.082f),
        strokeWidth = (unit * 0.0055f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawParticles(
    particles: List<CapriParticle>,
    nowMs: Long,
    palette: CapriPalette,
) {
    for (p in particles) {
        val elapsed = nowMs - p.createdAtMs
        if (elapsed < 0L || elapsed > p.lifetimeMs) continue
        val t = elapsed.toFloat() / p.lifetimeMs.toFloat()
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val px = (p.originNorm.x + p.velocityX * t * 0.35f) * size.width
        val py = (p.originNorm.y + p.velocityY * t * 0.72f) * size.height
        val r = minOf(size.width, size.height) * 0.026f * p.scale

        if (p.isHeart) {
            val heart = Path().apply {
                moveTo(px, py + r * 0.75f)
                cubicTo(px - r * 1.3f, py - r * 0.15f, px - r * 0.7f, py - r * 1.15f, px, py - r * 0.38f)
                cubicTo(px + r * 0.7f, py - r * 1.15f, px + r * 1.3f, py - r * 0.15f, px, py + r * 0.75f)
                close()
            }
            drawPath(heart, color = palette.pink.copy(alpha = alpha))
            drawPath(
                heart,
                color = Color.White.copy(alpha = alpha * 0.55f),
                style = Stroke(width = 1.4f),
            )
        } else {
            val spark = Path().apply {
                moveTo(px, py - r * 0.85f)
                lineTo(px + r * 0.25f, py - r * 0.25f)
                lineTo(px + r * 0.85f, py)
                lineTo(px + r * 0.25f, py + r * 0.25f)
                lineTo(px, py + r * 0.85f)
                lineTo(px - r * 0.25f, py + r * 0.25f)
                lineTo(px - r * 0.85f, py)
                lineTo(px - r * 0.25f, py - r * 0.25f)
                close()
            }
            drawPath(spark, color = palette.cyan.copy(alpha = alpha))
        }
    }
}
