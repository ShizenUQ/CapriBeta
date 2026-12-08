package com.caprichooms.capricore.ui.avatar

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.caprichooms.capricore.ui.assets.CharacterPackInventory
import com.caprichooms.capricore.ui.assets.DiscoveredSpriteEntry
import kotlin.random.Random

enum class CapriExpression(
    val id: String,
    val title: String,
    val spriteAliases: List<String>,
) {
    NEUTRAL("neutral", "Neutral", listOf("neutral", "standing", "default")),
    HAPPY("happy", "Happy", listOf("happy", "idle-excited", "excited", "grin")),
    THINKING("thinking", "Thinking", listOf("thinking", "focused", "idle-look_up")),
    SURPRISED("surprised", "Surprised", listOf("surprised", "surprise", "idle-surprised_closed")),
    ANNOYED("annoyed", "Annoyed", listOf("annoyed", "frown", "skeptical")),
    AFFECTIONATE("affectionate", "Affectionate", listOf("idle-laughing", "affectionate", "flirty", "laugh")),
}

enum class CapriPreviewAnimation(
    val id: String,
    val title: String,
    val subtitle: String,
    val expression: CapriExpression,
) {
    IDLE("idle", "Idle", "Breathing sway & randomized blink", CapriExpression.NEUTRAL),
    SPEAKING("speaking", "Speaking", "Audio-driven lip sync loop", CapriExpression.HAPPY),
    THINKING("thinking", "Thinking", "Upward gaze & focused brow", CapriExpression.THINKING),
    HAPPY("happy", "Happy", "Crescent eyes & bright smile", CapriExpression.HAPPY),
    SURPRISED("surprised", "Surprised", "Widened iris & round mouth", CapriExpression.SURPRISED),
    ANNOYED("annoyed", "Annoyed", "Furrowed brow & frown", CapriExpression.ANNOYED),
    AFFECTIONATE("affectionate", "Affectionate", "Warm laugh & soft blush", CapriExpression.AFFECTIONATE),
    HEADPAT("headpat", "Headpat", "Affectionate bounce & heart burst", CapriExpression.AFFECTIONATE),
    BLINK("blink", "Blink", "Layered 1.71s eyelid cycle", CapriExpression.NEUTRAL),
}

enum class CapriTouchRegion {
    HEAD,
    BODY,
}

data class CapriParticle(
    val id: Long,
    val originNorm: Offset,
    val velocityX: Float,
    val velocityY: Float,
    val isHeart: Boolean,
    val scale: Float,
    val createdAtMs: Long,
    val lifetimeMs: Long,
)

@Stable
class CapriRigController {
    var autoMode by mutableStateOf(true)
        private set

    var lockedAnimation by mutableStateOf(CapriPreviewAnimation.IDLE)
        private set

    var lockedExpression by mutableStateOf(CapriExpression.NEUTRAL)
        private set

    var lockedSpriteId by mutableStateOf<String?>(null)
        private set

    var reactionExpression by mutableStateOf<CapriExpression?>(null)
        private set

    var reactionExpiresAtMs by mutableLongStateOf(0L)
        private set

    var lastReactionLabel by mutableStateOf("IDLE")
        private set

    var forcedBlinkTriggerMs by mutableLongStateOf(0L)
        private set

    var bounceTriggerMs by mutableLongStateOf(0L)
        private set

    var bounceStrength by mutableFloatStateOf(0f)
        private set

    private var bodyTapStreak = 0
    private var lastTapMs = 0L
    private var nextParticleId = 1L

    val particles = mutableStateListOf<CapriParticle>()

    fun setAutoModeEnabled(enabled: Boolean) {
        autoMode = enabled
        if (enabled) {
            lockedSpriteId = null
            lastReactionLabel = "AUTO MODE"
        } else {
            lastReactionLabel = "LOCKED: ${lockedAnimation.title.uppercase()}"
        }
    }

    fun selectAnimationPreview(
        animation: CapriPreviewAnimation,
        lockPose: Boolean,
        onRequestTestLipSync: () -> Unit,
    ) {
        lockedAnimation = animation
        lockedExpression = animation.expression
        lockedSpriteId = null
        autoMode = !lockPose
        lastReactionLabel = if (lockPose) "LOCKED: ${animation.title.uppercase()}" else "PREVIEW: ${animation.title.uppercase()}"

        val now = System.currentTimeMillis()
        when (animation) {
            CapriPreviewAnimation.BLINK -> {
                forcedBlinkTriggerMs = now
            }

            CapriPreviewAnimation.HEADPAT -> {
                triggerReaction(
                    expression = CapriExpression.AFFECTIONATE,
                    durationMs = 1550L,
                    label = "HEADPAT",
                    originNorm = Offset(0.50f, 0.22f),
                    heartBurst = true,
                    bounce = 1.0f,
                )
            }

            CapriPreviewAnimation.SPEAKING -> {
                onRequestTestLipSync()
            }

            else -> {
                triggerReaction(
                    expression = animation.expression,
                    durationMs = if (lockPose) 0L else 1800L,
                    label = animation.title.uppercase(),
                    originNorm = Offset(0.50f, 0.34f),
                    heartBurst = false,
                    bounce = 0.4f,
                )
            }
        }
    }

