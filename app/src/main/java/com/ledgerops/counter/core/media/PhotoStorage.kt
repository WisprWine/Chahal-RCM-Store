package com.ledgerops.counter.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

class PhotoStorage(private val context: Context) {
    private val photosDir: File by lazy {
        File(context.filesDir, "photos").apply { mkdirs() }
    }

    val cameraCacheDir: File by lazy {
        File(context.cacheDir, "camera").apply { mkdirs() }
    }

    suspend fun copyAssetSeed(assetPath: String, targetName: String): String = withContext(Dispatchers.IO) {
        val outFile = File(photosDir, targetName)
        if (!outFile.exists()) {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        outFile.absolutePath
    }

    fun localFileForRemoteObject(remoteRef: String): File? {
        val rawName = remoteRef.substringAfterLast('/').substringBefore('?').trim()
        val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        if (safeName.isBlank() || safeName == "." || safeName == ".." || safeName.startsWith("..")) {
            return null
        }
        val candidate = File(photosDir, safeName)
        return if (candidate.canonicalPath.startsWith(photosDir.canonicalPath + File.separator)) {
            candidate
        } else {
            null
        }
    }

    fun clearUserPhotos() {
        photosDir.listFiles()?.forEach { file ->
            if (!file.name.startsWith("seed_")) {
                runCatching { file.delete() }
            }
        }
    }

    fun resolveSeedNameIfSeed(localPath: String): String? {
        val name = File(localPath).name
        return when (name) {
            "seed_oil.webp" -> "seed/cooking-oil.webp"
            "seed_tea.webp" -> "seed/assam-tea.webp"
            "seed_atta.webp" -> "seed/chakki-atta.webp"
            "seed_dal.webp" -> "seed/toor-dal.webp"
            "seed_biscuit.webp" -> "seed/jeera-biscuits.webp"
            "seed_bhujia.webp" -> "seed/aloo-bhujia.webp"
            "seed_detergent.webp" -> "seed/detergent-pack.webp"
            "seed_soap.webp" -> "seed/neem-soap.webp"
            else -> null
        }
    }

    suspend fun saveSquareWebpFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        decodeCropAndCompress(source)
    }

    suspend fun saveSquareWebpFromFile(file: File): String = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(file)
        val saved = decodeCropAndCompress(source)
        runCatching { file.delete() }
        saved
    }

    private fun decodeCropAndCompress(source: ImageDecoder.Source): String {
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val minDim = min(info.size.width, info.size.height).coerceAtLeast(1)
            val scale = 720f / minDim.toFloat()
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }

        val size = min(decoded.width, decoded.height)
        val x = ((decoded.width - size) / 2).coerceAtLeast(0)
        val y = ((decoded.height - size) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(decoded, x, y, size, size)
        val finalBitmap = if (size > 640) {
            Bitmap.createScaledBitmap(cropped, 640, 640, true)
        } else {
            cropped
        }

        val outFile = File(photosDir, "img_${UUID.randomUUID()}.webp")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        FileOutputStream(outFile).use { out ->
            finalBitmap.compress(format, 80, out)
        }
        if (finalBitmap !== cropped) finalBitmap.recycle()
        if (cropped !== decoded) cropped.recycle()
        decoded.recycle()
        return outFile.absolutePath
    }
}
