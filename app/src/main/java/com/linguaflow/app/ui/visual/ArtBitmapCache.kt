package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

/**
 * 120Hz Offscreen Bitmap Cache for LinguaFlow Kids v6.1:
 * - Reads ALL 211 real 2.5D Storybook WebP illustrations EXCLUSIVELY from the single bundled
 *   asset pack `linguaflow_art_25d_v61.zip` (permanently immune to stale loose files in assets/art_25d/).
 * - Copies the 1.8 MB stored pack once to internal storage and uses O(1) ZipFile random-access lookup + LruCache.
 * - Resolves plural/synonym aliases and caches rasterized Vector 2.5D fallbacks for 120Hz scrolling.
 */
object ArtBitmapCache {

    private const val PACK_ASSET = "linguaflow_art_25d_v61.zip"
    private const val LOCAL_PACK_NAME = "art_25d_v61.zip"

    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 10L).toInt().coerceIn(4096, 18432)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var packZip: ZipFile? = null

    private val webpAssets: Set<String> = hashSetOf(
        "angry", "ant", "apple", "astronaut", "autumn", "baby", "backpack", "badminton", "bag", "ball", "balloon", "banana", "bank", "basketball", "bathroom", "bathtub", "beaker", "bear", "bed", "bedroom", "bee", "bench", "bike", "bird", "boat", "book", "boots", "box", "bread", "brother", "bus", "butterfly", "cabbage", "cake", "camera", "campfire", "candle", "car", "carrot", "castle", "cat", "caterpillar", "chair", "chef", "chocolate", "christmas", "cinema", "classroom", "clock", "cloud", "clown", "coconut", "computer", "cooking", "cow", "crab", "crown", "cucumber", "dad", "dinosaur", "doctor", "dog", "dolphin", "dragon", "dress", "drum", "duck", "ear", "earth", "egg", "elephant", "experiment", "eye", "firefighter", "fireworks", "fish", "flashlight", "flower", "football", "forest", "friend", "frog", "garden", "gift", "giraffe", "goat", "goodbye", "grape", "grass", "guitar", "hand", "happy", "hat", "hello", "hen", "hi", "horse", "house", "hug", "ice_cream", "island", "juice", "keyboard", "kitchen", "kite", "ladybug", "lake", "lamp", "lantern", "lemon", "library", "lion", "luggage", "magnet", "mango", "milk", "mom", "monkey", "moon", "mountain", "mouth", "nose", "nurse", "onion", "orange", "painting", "palette", "pan", "park", "parrot", "party", "passport", "pencil", "pharmacy", "phone", "piano", "picnic", "pig", "pilot", "pineapple", "pirate", "pizza", "plane", "planet", "pot", "potato", "prince", "princess", "puddle", "rabbit", "rain", "rainbow", "raincoat", "reading", "robot", "rocket", "sad", "sandcastle", "scared", "screen", "shampoo", "share", "shark", "sheep", "ship", "shirt", "shoes", "singer", "sister", "sleepy", "slide", "snowman", "soap", "socks", "sofa", "sorry", "soup", "spoon", "spring", "star", "strawberry", "summer", "sun", "sunflower", "supermarket", "swimming", "table", "teacher", "team", "television", "tennis", "tent", "tet", "thank_you", "ticket", "tomato", "toothbrush", "towel", "train", "treasure", "tree", "turtle", "umbrella", "violin", "volcano", "volleyball", "water", "watermelon", "whale", "winter", "zebra"
    )

    private val aliases: Map<String, String> = mapOf(
        "grapes" to "grape",
        "present" to "gift",
        "ice cream" to "ice_cream",
        "thank you" to "thank_you",
        "thanks" to "thank_you",
        "bicycle" to "bike",
        "airplane" to "plane",
        "aeroplane" to "plane",
        "tv" to "television",
        "smartphone" to "phone",
        "cellphone" to "phone",
        "device" to "phone",
        "app" to "phone",
        "home" to "house",
        "couch" to "sofa",
        "puppy" to "dog",
        "kitten" to "cat",
        "bunny" to "rabbit",
        "chicken" to "hen",
        "fruit" to "apple",
        "plant" to "tree",
        "together" to "team",
        "brush teeth" to "toothbrush",
        "music" to "piano",
        "song" to "singer",
        "sleep" to "bed",
        "storybook" to "book",
        "novel" to "book",
        "read" to "reading",
        "paint" to "painting",
        "paintbrush" to "palette",
        "color" to "palette",
        "swim" to "swimming",
        "cook" to "cooking",
        "suitcase" to "luggage",
        "boarding pass" to "ticket",
        "soccer" to "football",
        "school" to "classroom",
        "school bag" to "bag",
        "daisy" to "flower",
        "rainy" to "rain",
        "raining" to "rain",
        "world" to "earth",
        "globe" to "earth",
        "watch" to "clock",
        "time" to "clock",
        "chest" to "treasure",
        "gold" to "treasure",
        "king" to "crown",
        "queen" to "crown",
        "beach" to "island",
        "sand" to "sandcastle",
        "volcanoes" to "volcano",
        "boxes" to "box",
        "splash" to "puddle",
        "stove" to "kitchen",
        "recipe" to "cooking",
        "celebrate" to "party",
        "holidays" to "christmas",
        "breakfast" to "bread",
        "cone" to "ice_cream",
        "scoop" to "ice_cream",
        "sprinkles" to "cake",
        "flavor" to "ice_cream"
    )

    @Synchronized
    fun preloadPack(context: Context): ZipFile? {
        packZip?.let { return it }
        return try {
            val appCtx = context.applicationContext
            val outFile = File(appCtx.filesDir, LOCAL_PACK_NAME)
            if (!outFile.exists() || outFile.length() < 500_000L) {
                // Clean up any older pack versions
                appCtx.filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("art_25d_v") && f.name != LOCAL_PACK_NAME) {
                        try { f.delete() } catch (_: Throwable) {}
                    }
                }
                val tmp = File(appCtx.filesDir, "$LOCAL_PACK_NAME.tmp")
                appCtx.assets.open(PACK_ASSET).use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
                if (outFile.exists()) outFile.delete()
                if (!tmp.renameTo(outFile)) {
                    tmp.copyTo(outFile, overwrite = true)
                    tmp.delete()
                }
            }
            val opened = ZipFile(outFile)
            packZip = opened
            opened
        } catch (_: Throwable) { null }
    }

    fun normalizeKey(raw: String): String {
        val cleaned = raw.trim().lowercase().removePrefix("art:").substringBefore(":")
        val direct = cleaned.replace(Regex("[^a-z0-9]+"), "_").trim('_')
        if (direct in webpAssets) return direct
        val mapped = aliases[cleaned] ?: aliases[direct]
        if (mapped != null && mapped in webpAssets) return mapped
        if (direct.endsWith("s") && direct.length > 3) {
            val singular = direct.dropLast(1)
            if (singular in webpAssets) return singular
        }
        return direct
    }

    fun hasWebp(raw: String): Boolean = normalizeKey(raw) in webpAssets

    fun getWebpBitmap(context: Context, rawKey: String): Bitmap? {
        val key = normalizeKey(rawKey)
        if (key !in webpAssets) return null
        val cacheKey = "w:$key"
        cache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        val zf = preloadPack(context) ?: return null
        return try {
            synchronized(zf) {
                val entry = zf.getEntry("$key.webp") ?: return null
                zf.getInputStream(entry).use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) cache.put(cacheKey, bmp)
                    bmp
                }
            }
        } catch (_: Throwable) { null }
    }

    fun getOrRenderVectorBitmap(rawKey: String, pixelSize: Int): Bitmap? {
        val key = rawKey.trim().lowercase().removePrefix("art:").substringBefore(":")
        val bucket = when {
            pixelSize <= 112 -> 112
            pixelSize <= 192 -> 192
            else -> 256
        }
        val cacheKey = "v:$key:$bucket"
        cache.get(cacheKey)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(bucket, bucket, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = bucket / 2f; val cy = bucket / 2f; val sz = bucket * 0.88f
        val drawn = KidsArtRenderer.draw(c, key, cx, cy, sz) || KidsVectorFallbackRenderer.draw(c, key, cx, cy, sz)
        if (!drawn) {
            bmp.recycle()
            return null
        }
        cache.put(cacheKey, bmp)
        return bmp
    }

    fun clear() { cache.evictAll() }
}
