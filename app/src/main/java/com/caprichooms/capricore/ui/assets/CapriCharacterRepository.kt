package com.caprichooms.capricore.ui.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

enum class CharacterPackSource(val label: String) {
    IMPORTED_ZIP("Imported Pack (filesDir)"),
    BUNDLED_ASSETS("Bundled Assets (assets/characters/capri)"),
    BUILTIN_VECTOR_RIG("Built-in Stylized Vector Rig"),
}

data class DiscoveredSpriteEntry(
    val id: String,
    val title: String,
    val relativePath: String,
    val category: String,
    val fromImportedStorage: Boolean,
    val bitmap: ImageBitmap,
)

data class CharacterPackInventory(
    val source: CharacterPackSource,
    val totalImageFiles: Int,
    val manifestFrameCount: Int,
    val sprites: Map<String, DiscoveredSpriteEntry>,
    val statusNote: String,
)

data class PackImportResult(
    val success: Boolean,
    val importedFiles: Int,
    val message: String,
)

/**
 * Hybrid character pack repository for Capri 2D sprites:
 * 1. Scans `filesDir/characters/capri/` first (user-imported `.zip` pack).
 * 2. Falls back to APK `assets/characters/capri/`.
 * 3. Falls back cleanly to the built-in stylized Compose vector rig (never crashes with zero PNGs).
 *
 * Uses memory-safe two-pass [BitmapFactory.Options] downsampling (`inJustDecodeBounds` + power-of-two
 * `inSampleSize`) so desktop 1536x1536 sprites never trigger [OutOfMemoryError] on mobile devices.
 */
object CapriCharacterRepository {
    private const val CAPRI_REL_ROOT = "characters/capri"
    private const val MAX_SPRITE_DIMENSION_PX = 768
    private const val MAX_ZIP_ENTRIES = 400
    private const val MAX_ZIP_ENTRY_BYTES = 12L * 1024L * 1024L

    private val allowedImageExtensions = setOf("webp", "png")
    private val allowedPackExtensions = setOf("webp", "png", "json")

    fun loadInventory(context: Context): CharacterPackInventory {
        val importedDir = File(context.filesDir, CAPRI_REL_ROOT)
        val importedFiles = collectLocalImageFiles(importedDir)
        if (importedFiles.isNotEmpty()) {
            val manifestCount = countManifestEntriesFromFiles(importedDir)
            val loaded = LinkedHashMap<String, DiscoveredSpriteEntry>()
            for (file in importedFiles) {
                val relPath = file.relativeTo(importedDir).path.replace('\\', '/')
                val decoded = decodeSampledBitmap { file.inputStream() } ?: continue
                val id = normalizeSpriteId(relPath)
                loaded.putIfAbsent(
                    id,
                    DiscoveredSpriteEntry(
                        id = id,
                        title = formatTitle(id),
                        relativePath = "$CAPRI_REL_ROOT/$relPath",
                        category = classifyCategory(relPath, id),
                        fromImportedStorage = true,
                        bitmap = decoded,
                    ),
                )
            }
            if (loaded.isNotEmpty()) {
                return CharacterPackInventory(
                    source = CharacterPackSource.IMPORTED_ZIP,
                    totalImageFiles = importedFiles.size,
                    manifestFrameCount = manifestCount,
                    sprites = loaded,
                    statusNote = "Loaded ${loaded.size} downsampled sprites from internal pack storage.",
                )
            }
        }

        val assetManager = context.assets
        val assetPaths = collectAssetPaths(assetManager, CAPRI_REL_ROOT)
        val assetImages = assetPaths.filter { isSupportedImage(it) }
        if (assetImages.isNotEmpty()) {
            val manifestCount = countManifestEntriesFromAssets(assetManager, assetPaths)
            val loaded = LinkedHashMap<String, DiscoveredSpriteEntry>()
            for (assetPath in assetImages) {
                val relPath = assetPath.removePrefix("$CAPRI_REL_ROOT/")
                val decoded = decodeSampledBitmap { assetManager.open(assetPath) } ?: continue
                val id = normalizeSpriteId(relPath)
                loaded.putIfAbsent(
                    id,
                    DiscoveredSpriteEntry(
                        id = id,
                        title = formatTitle(id),
                        relativePath = assetPath,
                        category = classifyCategory(relPath, id),
                        fromImportedStorage = false,
                        bitmap = decoded,
                    ),
                )
            }
            if (loaded.isNotEmpty()) {
                return CharacterPackInventory(
                    source = CharacterPackSource.BUNDLED_ASSETS,
                    totalImageFiles = assetImages.size,
                    manifestFrameCount = manifestCount,
                    sprites = loaded,
                    statusNote = "Loaded ${loaded.size} downsampled sprites from assets/$CAPRI_REL_ROOT.",
                )
            }
        }

        return CharacterPackInventory(
            source = CharacterPackSource.BUILTIN_VECTOR_RIG,
            totalImageFiles = 0,
            manifestFrameCount = 0,
            sprites = emptyMap(),
            statusNote = "No external PNG/WebP pack detected; running built-in 60fps Compose Capri rig.",
        )
    }

