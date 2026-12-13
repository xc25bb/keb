package com.pro.keyboard

data class KeySpec(
    val main: String,
    val secondary: String? = null,
    val weight: Float = 1f
)

object KeyboardLayouts {

    // الترتيب من اليسار إلى اليمين كما يظهر على الشاشة
    val arabicRows: List<List<KeySpec>> = listOf(
        listOf(KeySpec("ض", "١"), KeySpec("ص", "٢"), KeySpec("ق", "٣"), KeySpec("ف", "٤"), KeySpec("غ", "٥"), KeySpec("ع", "٦"), KeySpec("ه", "٧"), KeySpec("خ", "٨"), KeySpec("ح", "٩"), KeySpec("ج", "٠")),
        listOf(KeySpec("ش"), KeySpec("س"), KeySpec("ي", "ى"), KeySpec("ب"), KeySpec("ل", "لا"), KeySpec("ا", "أ"), KeySpec("ت", "إ"), KeySpec("ن", "آ"), KeySpec("م"), KeySpec("ك", "گ")),
        listOf(KeySpec("ظ"), KeySpec("ط"), KeySpec("ذ"), KeySpec("د"), KeySpec("ز", "ء"), KeySpec("ر", "ئ"), KeySpec("و", "ؤ"), KeySpec("ة"), KeySpec("ث"))
    )

    // الترتيب من اليسار إلى اليمين كما يظهر على الشاشة
    val englishRows: List<List<KeySpec>> = listOf(
        listOf(KeySpec("q", "1"), KeySpec("w", "2"), KeySpec("e", "3"), KeySpec("r", "4"), KeySpec("t", "5"), KeySpec("y", "6"), KeySpec("u", "7"), KeySpec("i", "8"), KeySpec("o", "9"), KeySpec("p", "0")),
        listOf(KeySpec("a", "@"), KeySpec("s", "#"), KeySpec("d", "\$"), KeySpec("f", "%"), KeySpec("g", "&"), KeySpec("h", "*"), KeySpec("j", "-"), KeySpec("k", "+"), KeySpec("l", "=")),
        listOf(KeySpec("z", "!"), KeySpec("x", "?"), KeySpec("c", "/"), KeySpec("v", ":"), KeySpec("b", ";"), KeySpec("n", "("), KeySpec("m", ")"))
    )

    val symbolRows: List<List<String>> = listOf(
        listOf("~", "«", "»", "%", "•", "♡", "♕", "﷼", "ﷲ", "꧁"),
        listOf("@", "#", "\$", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?")
    )

    val moreRows: List<List<String>> = listOf(
        listOf("£", "€", "ج.م", "`", "√", "π", "÷", "×", "=", "|"),
        listOf("^", "°", "{", "}", "[", "]", "<", ">", "\\"),
        listOf("Δ", "©", "®", "™", "✓", "§", "¶")
    )

    val emojis: List<String> = listOf("😀", "😂", "🤣", "🥰", "😍", "😘", "😎", "🤩", "🥳", "😊", "😅", "😉", "🙂", "🤔", "😴", "😢", "😭", "😡", "😱", "🤲", "👍", "👎", "👏", "👌", "🙏", "🤝", "💪", "👋", "❤️", "💔", "💙", "💚", "🔥", "✨", "⭐", "🎉", "🎁", "💯", "✅", "❌", "🌹", "🌸", "💐", "🌙", "☀️", "🌧️", "🕌", "📖", "📱", "💻", "🚀", "💎", "⚡", "☕", "🍕", "⚽", "🚗", "✈️", "🏠", "💰")
}
