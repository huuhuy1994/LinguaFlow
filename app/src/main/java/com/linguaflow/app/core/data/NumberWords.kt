package com.linguaflow.app.core.data

/** Đọc số từ 0 đến 999 bằng tiếng Anh và tiếng Việt. */
object NumberWords {
    private val small = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen",
        "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    )
    private val tensEn = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
    private val digitsVi = listOf("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín")

    /** [british]: giọng Anh – Anh nói "one hundred and five", giọng Mỹ nói "one hundred five". */
    fun english(n: Int, british: Boolean = false): String {
        require(n in 0..999) { "Chỉ hỗ trợ số từ 0 đến 999" }
        if (n >= 100) {
            val rest = n % 100
            return "${small[n / 100]} hundred" + if (rest == 0) "" else (if (british) " and " else " ") + english(rest)
        }
        if (n < 20) return small[n]
        return tensEn[n / 10] + if (n % 10 == 0) "" else "-${small[n % 10]}"
    }

    fun vietnamese(n: Int): String {
        require(n in 0..999) { "Chỉ hỗ trợ số từ 0 đến 999" }
        val h = n / 100; val t = n / 10 % 10; val o = n % 10
        val parts = mutableListOf<String>()
        if (h > 0) parts += "${digitsVi[h]} trăm"
        when {
            t == 0 && h > 0 && o > 0 -> parts += "linh"
            t == 1 -> parts += "mười"
            t > 1 -> parts += "${digitsVi[t]} mươi"
        }
        if (o > 0 || n == 0) parts += when {
            o == 1 && t > 1 -> "mốt"
            o == 5 && t > 0 -> "lăm"
            else -> digitsVi[o]
        }
        return parts.joinToString(" ")
    }
}