    /**
     * Safely imports a `.zip` character pack selected by the user into `filesDir/characters/capri/`.
     * Protects against Zip Slip traversal and skips non-image / non-json metadata entries.
     */
    fun importCharacterPackZip(context: Context, uri: Uri): PackImportResult {
        val targetRoot = File(context.filesDir, CAPRI_REL_ROOT)
        val stagingRoot = File(context.cacheDir, "capri_pack_staging")
        stagingRoot.deleteRecursively()
        stagingRoot.mkdirs()

        val stagingCanonical = stagingRoot.canonicalPath + File.separator
        var importedImages = 0
        var importedJson = 0
        var seenEntries = 0

        val openResult = runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PackImportResult(false, 0, "Could not open selected archive URI.")

            stream.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        seenEntries++
                        if (seenEntries > MAX_ZIP_ENTRIES) {
                            break
                        }
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }

                        val normalizedName = normalizeImportedEntryPath(entry.name)
                        if (normalizedName == null) {
                            zip.closeEntry()
                            continue
                        }

                        val ext = normalizedName.substringAfterLast('.', "").lowercase()
                        if (ext !in allowedPackExtensions) {
                            zip.closeEntry()
                            continue
                        }

                        val outFile = File(stagingRoot, normalizedName)
                        if (!outFile.canonicalPath.startsWith(stagingCanonical)) {
                            zip.closeEntry()
                            return PackImportResult(false, 0, "Rejected unsafe archive entry path.")
                        }

