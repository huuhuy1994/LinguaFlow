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
 * 120Hz Offscreen Bitmap Cache for LinguaFlow Kids v9.0:
 * - Reads ALL 546 real 2.5D/3D Storybook WebP illustrations EXCLUSIVELY from `linguaflow_art_25d_v71.zip`.
 * - Single-file ZIP_STORED pack guarantees O(1) random access + LruCache and zero stale/missing files.
 */
object ArtBitmapCache {

    private const val PACK_ASSET = "linguaflow_art_25d_v90.zip"
    private const val LOCAL_PACK_NAME = "art_25d_v90.zip"

    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(10240, 32768)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var packZip: ZipFile? = null

    private val webpAssets: Set<String> = hashSetOf(
        "acid", "acrobat", "afternoon", "age", "air", "alarm_clock", "algorithm", "ambulance", "ancient", "angry", "ant", "applause", "apple", "arm", "artist", "astronaut", "athlete", "audience", "aunt", "author", "autumn", "baby", "back", "backpack", "badminton", "bag", "baker", "ball", "balloon", "banana", "bandage", "banh_chung", "bank", "barber", "basket", "basketball", "bathroom", "bathtub", "beaker", "bear", "bed", "bedroom", "bedtime", "bee", "bench", "bg_certificate_frame", "bg_home_sky", "bg_pet_garden", "bg_scene_castle", "bg_scene_farm", "bg_scene_ocean", "bg_scene_space", "bg_theater_stage", "bg_topic_map", "big", "bike", "bill", "bird", "blocks", "boat", "book", "boots", "borrow", "bouquet", "box", "boy", "bread", "bridge", "brother", "bubble", "builder", "bus", "bus_stop", "butterfly", "cabbage", "cake", "calendar", "camera", "campfire", "candle", "canvas", "cape", "car", "carriage", "carrot", "cart", "cash", "castle", "cat", "caterpillar", "chair", "character", "charity", "cheap", "checkmate", "cheek", "chef", "chess", "chess_board", "chin", "chocolate", "christmas", "cinema", "circuit", "clap", "classroom", "clean", "climb", "clock", "cloud", "cloudy", "clown", "coconut", "code", "cold", "competition", "computer", "cooking", "costume", "country", "cousin", "cow", "crab", "crayon", "crosswalk", "crown", "crystal_ball", "cucumber", "cup", "dad", "dance", "dancer", "debug", "deliver", "dentist", "dinosaur", "dirty", "discount", "discover", "doctor", "dog", "doll", "dolphin", "donate", "dragon", "dragonfly", "dream", "dress", "drink", "driver", "drought", "drum", "duck", "ear", "earth", "earthquake", "easter_eggs", "eat_breakfast", "egg", "elbow", "electricity", "elephant", "elevator", "elf", "ending", "energy", "eraser", "evening", "exercise", "exhibition", "expensive", "experiment", "eye", "eyebrow", "face", "fairy", "fan", "farmer", "fast", "festival", "finger", "fire", "fire_truck", "firefighter", "fireworks", "first_aid", "fish", "flashlight", "flat_tire", "flight", "flood", "flower", "fly", "foot", "football", "footprint", "forest", "fossil", "fountain", "fox", "friend", "frog", "frog_prince", "future", "garden", "gardener", "gas_station", "giant", "gift", "giraffe", "glasses", "glue", "go_to_school", "goat", "goodbye", "grandma", "grandpa", "grape", "grass", "gravity", "greenhouse", "grow", "guitar", "hair", "haircut", "hand", "happy", "hat", "head", "healthy", "hear", "helicopter", "hello", "helmet", "help", "hen", "hero", "hi", "hide_and_seek", "hobby", "hopscotch", "horse", "hot", "hourglass", "house", "hug", "hurricane", "ice_cream", "ice_pack", "igloo", "invention", "island", "jacket", "jam", "jellyfish", "journalist", "juggler", "juice", "jump", "jump_rope", "kangaroo", "key", "keyboard", "kick", "kindness", "king", "kitchen", "kite", "knee", "knight", "koala", "ladybug", "lake", "lamp", "landmark", "lantern", "leaf", "leg", "lemon", "librarian", "library", "lion", "lion_dance", "luggage", "machine", "magic_carpet", "magic_wand", "magician", "magnet", "mango", "map", "mask", "mechanic", "medicine", "menu", "mermaid", "message", "microphone", "midnight", "milk", "mix", "mixture", "mom", "monkey", "monument", "moon", "mooncake", "morning", "motor", "mountain", "mouth", "mummy", "nail", "name", "neck", "net", "night", "noodles", "noon", "nose", "nurse", "octopus", "olympics", "onion", "opponent", "orange", "owl", "package", "painter", "painting", "palette", "pan", "panda", "pants", "parade", "park", "parrot", "party", "party_hat", "passport", "pencil", "penguin", "pharaoh", "pharmacy", "phone", "phone_call", "photographer", "piano", "picnic", "pig", "pilot", "pineapple", "pirate", "pizza", "plane", "planet", "platform", "police", "postman", "pot", "potato", "potion", "power", "price", "prince", "princess", "program", "puddle", "pumpkin_lantern", "puzzle", "pyramid", "queen", "question", "quiet", "rabbit", "race", "rain", "rainbow", "raincoat", "reaction", "reading", "receipt", "receptionist", "record", "recover", "recycle", "reindeer", "rescue", "reservation", "return", "rhythm", "roar", "robot", "robot_3d_happy", "robot_3d_listening", "robot_3d_singing", "robot_3d_sleepy", "robot_3d_star", "robot_3d_tickle", "rocket", "ruler", "run", "sad", "sandcastle", "santa", "save", "scared", "scarf", "scientist", "scissors", "scooter", "screen", "sculpture", "season", "seatbelt", "see", "seed", "sensor", "shampoo", "share", "shark", "sheep", "shelf", "shell", "ship", "shirt", "shoes", "shoulder", "sick", "sidewalk", "singer", "sister", "sit", "skirt", "sleep_bed", "sleepy", "slide", "slow", "small", "smell", "smile", "snowman", "snowy", "soap", "socks", "sofa", "soil", "solar_panel", "sorry", "soup", "souvenir", "speech", "spoon", "spring", "stamp", "stand", "star", "starfish", "statue", "strawberry", "stretch", "submarine", "subway", "summer", "sun", "sunflower", "sunny", "supermarket", "swimming", "swimsuit", "table", "tag", "tail", "tailor", "taste", "taxi", "teacher", "team", "television", "tennis", "tent", "tet", "thank_you", "ticket", "tiger", "tightrope", "timetable", "toe", "tomato", "tongue", "tooth", "toothbrush", "torch", "touch", "tow_truck", "towel", "tower", "tractor", "tradition", "traffic_cone", "traffic_light", "train", "trash", "treadmill", "treasure", "treasure_map", "tree", "trumpet", "tsunami", "tummy", "tune", "tunnel", "turtle", "umbrella", "uncle", "under", "unicorn", "vet", "violin", "volcano", "volleyball", "volunteer", "waiter", "wake_up", "walk", "wash_hands", "water", "watermelon", "wave", "weigh", "whale", "wheel", "wind_turbine", "windy", "winter", "witch", "wizard", "wonder", "workout", "wound", "write", "x_ray", "yes", "yogurt", "zebra", "zipper"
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
        "home" to "house",
        "couch" to "sofa",
        "puppy" to "dog",
        "kitten" to "cat",
        "bunny" to "rabbit",
        "chicken" to "hen",
        "fruit" to "apple",
        "plant" to "grow",
        "brush teeth" to "toothbrush",
        "music" to "piano",
        "song" to "singer",
        "sleep" to "sleep_bed",
        "storybook" to "book",
        "novel" to "book",
        "read" to "reading",
        "paint" to "painting",
        "paintbrush" to "painting",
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
        "beach" to "island",
        "sand" to "sandcastle",
        "volcanoes" to "volcano",
        "boxes" to "box",
        "splash" to "puddle",
        "stove" to "kitchen",
        "recipe" to "menu",
        "celebrate" to "party",
        "holidays" to "christmas",
        "breakfast" to "eat_breakfast",
        "police officer" to "police",
        "school bus" to "bus",
        "teddy bear" to "bear",
        "birthday cake" to "cake",
        "lucky money" to "tet",
        "christmas tree" to "christmas",
        "teeth" to "tooth",
        "feet" to "foot",
        "grandfather" to "grandpa",
        "grandmother" to "grandma",
        "motorbike" to "scooter",
        "metro" to "subway",
        "stomach" to "tummy",
        "belly" to "tummy",
        "clean energy" to "energy",
        "board" to "chess_board",
        "x-ray" to "x_ray",
        "xylophone" to "rhythm",
        "pen" to "pencil",
        "insect" to "butterfly",
        "uniform" to "shirt",
        "vegetables" to "carrot",
        "yard" to "garden",
        "zoo" to "lion"
    )

    @Synchronized
    fun preloadPack(context: Context): ZipFile? {
        packZip?.let { return it }
        return try {
            val appCtx = context.applicationContext
            val outFile = File(appCtx.filesDir, LOCAL_PACK_NAME)
            if (!outFile.exists() || outFile.length() < 1_000_000L) {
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
        val cleaned = raw.trim().lowercase().removePrefix("art:").removePrefix("weather:").substringBefore(":")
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

    /** Loads a full-screen 2.5D storybook scenic backdrop (bg_home_sky, bg_pet_garden, bg_theater_stage, etc.). */
    fun getScenicBitmap(context: Context, key: String): Bitmap? = getWebpBitmap(context, key)

    /** Loads one of the 6 glossy 3D porcelain Robot Lingua poses (`robot_3d_happy`, `robot_3d_singing`, etc.). */
    fun getRobot3dBitmap(context: Context, poseKey: String): Bitmap? = getWebpBitmap(context, poseKey)

    fun clear() { cache.evictAll() }
}
