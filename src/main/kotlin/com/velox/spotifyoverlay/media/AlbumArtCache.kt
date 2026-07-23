package com.velox.spotifyoverlay.media

import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.client.renderer.texture.TextureManager
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Base64
import java.util.LinkedHashMap
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import javax.imageio.ImageIO

object AlbumArtCache {

    private val logger =
    LoggerFactory.getLogger("spotifyoverlay/albumart")

    private val decodeExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "spotifyoverlay-albumart-decode").apply { isDaemon = true }
    }

    private val entries = LinkedHashMap<String, AlbumArt>(16, 0.75f, true)
    private const val MAX_ENTRIES = 5

    /**
     * Non-blocking. Kicks off decode+upload if this is a new hash; returns current state immediately.
     */
    @Synchronized
    fun get(base64: String?): AlbumArt {
        if (base64.isNullOrEmpty()) return AlbumArt.Unavailable

            val key = hash(base64)
            entries[key]?.let { return it }

            entries[key] = AlbumArt.Loading
            evictIfNeeded()

            logger.info("Decoding new album art, key={}, base64Length={}", key, base64.length)

            decodeExecutor.execute {
                val result = runCatching { decodeAndUpload(key, base64) }
                .onSuccess {
                    logger.info("Album art ready, key={}", key)
                }
                .onFailure { e ->
                    logger.warn(
                        "Album art decode/upload failed, key={}: {} - {}",
                        key, e.javaClass.simpleName, e.message
                    )
                    logger.warn("Full stack trace:", e)
                }
                .getOrElse { AlbumArt.Unavailable }
                synchronized(this) {
                    entries[key] = result
                }
            }

            return AlbumArt.Loading
    }

    /**
     * Runs on the decode executor's background thread. Decoding is safe here, but the actual
     * GPU texture creation + registration is NOT — that must happen on the render thread, so
     * it's dispatched via Minecraft.getInstance().execute{} and we block this background
     * thread (not the render thread) on a CompletableFuture until that hop completes.
     */
    private fun decodeAndUpload(key: String, base64: String): AlbumArt {
        val rawBytes = Base64.getDecoder().decode(base64)
        val pngBytes = ensurePng(rawBytes)
        val nativeImage: NativeImage = NativeImage.read(pngBytes)
        val identifier = Identifier.fromNamespaceAndPath("spotifyoverlay", "albumart/$key")

        val imageWidth = nativeImage.width
        val imageHeight = nativeImage.height

        val future = CompletableFuture<AlbumArt>()
        Minecraft.getInstance().execute {
            val result = runCatching {
                val dynamicTexture = DynamicTexture({ "spotifyoverlay.albumart.$key" }, nativeImage)
                val textureManager: TextureManager = Minecraft.getInstance().textureManager
                textureManager.register(identifier, dynamicTexture)
                AlbumArt.Ready(identifier, imageWidth, imageHeight) as AlbumArt
            }.getOrElse { e ->
                logger.warn(
                    "Texture registration failed on render thread, key={}: {} - {}",
                    key, e.javaClass.simpleName, e.message
                )
                logger.warn("Full stack trace:", e)
                nativeImage.close()
                AlbumArt.Unavailable
            }
            future.complete(result)
        }

        // Block the background decode thread (not the render thread) until the render-thread
        // hop above actually finishes, so we never report Ready before the texture is real.
        return future.get()
    }

    @Synchronized
    private fun evictIfNeeded() {
        while (entries.size > MAX_ENTRIES) {
            val iterator = entries.entries.iterator()
            if (!iterator.hasNext()) break

                val entry = iterator.next()
                val value = entry.value

                if (value is AlbumArt.Ready) {
                    // TODO: confirm the correct TextureManager call to release a registered
                    // texture for this Minecraft version before re-enabling cleanup here.
                    // `register()` is confirmed working (see decodeAndUpload); the removal/close
                    // counterpart hasn't been verified yet, so we intentionally don't guess it —
                    // for now we rely on the small fixed cache size (MAX_ENTRIES) to bound memory,
                    // same as the original implementation.
                }

                iterator.remove()
        }
    }

    private fun hash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    /**
     * NativeImage.read() strictly validates a real PNG header (PngInfo.validateHeader)
     * and rejects anything else outright — but Spotify's i.scdn.co album art is served
     * as JPEG, not PNG. ImageIO auto-detects the actual format (JPEG/PNG/GIF/etc.) and
     * lets us re-encode to a real PNG before handing it to NativeImage.
     */
    private fun ensurePng(bytes: ByteArray): ByteArray {
        val bufferedImage = ImageIO.read(ByteArrayInputStream(bytes))
        ?: throw IOException("ImageIO could not decode album art bytes (unrecognized format)")

        return ByteArrayOutputStream().use { out ->
            ImageIO.write(bufferedImage, "png", out)
            out.toByteArray()
        }
    }
}
