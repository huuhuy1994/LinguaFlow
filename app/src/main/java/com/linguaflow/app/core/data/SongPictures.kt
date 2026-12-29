package com.linguaflow.app.core.data

/**
 * Tranh minh họa cho từng từ đang hát: hát tới "eyes" thì hiện đôi mắt, tới "star" thì hiện ngôi sao.
 * Bé chưa biết đọc vẫn hiểu mình đang hát về cái gì.
 */
object SongPictures {
    /** Từ không trùng tên tranh nhưng có tranh hợp nghĩa. */
    private val meant = mapOf(
        "lamb" to "sheep", "wool" to "sheep", "snow" to "snowy", "sky" to "night", "tonight" to "night",
        "moo" to "cow", "quack" to "duck", "oink" to "pig", "farm" to "farmer", "children" to "friend",
        "thumb" to "finger", "shoe" to "shoes", "bone" to "dog", "wash" to "wash_hands", "brush" to "toothbrush", "comb" to "hair",
        "sleigh" to "reindeer", "laughing" to "happy", "sing" to "singer", "home" to "house"
    )

    /** Có tranh cùng tên nhưng nghĩa trong bài hát lại khác, hiện ra chỉ làm bé rối. */
    private val misleading = setOf("time", "name", "over", "open", "again", "all", "like", "back")

    private val numbers = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")

    /** Bài bảng chữ cái: mỗi chữ một đồ vật quen thuộc bắt đầu bằng chữ đó. */
    private val letters = mapOf(
        'A' to "apple", 'B' to "ball", 'C' to "cat", 'D' to "dog", 'E' to "elephant", 'F' to "fish", 'G' to "giraffe",
        'H' to "hat", 'I' to "ice_cream", 'J' to "juice", 'K' to "kite", 'L' to "lion", 'M' to "monkey", 'N' to "nose",
        'O' to "orange", 'P' to "panda", 'Q' to "queen", 'R' to "rabbit", 'S' to "sun", 'T' to "tiger", 'U' to "umbrella",
        'V' to "violin", 'W' to "whale", 'X' to "x_ray", 'Y' to "yogurt", 'Z' to "zebra"
    )

    /** Tranh cho từng từ của câu hát, theo đúng thứ tự [SongLine.words]; từ không có tranh thì null. */
    fun of(songId: String, line: SongLine): List<String?> = line.words.map { w ->
        val raw = line.en.substring(w.from.coerceIn(0, line.en.length), w.to.coerceIn(0, line.en.length)).trim { !it.isLetter() }
        when {
            raw.isEmpty() -> null
            songId == "abc" && (raw.length == 1 || raw == "Cs") -> if (raw == "I" && line.en.contains("know")) null else letters[raw[0]]?.let { "ART:$it" }
            raw.length == 1 -> null
            else -> word(raw.lowercase())
        }
    }

    private fun word(w: String): String? = when {
        w in misleading -> null
        w in numbers -> "NUMBER:${numbers.indexOf(w) + 1}"
        w in meant -> "ART:" + meant.getValue(w)
        PictureNames.hasPainting(w) && PictureNames.canName("ART:$w") -> "ART:" + PictureNames.normalizeKey(w)
        else -> null
    }
}
