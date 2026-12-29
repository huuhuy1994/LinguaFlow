package com.linguaflow.app.core.data

import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem

/** Từ vựng kèm tranh tốt nhất đang có. Mọi nơi đọc từ vựng đều gọi hàm này. */
fun VocabItem.illustrated(): VocabItem {
    val best = PictureNames.bestSpec(en, visualSpec)
    return if (best == visualSpec) this else copy(visualSpec = best, visualType = VisualType.DIRECT)
}

/**
 * Danh sách tranh thật có trong gói tranh. Để riêng ở đây, không dùng lớp Android,
 * để phần ra đề biết từ nào có tranh mà hỏi "đây là gì", và để kiểm thử được.
 */
object PictureNames {

    private val paintings: Set<String> = hashSetOf(
        "acid", "acrobat", "afternoon", "age", "air", "alarm_clock", "algorithm", "ambulance", "ancient", "angry", "ant", "applause", "apple", "arm",
        "artist", "astronaut", "athlete", "audience", "aunt", "author", "autumn", "baby", "back", "backpack", "badminton", "bag", "baker", "ball",
        "balloon", "banana", "bandage", "banh_chung", "bank", "barber", "basket", "basketball", "bathroom", "bathtub", "beaker", "bear", "bed",
        "bedroom", "bedtime", "bee", "bench", "bg_certificate_frame", "bg_home_sky", "bg_pet_garden", "bg_scene_castle", "bg_scene_farm",
        "bg_scene_ocean", "bg_scene_space", "bg_theater_stage", "bg_topic_map", "big", "bike", "bill", "bird", "blocks", "boat", "book", "boots",
        "borrow", "bouquet", "box", "boy", "bread", "bridge", "brother", "bubble", "builder", "bus", "bus_stop", "butterfly", "cabbage", "cake",
        "calendar", "camera", "campfire", "candle", "canvas", "cape", "car", "carriage", "carrot", "cart", "cash", "castle", "cat", "caterpillar",
        "chair", "character", "charity", "cheap", "checkmate", "cheek", "chef", "chess", "chess_board", "chin", "chocolate", "christmas", "cinema",
        "circuit", "clap", "classroom", "clean", "climb", "clock", "cloud", "cloudy", "clown", "coconut", "code", "cold", "competition", "computer",
        "cooking", "costume", "country", "cousin", "cow", "crab", "crayon", "crosswalk", "crown", "crystal_ball", "cucumber", "cup", "dad", "dance",
        "dancer", "debug", "deliver", "dentist", "dinosaur", "dirty", "discount", "discover", "doctor", "dog", "doll", "dolphin", "donate", "dragon",
        "dragonfly", "dream", "dress", "drink", "driver", "drought", "drum", "duck", "ear", "earth", "earthquake", "easter_eggs", "eat_breakfast",
        "egg", "elbow", "electricity", "elephant", "elevator", "elf", "ending", "energy", "eraser", "evening", "exercise", "exhibition", "expensive",
        "experiment", "eye", "eyebrow", "face", "fairy", "fan", "farmer", "fast", "festival", "finger", "fire", "fire_truck", "firefighter",
        "fireworks", "first_aid", "fish", "flashlight", "flat_tire", "flight", "flood", "flower", "fly", "foot", "football", "footprint", "forest",
        "fossil", "fountain", "fox", "friend", "frog", "frog_prince", "future", "garden", "gardener", "gas_station", "giant", "gift", "giraffe",
        "glasses", "glue", "go_to_school", "goat", "goodbye", "grandma", "grandpa", "grape", "grass", "gravity", "greenhouse", "grow", "guitar",
        "hair", "haircut", "hand", "happy", "hat", "head", "healthy", "hear", "helicopter", "hello", "helmet", "help", "hen", "hero", "hi",
        "hide_and_seek", "hobby", "hopscotch", "horse", "hot", "hourglass", "house", "hug", "hurricane", "ice_cream", "ice_pack", "igloo",
        "invention", "island", "jacket", "jam", "jellyfish", "journalist", "juggler", "juice", "jump", "jump_rope", "kangaroo", "key", "keyboard",
        "kick", "kindness", "king", "kitchen", "kite", "knee", "knight", "koala", "ladybug", "lake", "lamp", "landmark", "lantern", "leaf", "leg",
        "lemon", "librarian", "library", "lion", "lion_dance", "luggage", "machine", "magic_carpet", "magic_wand", "magician", "magnet", "mango",
        "map", "mask", "mechanic", "medicine", "menu", "mermaid", "message", "microphone", "midnight", "milk", "mix", "mixture", "mom", "monkey",
        "monument", "moon", "mooncake", "morning", "motor", "mountain", "mouth", "mummy", "nail", "name", "neck", "net", "night", "noodles", "noon",
        "nose", "nurse", "octopus", "olympics", "onion", "opponent", "orange", "owl", "package", "painter", "painting", "palette", "pan", "panda",
        "pants", "parade", "park", "parrot", "party", "party_hat", "passport", "pencil", "penguin", "pharaoh", "pharmacy", "phone", "phone_call",
        "photographer", "piano", "picnic", "pig", "pilot", "pineapple", "pirate", "pizza", "plane", "planet", "platform", "police", "postman", "pot",
        "potato", "potion", "power", "price", "prince", "princess", "program", "puddle", "pumpkin_lantern", "puzzle", "pyramid", "queen", "question",
        "quiet", "rabbit", "race", "rain", "rainbow", "raincoat", "reaction", "reading", "receipt", "receptionist", "record", "recover", "recycle",
        "reindeer", "rescue", "reservation", "return", "rhythm", "roar", "robot", "robot_3d_happy", "robot_3d_listening", "robot_3d_singing",
        "robot_3d_sleepy", "robot_3d_star", "robot_3d_tickle", "rocket", "ruler", "run", "sad", "sandcastle", "santa", "save", "scared", "scarf",
        "scientist", "scissors", "scooter", "screen", "sculpture", "season", "seatbelt", "see", "seed", "sensor", "shampoo", "share", "shark",
        "sheep", "shelf", "shell", "ship", "shirt", "shoes", "shoulder", "sick", "sidewalk", "singer", "sister", "sit", "skirt", "sleep_bed",
        "sleepy", "slide", "slow", "small", "smell", "smile", "snowman", "snowy", "soap", "socks", "sofa", "soil", "solar_panel", "sorry", "soup",
        "souvenir", "speech", "spoon", "spring", "stamp", "stand", "star", "starfish", "statue", "strawberry", "stretch", "submarine", "subway",
        "summer", "sun", "sunflower", "sunny", "supermarket", "swimming", "swimsuit", "table", "tag", "tail", "tailor", "taste", "taxi", "teacher",
        "team", "television", "tennis", "tent", "tet", "thank_you", "ticket", "tiger", "tightrope", "timetable", "toe", "tomato", "tongue", "tooth",
        "toothbrush", "torch", "touch", "tow_truck", "towel", "tower", "tractor", "tradition", "traffic_cone", "traffic_light", "train", "trash",
        "treadmill", "treasure", "treasure_map", "tree", "trumpet", "tsunami", "tummy", "tune", "tunnel", "turtle", "umbrella", "uncle", "under",
        "unicorn", "vet", "violin", "volcano", "volleyball", "volunteer", "waiter", "wake_up", "walk", "wash_hands", "water", "watermelon", "wave",
        "weigh", "whale", "wheel", "wind_turbine", "windy", "winter", "witch", "wizard", "wonder", "workout", "wound", "write", "x_ray", "yes",
        "yogurt", "zebra", "zipper"
    )

