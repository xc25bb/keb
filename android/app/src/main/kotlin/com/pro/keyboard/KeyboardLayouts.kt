package com.pro.keyboard

data class KeySpec(
    val main: String,
    val secondary: String? = null,
    val weight: Float = 1f
)

object KeyboardLayouts {

    val topMiniNumbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    // توزيع عربي واضح مع حروف بديلة علوية شائعة
    val arabicRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ج", "٩"),
            KeySpec("ح", "٨"),
            KeySpec("خ", "٧"),
            KeySpec("ه", "٦"),
            KeySpec("ع", "٥"),
            KeySpec("غ", "٤"),
            KeySpec("ف", "٣"),
            KeySpec("ق", "٢"),
            KeySpec("ث", "١"),
            KeySpec("ص", "٠"),
            KeySpec("ض")
        ),
        listOf(
            KeySpec("ك", "گ"),
            KeySpec("م"),
            KeySpec("ن"),
            KeySpec("ت"),
            KeySpec("ا", "أ"),
            KeySpec("ل", "لا"),
            KeySpec("ب"),
            KeySpec("ي", "ى"),
            KeySpec("س"),
            KeySpec("ش")
        ),
        listOf(
            KeySpec("ث"),
            KeySpec("ة", "ؤ"),
            KeySpec("و", "ء"),
            KeySpec("ر"),
            KeySpec("ز"),
            KeySpec("د"),
            KeySpec("ذ"),
            KeySpec("ط"),
            KeySpec("ظ")
        )
    )

    val englishRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", "1"),
            KeySpec("w", "2"),
            KeySpec("e", "3"),
            KeySpec("r", "4"),
            KeySpec("t", "5"),
            KeySpec("y", "6"),
            KeySpec("u", "7"),
            KeySpec("i", "8"),
            KeySpec("o", "9"),
            KeySpec("p", "0")
        ),
        listOf(
            KeySpec("a", "@"),
            KeySpec("s", "#"),
            KeySpec("d", "$"),
            KeySpec("f", "%"),
            KeySpec("g", "&"),
            KeySpec("h", "*"),
            KeySpec("j", "-"),
            KeySpec("k", "+"),
            KeySpec("l", "=")
        ),
        listOf(
            KeySpec("z", "!"),
            KeySpec("x", "?"),
            KeySpec("c", "/"),
            KeySpec("v", ":"),
            KeySpec("b", ";"),
            KeySpec("n", "("),
            KeySpec("m", ")")
        )
    )

    val symbolRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("£", "€", "ج.م", "`", "√", "π", "÷", "×", "=", "|"),
        listOf("←", "^", "°", "{", "}", "[", "]", "<", ">", "\\"),
        listOf("#!?", "Δ", "©", "®", "™", "✓", "§", "¶")
    )

    val emojis: List<String> = listOf(
        "😀", "😂", "🥰", "😍", "😎", "😭", "😡", "👍", "🙏", "❤️",
        "🔥", "✨", "🎉", "💯", "🌹", "🤲", "🕌", "📱", "💻", "✅",
        "⚡", "⭐", "🌙", "☀️", "🎁", "💎", "🚀", "🤝", "👏", "👌",
        "😅", "😊", "🤩", "😘", "🤔", "😴", "🥳", "💪", "🌸", "💐"
    )
}