                        outFile.parentFile?.mkdirs()
                        var entryBytes = 0L
                        val buffer = ByteArray(16 * 1024)
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zip.read(buffer)
                                if (read <= 0) break
                                entryBytes += read
                                if (entryBytes > MAX_ZIP_ENTRY_BYTES) {
                                    break
                                }
                                fos.write(buffer, 0, read)
                            }
                        }

                        if (entryBytes > MAX_ZIP_ENTRY_BYTES || entryBytes == 0L) {
                            outFile.delete()
                        } else if (ext in allowedImageExtensions) {
                            importedImages++
                        } else {
                            importedJson++
                        }
                        zip.closeEntry()
                    }
                }
            }
        }

        if (openResult.isFailure) {
            stagingRoot.deleteRecursively()
            return PackImportResult(
                success = false,
                importedFiles = 0,
                message = "Import failed: ${openResult.exceptionOrNull()?.localizedMessage ?: "Invalid ZIP"}",
            )
        }

        if (importedImages == 0) {
            stagingRoot.deleteRecursively()
            return PackImportResult(
                success = false,
                importedFiles = 0,
                message = "No .webp or .png character sprites found inside that ZIP archive.",
            )
        }

        targetRoot.deleteRecursively()
        targetRoot.parentFile?.mkdirs()
        if (!stagingRoot.renameTo(targetRoot)) {
            stagingRoot.copyRecursively(targetRoot, overwrite = true)
            stagingRoot.deleteRecursively()
        }

        return PackImportResult(
            success = true,
            importedFiles = importedImages + importedJson,
            message = "Imported $importedImages sprites" +
                if (importedJson > 0) " and $importedJson manifest files." else ".",
        )
    }

    fun clearImportedPack(context: Context) {
        File(context.filesDir, CAPRI_REL_ROOT).deleteRecursively()
    }

    private fun decodeSampledBitmap(openStream: () -> InputStream): ImageBitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            openStream().use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(
                srcWidth = bounds.outWidth,
                srcHeight = bounds.outHeight,
                maxSize = MAX_SPRITE_DIMENSION_PX,
            )

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            openStream().use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, maxSize: Int): Int {
        var inSampleSize = 1
        var halfWidth = srcWidth / 2
        var halfHeight = srcHeight / 2
        while (halfWidth / inSampleSize >= maxSize || halfHeight / inSampleSize >= maxSize) {
            inSampleSize *= 2
            if (inSampleSize >= 16) break
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun normalizeImportedEntryPath(rawName: String): String? {
        var cleaned = rawName.replace('\\', '/').trimStart('/')
        if (cleaned.isBlank() || cleaned.contains("..") || cleaned.contains("__MACOSX")) return null
        // Strip common archive wrappers so packs extracted from zip root, `characters/capri/`, or `capri/` normalize cleanly
        for (prefix in listOf("characters/capri/", "capri/", "Capri/")) {
            if (cleaned.startsWith(prefix)) {
                cleaned = cleaned.removePrefix(prefix)
                break
            }
        }
        if (cleaned.isBlank() || cleaned.endsWith('/')) return null
        return cleaned
    }

    private fun collectLocalImageFiles(dir: File): List<File> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile && isSupportedImage(it.name) }
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    private fun collectAssetPaths(
        assetManager: android.content.res.AssetManager,
        path: String,
    ): List<String> {
        val children = runCatching { assetManager.list(path)?.toList().orEmpty() }.getOrDefault(emptyList())
        if (children.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        for (child in children) {
            val childPath = "$path/$child"
            val subChildren = runCatching { assetManager.list(childPath)?.toList().orEmpty() }.getOrDefault(emptyList())
            if (subChildren.isNotEmpty()) {
                out += collectAssetPaths(assetManager, childPath)
            } else {
                out += childPath
            }
        }
        return out.sorted()
    }

    private fun countManifestEntriesFromFiles(dir: File): Int {
        val jsonFiles = dir.walkTopDown().filter { it.isFile && it.extension.equals("json", ignoreCase = true) }.toList()
        var total = 0
        for (file in jsonFiles) {
            total += parseManifestFrameCount(runCatching { file.readText() }.getOrNull())
        }
        return total
    }

    private fun countManifestEntriesFromAssets(
        assetManager: android.content.res.AssetManager,
        assetPaths: List<String>,
    ): Int {
        var total = 0
        for (path in assetPaths.filter { it.endsWith(".json", ignoreCase = true) }) {
            val text = runCatching {
                assetManager.open(path).bufferedReader().use { it.readText() }
            }.getOrNull()
            total += parseManifestFrameCount(text)
        }
        return total
    }

    private fun parseManifestFrameCount(rawJson: String?): Int {
        if (rawJson.isNullOrBlank()) return 0
        return runCatching {
            val obj = JSONObject(rawJson)
            val frames = obj.optJSONObject("frames")?.length() ?: obj.optJSONArray("frames")?.length() ?: 0
            val poses = obj.optJSONObject("poses")?.length() ?: obj.optJSONArray("poses")?.length() ?: 0
            frames + poses
        }.getOrDefault(0)
    }

    private fun isSupportedImage(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in allowedImageExtensions
    }

    private fun normalizeSpriteId(relativePath: String): String {
        val fileName = relativePath.substringAfterLast('/').substringBeforeLast('.')
        return fileName
            .removePrefix("capri-")
            .removePrefix("capri_")
            .lowercase()
    }

    private fun formatTitle(id: String): String {
        return id.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { id }
    }

    private fun classifyCategory(relativePath: String, id: String): String {
        return when {
            relativePath.contains("pose", ignoreCase = true) || id.startsWith("pose") -> "Pose"
            id.contains("blink") || id.contains("mouth") || id.contains("look") || id.contains("wink") -> "Rig Layer"
            else -> "Expression"
        }
    }
}