    /** Tranh minh họa cho từng từ, nằm trong gói thứ hai. */
    private val wordPictures: Set<String> by lazy { PictureWords.KEYS.toHashSet() }

    /** Hình vẽ bằng mã, mỗi hình một khác: trái tim, bạn bè và quốc kỳ. */
    private val drawings: Set<String> = hashSetOf("heart", "together", "vietnam", "japan", "korea", "america", "england")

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
        "pen" to "pencil"
    )

    fun normalizeKey(raw: String): String {
        val cleaned = raw.trim().lowercase().removePrefix("art:").removePrefix("weather:").substringBefore(":")
        val direct = cleaned.replace(NOT_WORD, "_").trim('_')
        if (direct in paintings || direct in wordPictures) return direct
        // Từ dùng chung tranh với từ khác. Danh sách mới đúng nghĩa hơn nên tra trước danh sách cũ.
        PictureWords.SAME[direct]?.let { return it }
        val mapped = aliases[cleaned] ?: aliases[direct]
        if (mapped != null && mapped in paintings) return mapped
        if (direct.endsWith("s") && direct.length > 3) {
            val singular = direct.dropLast(1)
            if (singular in paintings || singular in wordPictures) return singular
        }
        return direct
    }

    fun isPainting(key: String): Boolean = key in paintings || key in wordPictures

    /** Tranh nằm trong gói tranh từ vựng, không phải gói tranh vẽ cũ. */
    fun isWordPicture(key: String): Boolean = key in wordPictures

    fun hasPainting(raw: String): Boolean = isPainting(normalizeKey(raw))

    /**
     * Từ trước đây chỉ có thẻ chữ ("ID #01 | Tài khoản") hay thẻ trống thì đổi sang tranh thật nếu đã có.
     * Số, màu, hình khối, lịch và đồng hồ vẫn vẽ bằng mã vì chính xác hơn.
     */
    fun bestSpec(en: String, spec: String): String = when {
        spec.startsWith("SITUATION:") || spec.startsWith("CONTRAST:") || spec.startsWith("DIRECT:") || spec.isBlank() ->
            if (hasPainting(en)) "ART:" + normalizeKey(en) else spec
        spec.startsWith("ART:") && !canShow(spec) && hasPainting(en) -> "ART:" + normalizeKey(en)
        spec.startsWith("ART:") && hasBetterOwnPicture(en, spec) -> "ART:" + slug(en)
        else -> spec
    }

    private fun slug(en: String) = en.trim().lowercase().replace(NOT_WORD, "_").trim('_')

    /** Bài học cũ cho "device" mượn tranh "camera", "stranger" mượn tranh "boy". Nay từ đó đã có tranh riêng thì dùng tranh riêng. */
    private fun hasBetterOwnPicture(en: String, spec: String): Boolean =
        slug(en).let { it in wordPictures && it != normalizeKey(spec) && it !in goodAsPainted }

    /** Những từ mà tranh vẽ cũ đẹp và đúng nghĩa hơn hình mới. */
    private val goodAsPainted = setOf("sleep", "present", "celebrate", "grapes")

    /**
     * Từ có hình để bé nhìn mà đoán được. Từ chỉ có ô chữ cái thay tranh thì không tính,
     * vì hỏi "đây là gì" với ô chữ thì bé không trả lời được.
     */
    fun canShow(visualSpec: String): Boolean = when {
        visualSpec.isBlank() || visualSpec.startsWith("KIN:") || visualSpec.startsWith("TOPIC:") || visualSpec.startsWith("DIRECT:") || visualSpec.startsWith("SITUATION:") || visualSpec.startsWith("CONTRAST:") -> false
        visualSpec.startsWith("ART:") -> hasPainting(visualSpec) || normalizeKey(visualSpec) in drawings
        else -> true
    }

    /**
     * Tranh đủ rõ để hỏi "đây là gì?". Tranh gợi ý nghĩa cho từ trừu tượng ("vì", "thương lượng")
     * vẫn hiện cạnh từ cho dễ nhớ, nhưng không đem ra đố vì bé nhìn tranh không đoán được chữ.
     */
    fun canName(visualSpec: String): Boolean {
        if (!canShow(visualSpec)) return false
        if (!visualSpec.startsWith("ART:")) return true
        val key = normalizeKey(visualSpec)
        return key !in wordPictures || key in PictureWords.CLEAR
    }

    private val NOT_WORD = Regex("[^a-z0-9]+")
}
