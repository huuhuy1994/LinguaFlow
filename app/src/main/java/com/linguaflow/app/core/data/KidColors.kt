package com.linguaflow.app.core.data

import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem

/** Bảng 28 màu có tên tiếng Anh thông dụng, xếp từ màu cơ bản đến màu ít gặp. */
object KidColors {
    class KidColor(val en: String, val vi: String, val rgb: Int) {
        val hex: String get() = "#%06X".format(rgb)
        fun toVocab() = VocabItem(en, "", "màu $vi", "🎨", visualType = VisualType.PARAMETRIC, visualSpec = "COLOR:$hex")
    }

    val all: List<KidColor> = listOf(
        KidColor("red", "đỏ", 0xE5342F), KidColor("orange", "cam", 0xFB8C00), KidColor("yellow", "vàng", 0xFFD60A), KidColor("green", "xanh lá", 0x2EB85C),
        KidColor("blue", "xanh dương", 0x1E6FE0), KidColor("purple", "tím", 0x8E3FD1), KidColor("pink", "hồng", 0xFF8AB8), KidColor("brown", "nâu", 0x8B5A2B),
        KidColor("black", "đen", 0x1B1B1F), KidColor("white", "trắng", 0xFFFFFF), KidColor("gray", "xám", 0x8F959C), KidColor("gold", "vàng kim", 0xD4A017),
        KidColor("silver", "bạc", 0xC9CDD2), KidColor("sky blue", "xanh da trời", 0x7EC8F5), KidColor("navy", "xanh tím than", 0x14285A), KidColor("cyan", "xanh lơ", 0x18C5E0),
        KidColor("turquoise", "ngọc lam", 0x2FD3C4), KidColor("teal", "xanh cổ vịt", 0x0B7A75), KidColor("mint", "xanh bạc hà", 0xA5EFC7), KidColor("lime", "xanh nõn chuối", 0xA8E10C),
        KidColor("olive", "xanh ô liu", 0x7C7A1E), KidColor("maroon", "đỏ đô", 0x7B1E2B), KidColor("coral", "san hô", 0xFF7259), KidColor("peach", "hồng đào", 0xFFC2A1),
        KidColor("beige", "be", 0xE9DCC0), KidColor("lavender", "oải hương", 0xBFA6F2), KidColor("indigo", "chàm", 0x3F2B96), KidColor("magenta", "cánh sen", 0xE0218A)
    )

    /** 12 màu đầu là màu bé nhỏ tuổi cần biết trước. */
    val basic: List<KidColor> get() = all.take(12)

    /** Khoảng cách nhìn thấy được giữa hai màu, để không hỏi hai màu quá giống nhau trong cùng một câu. */
    fun distance(a: KidColor, b: KidColor): Double {
        val rm = ((a.rgb shr 16 and 255) + (b.rgb shr 16 and 255)) / 2.0
        val dr = (a.rgb shr 16 and 255) - (b.rgb shr 16 and 255); val dg = (a.rgb shr 8 and 255) - (b.rgb shr 8 and 255); val db = (a.rgb and 255) - (b.rgb and 255)
        return Math.sqrt((2 + rm / 256) * dr * dr + 4.0 * dg * dg + (2 + (255 - rm) / 256) * db * db)
    }
}
