package com.caprichooms.capricore.ui.assets

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class CapriSpriteStatus(
    val importedSpriteCount: Int,
    val activeAssetPath: String?,
    val usingFallback: Boolean,
)

data class LoadedCapriSprite(
    val bitmap: ImageBitmap?,
    val status: CapriSpriteStatus,
)

/**
 * Checks `assets/characters/capri/sprites/v1/` (packaged from `assets/characters/capri/`).
 * When the user has not run `scripts/import-capri-assets.sh`, cleanly reports fallback mode
 * so MainCompanionScreen renders the lightweight bundled `R.drawable.capri_fallback` sprite.
 */
object CapriSpriteLoader {
    private const val SPRITE_V1_DIR = "characters/capri/sprites/v1"
    private val preferredCandidates = listOf(
        "$SPRITE_V1_DIR/capri-neutral.png",
        "$SPRITE_V1_DIR/capri-neutral.webp",
        "$SPRITE_V1_DIR/neutral.png",
    )

    fun loadNeutralSprite(context: Context): LoadedCapriSprite {
        val assetManager = context.assets
        val v1Files = runCatching { assetManager.list(SPRITE_V1_DIR)?.toList().orEmpty() }
            .getOrDefault(emptyList())
        val imageFiles = v1Files.filter {
            it.endsWith(".png", ignoreCase = true) || it.endsWith(".webp", ignoreCase = true)
        }

        val chosenPath = preferredCandidates.firstOrNull { candidate ->
            val fileName = candidate.substringAfterLast('/')
            imageFiles.contains(fileName)
        } ?: imageFiles.firstOrNull()?.let { "$SPRITE_V1_DIR/$it" }

        if (chosenPath == null) {
            return LoadedCapriSprite(
                bitmap = null,
                status = CapriSpriteStatus(
                    importedSpriteCount = 0,
                    activeAssetPath = null,
                    usingFallback = true,
                ),
            )
        }

        val decoded = runCatching {
            assetManager.open(chosenPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()

        return if (decoded != null) {
            LoadedCapriSprite(
                bitmap = decoded,
                status = CapriSpriteStatus(
                    importedSpriteCount = imageFiles.size,
                    activeAssetPath = chosenPath,
                    usingFallback = false,
                ),
            )
        } else {
            LoadedCapriSprite(
                bitmap = null,
                status = CapriSpriteStatus(
                    importedSpriteCount = imageFiles.size,
                    activeAssetPath = null,
                    usingFallback = true,
                ),
            )
        }
    }
}
