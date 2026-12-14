package com.pro.keyboard

// زخرفة مباشرة: كل حرف عربي يُزخرف وقت كتابته
object LiveStyles {
    private const val NO_JOIN = "اأإآدذرزوؤةءى"
    private fun isArabic(c: Char) = c in '\u0621'..'\u064A'

    fun apply(style: Int, text: String, before: String): String {
        var previous = before.lastOrNull { it !in '\u064B'..'\u065F' && it !in '\u06D6'..'\u06ED' } ?: ' '
        val out = StringBuilder()
        for (c in text) {
            if (!isArabic(c)) {
                out.append(c)
            } else {
                val joins = isArabic(previous) && previous !in NO_JOIN && c != 'ء'
                when (style) {
                    1 -> out.append(c).append('\u064E')
                    2 -> out.append(if (joins) "ـ" else "").append(c)
                    3 -> out.append(if (joins) "ـ" else "").append(c).append('\u064F')
                    4 -> out.append(c).append("\u0651\u064E")
                    5 -> out.append(if (joins) "ـ\u06EA\u06EB" else "").append(c)
                    else -> out.append(c)
                }
            }
            previous = c
        }
        return out.toString()
    }
}
