package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache

/**
 * 120Hz Offscreen Bitmap Cache for LinguaFlow Kids v5.0:
 * - Decodes real 2.5D Storybook WebP illustrations from assets/art_25d/ once and caches them in LruCache.
 * - Resolves plural/synonym aliases (e.g. grapes -> grape, present -> gift, ice cream -> ice_cream).
 * - Also caches rasterized Vector 2.5D fallback bitmaps so onDraw() performs ZERO heavy path allocations!
 */
object ArtBitmapCache {

    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 10L).toInt().coerceIn(4096, 18432)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val webpAssets: Set<String> = hashSetOf(
        "angry", "ant", "apple", "astronaut", "autumn", "baby", "backpack", "badminton", "bag", "ball", "balloon", "banana", "bank", "basketball", "bathroom", "bathtub", "bear", "bed", "bedroom", "bee", "bench", "bike", "bird", "boat", "book", "boots", "bread", "brother", "bus", "butterfly", "cabbage", "cake", "camera", "campfire", "candle", "car", "carrot", "castle", "cat", "caterpillar", "chair", "chef", "chocolate", "christmas", "cinema", "classroom", "cloud", "coconut", "computer", "cooking", "cow", "crab", "cucumber", "dad", "dinosaur", "doctor", "dog", "dolphin", "dragon", "dress", "drum", "duck", "ear", "egg", "elephant", "experiment", "eye", "firefighter", "fireworks", "fish", "flashlight", "flower", "football", "forest", "friend", "frog", "garden", "gift", "giraffe", "goat", "goodbye", "grape", "grass", "guitar", "hand", "happy", "hat", "hello", "hen", "hi", "horse", "house", "hug", "ice_cream", "juice", "keyboard", "kitchen", "kite", "ladybug", "lake", "lantern", "lemon", "library", "lion", "luggage", "magnet", "mango", "milk", "mom", "monkey", "moon", "mountain", "mouth", "nose", "nurse", "onion", "orange", "painting", "pan", "party", "passport", "pencil", "pharmacy", "phone", "piano", "picnic", "pig", "pilot", "pineapple", "pirate", "pizza", "plane", "pot", "potato", "prince", "princess", "puddle", "rabbit", "rainbow", "raincoat", "reading", "robot", "rocket", "sad", "scared", "screen", "shampoo", "share", "shark", "sheep", "ship", "shirt", "shoes", "singer", "sister", "sleepy", "slide", "snowman", "soap", "socks", "sofa", "sorry", "soup", "spoon", "spring", "star", "strawberry", "summer", "sun", "sunflower", "supermarket", "swimming", "table", "teacher", "team", "television", "tennis", "tent", "tet", "thank_you", "ticket", "tomato", "toothbrush", "towel", "train", "tree", "turtle", "umbrella", "violin", "volleyball", "water", "watermelon", "whale", "winter", "zebra"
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
        "bedroom" to "bedroom",
        "storybook" to "book",
        "novel" to "book",
        "read" to "reading",
        "paint" to "painting",
        "swim" to "swimming",
        "cook" to "cooking",
        "luggage" to "luggage",
        "suitcase" to "luggage",
        "boarding pass" to "ticket",
        "soccer" to "football",
        "school" to "classroom",
        "school bag" to "bag",
        "daisy" to "flower",
        "stars" to "star",
        "clouds" to "cloud",
        "trees" to "tree",
        "flowers" to "flower",
        "friends" to "friend",
        "balloons" to "balloon",
        "apples" to "apple",
        "bananas" to "banana",
        "oranges" to "orange",
        "carrots" to "carrot",
        "tomatoes" to "tomato",
        "potatoes" to "potato",
        "eggs" to "egg",
        "cats" to "cat",
        "dogs" to "dog",
        "birds" to "bird",
        "ducks" to "duck",
        "cows" to "cow",
        "pigs" to "pig",
        "lions" to "lion",
        "frogs" to "frog",
        "bees" to "bee",
        "ants" to "ant",
        "cars" to "car",
        "buses" to "bus",
        "books" to "book",
        "pencils" to "pencil",
        "cakes" to "cake",
        "candles" to "candle",
        "gifts" to "gift",
        "presents" to "gift",
        "hats" to "hat",
        "shirts" to "shirt",
        "dresses" to "dress",
        "tables" to "table",
        "chairs" to "chair",
        "beds" to "bed",
        "houses" to "house",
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
        return try {
            context.assets.open("art_25d/$key.webp").use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) cache.put(cacheKey, bmp)
                bmp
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