    fun selectExpressionPreview(expression: CapriExpression, lockPose: Boolean) {
        lockedExpression = expression
        lockedAnimation = when (expression) {
            CapriExpression.NEUTRAL -> CapriPreviewAnimation.IDLE
            CapriExpression.HAPPY -> CapriPreviewAnimation.HAPPY
            CapriExpression.THINKING -> CapriPreviewAnimation.THINKING
            CapriExpression.SURPRISED -> CapriPreviewAnimation.SURPRISED
            CapriExpression.ANNOYED -> CapriPreviewAnimation.ANNOYED
            CapriExpression.AFFECTIONATE -> CapriPreviewAnimation.AFFECTIONATE
        }
        lockedSpriteId = null
        autoMode = !lockPose
        lastReactionLabel = if (lockPose) "LOCKED: ${expression.title.uppercase()}" else expression.title.uppercase()

        if (!lockPose) {
            triggerReaction(
                expression = expression,
                durationMs = 1800L,
                label = expression.title.uppercase(),
                originNorm = Offset(0.50f, 0.32f),
                heartBurst = expression == CapriExpression.AFFECTIONATE,
                bounce = 0.45f,
            )
        }
    }

    fun selectImportedSprite(entry: DiscoveredSpriteEntry, lockPose: Boolean) {
        lockedSpriteId = entry.id
        autoMode = !lockPose
        lastReactionLabel = "SPRITE: ${entry.title.uppercase()}"
        bounceTriggerMs = System.currentTimeMillis()
        bounceStrength = 0.55f
    }

    fun onTouchRegion(region: CapriTouchRegion, tapNorm: Offset) {
        val now = System.currentTimeMillis()
        if (now - lastTapMs > 3000L) {
            bodyTapStreak = 0
        }
        lastTapMs = now

        when (region) {
            CapriTouchRegion.HEAD -> {
                bodyTapStreak = 0
                triggerReaction(
                    expression = CapriExpression.AFFECTIONATE,
                    durationMs = 1450L,
                    label = "HEADPAT ♥",
                    originNorm = tapNorm,
                    heartBurst = true,
                    bounce = 1.0f,
                )
            }

            CapriTouchRegion.BODY -> {
                bodyTapStreak++
                val (expr, label) = when {
                    bodyTapStreak >= 3 -> CapriExpression.ANNOYED to "ANNOYED"
                    bodyTapStreak == 2 -> CapriExpression.SURPRISED to "SURPRISED"
                    else -> CapriExpression.HAPPY to "CURIOUS"
                }
                triggerReaction(
                    expression = expr,
                    durationMs = if (bodyTapStreak >= 3) 1400L else 950L,
                    label = label,
                    originNorm = tapNorm,
                    heartBurst = false,
                    bounce = 0.72f,
                )
            }
        }
    }

    fun tickPrune(nowMs: Long) {
        if (reactionExpression != null && reactionExpiresAtMs > 0L && nowMs >= reactionExpiresAtMs) {
            reactionExpression = null
            reactionExpiresAtMs = 0L
            lastReactionLabel = if (autoMode) "IDLE" else "LOCKED: ${lockedExpression.title.uppercase()}"
        }
        particles.removeAll { nowMs - it.createdAtMs > it.lifetimeMs }
    }

    fun activeExpression(nowMs: Long, isSpeaking: Boolean): CapriExpression {
        val activeReaction = reactionExpression?.takeIf { reactionExpiresAtMs == 0L || nowMs < reactionExpiresAtMs }
        if (activeReaction != null) return activeReaction
        if (!autoMode) return lockedExpression
        return if (isSpeaking) CapriExpression.HAPPY else CapriExpression.NEUTRAL
    }

    fun resolveActiveSprite(
        inventory: CharacterPackInventory,
        expression: CapriExpression,
        isBlinking: Boolean,
        mouthShapeId: String?,
    ): DiscoveredSpriteEntry? {
        if (inventory.sprites.isEmpty()) return null

        lockedSpriteId?.let { id ->
            inventory.sprites[id]?.let { return it }
        }

        if (mouthShapeId != null) {
            val speechKey = "idle-mouth_$mouthShapeId"
            inventory.sprites[speechKey]?.let { return it }
        }

        if (isBlinking && expression == CapriExpression.NEUTRAL) {
            inventory.sprites["idle-blink_closed"]?.let { return it }
        }

        for (alias in expression.spriteAliases) {
            inventory.sprites[alias]?.let { return it }
        }

        return inventory.sprites["neutral"] ?: inventory.sprites.values.firstOrNull()
    }

    private fun triggerReaction(
        expression: CapriExpression,
        durationMs: Long,
        label: String,
        originNorm: Offset,
        heartBurst: Boolean,
        bounce: Float,
    ) {
        val now = System.currentTimeMillis()
        reactionExpression = expression
        reactionExpiresAtMs = if (durationMs > 0L) now + durationMs else 0L
        lastReactionLabel = label
        bounceTriggerMs = now
        bounceStrength = bounce

        val count = if (heartBurst) 5 else 4
        for (i in 0 until count) {
            val angleSpread = (i - (count - 1) / 2f) * 0.24f + (Random.nextFloat() - 0.5f) * 0.14f
            particles.add(
                CapriParticle(
                    id = nextParticleId++,
                    originNorm = Offset(
                        x = originNorm.x.coerceIn(0.18f, 0.82f),
                        y = originNorm.y.coerceIn(0.12f, 0.78f),
                    ),
                    velocityX = angleSpread,
                    velocityY = -(0.22f + Random.nextFloat() * 0.16f),
                    isHeart = heartBurst && i % 2 == 0,
                    scale = 0.85f + Random.nextFloat() * 0.45f,
                    createdAtMs = now + i * 35L,
                    lifetimeMs = if (heartBurst) 1250L else 820L,
                ),
            )
        }
    }
}
