package com.pro.keyboard

object KeyboardExtras {

    private val variantData: Map<String, String> = mapOf(
        "ض" to "١ 1 ۱ ① ❶ ⓵ ⑴ ¹ 𝟏 𝟙 ڞ ۻ ﺽ ﺾ ﺿ ﻀ",
        "ص" to "٢ 2 ۲ ② ❷ ⓶ ⑵ ² 𝟐 𝟚 ڝ ﷺ ﺹ ﺺ ﺻ ﺼ",
        "ق" to "٣ 3 ۳ ③ ❸ ⓷ ⑶ ³ 𝟑 𝟛 ڨ ٯ ﻕ ﻖ ﻗ ﻘ",
        "ف" to "٤ 4 ۴ ④ ❹ ⓸ ⑷ ⁴ 𝟒 𝟜 ڤ ڡ ڢ ﻑ ﻒ ﻓ ﻔ",
        "غ" to "٥ 5 ۵ ⑤ ❺ ⓹ ⑸ ⁵ 𝟓 𝟝 ۼ ڠ ﻍ ﻎ ﻏ ﻐ",
        "ع" to "٦ 6 ۶ ⑥ ❻ ⓺ ⑹ ⁶ 𝟔 𝟞 ڠ ﻉ ﻊ ﻋ ﻌ",
        "ه" to "٧ 7 ۷ ⑦ ❼ ⓻ ⑺ ⁷ 𝟕 𝟟 ہ ھ ۃ ە ﻩ ﻪ ﻫ ﻬ",
        "خ" to "٨ 8 ۸ ⑧ ❽ ⓼ ⑻ ⁸ 𝟖 𝟠 څ ﺥ ﺦ ﺧ ﺨ",
        "ح" to "٩ 9 ۹ ⑨ ❾ ⓽ ⑼ ⁹ 𝟗 𝟡 ځ ڂ ﺡ ﺢ ﺣ ﺤ",
        "ج" to "٠ 0 ۰ ⓪ ⓿ ⁰ ₀ 𝟎 𝟘 چ ڃ ڄ ﺝ ﺞ ﺟ ﺠ",
        "ث" to "ٽ ٿ ﺙ ﺚ ﺛ ﺜ",
        "ش" to "ڜ ۺ ﺵ ﺶ ﺷ ﺸ",
        "س" to "ڛ ښ ﺱ ﺲ ﺳ ﺴ",
        "ي" to "ێ ئ ى ی ې ے ﻱ ﻲ ﻳ ﻴ",
        "ب" to "پ ٻ ڀ ﺏ ﺐ ﺑ ﺒ",
        "ل" to "لا لأ لإ لآ ڵ ﻝ ﻞ ﻟ ﻠ",
        "ا" to "أ إ آ ٱ ء ٵ ﺍ ﺎ",
        "ت" to "ٹ ٺ ټ ة ﺕ ﺖ ﺗ ﺘ",
        "ن" to "ں ڼ ڻ ﻥ ﻦ ﻧ ﻨ",
        "م" to "ۿ ﻡ ﻢ ﻣ ﻤ",
        "ك" to "گ ک ڪ ڭ ﻙ ﻚ ﻛ ﻜ",
        "ظ" to "ڟ ﻅ ﻆ ﻇ ﻈ",
        "ط" to "ڟ ﻁ ﻂ ﻃ ﻄ",
        "ذ" to "ڎ ڐ ﺫ ﺬ",
        "د" to "ڈ ډ ڊ ﺩ ﺪ",
        "ز" to "ژ ڗ ﺯ ﺰ",
        "ر" to "ڑ ڕ ژ ﺭ ﺮ",
        "ئ" to "ﺉ ﺊ ﺋ ﺌ",
        "ؤ" to "ﺅ ﺆ",
        "و" to "ؤ ۆ ۇ ۉ ۋ ﻭ ﻮ",
        "ة" to "ه ۃ ﺓ ﺔ",
        "ى" to "ﻯ ﻰ",
        "ء" to "أ إ ئ ؤ ﺀ",
        "q" to "١ 1 ۱ ① ❶ ⓵ ⑴ ¹ 𝟏 𝟙",
        "w" to "٢ 2 ۲ ② ❷ ⓶ ⑵ ² 𝟐 𝟚",
        "e" to "٣ 3 ۳ ③ ❸ ⓷ ⑶ ³ 𝟑 𝟛 é è ê ë",
        "r" to "٤ 4 ۴ ④ ❹ ⓸ ⑷ ⁴ 𝟒 𝟜 ř",
        "t" to "٥ 5 ۵ ⑤ ❺ ⓹ ⑸ ⁵ 𝟓 𝟝 ť",
        "y" to "٦ 6 ۶ ⑥ ❻ ⓺ ⑹ ⁶ 𝟔 𝟞 ý ÿ",
        "u" to "٧ 7 ۷ ⑦ ❼ ⓻ ⑺ ⁷ 𝟕 𝟟 ú ù û ü",
        "i" to "٨ 8 ۸ ⑧ ❽ ⓼ ⑻ ⁸ 𝟖 𝟠 í ì î ï",
        "o" to "٩ 9 ۹ ⑨ ❾ ⓽ ⑼ ⁹ 𝟗 𝟡 ó ò ô ö",
        "p" to "٠ 0 ۰ ⓪ ⓿ ⁰ ₀ 𝟎 𝟘",
        "a" to "@ à á â ä",
        "s" to "# ß ś š",
        "d" to "\$ ď",
        "f" to "%",
        "g" to "& ğ",
        "h" to "*",
        "j" to "-",
        "k" to "+",
        "l" to "= ł",
        "z" to "! ž ż",
        "x" to "?",
        "c" to "/ ç ć č",
        "v" to ":",
        "b" to ";",
        "n" to "( ñ ń",
        "m" to ")",
        "1" to "١ ۱ ① ❶ ⓵ ⑴ ¹ 𝟏 𝟙",
        "١" to "1 ۱ ① ❶ ⓵ ⑴ ¹ 𝟏 𝟙",
        "2" to "٢ ۲ ② ❷ ⓶ ⑵ ² 𝟐 𝟚",
        "٢" to "2 ۲ ② ❷ ⓶ ⑵ ² 𝟐 𝟚",
        "3" to "٣ ۳ ③ ❸ ⓷ ⑶ ³ 𝟑 𝟛",
        "٣" to "3 ۳ ③ ❸ ⓷ ⑶ ³ 𝟑 𝟛",
        "4" to "٤ ۴ ④ ❹ ⓸ ⑷ ⁴ 𝟒 𝟜",
        "٤" to "4 ۴ ④ ❹ ⓸ ⑷ ⁴ 𝟒 𝟜",
        "5" to "٥ ۵ ⑤ ❺ ⓹ ⑸ ⁵ 𝟓 𝟝",
        "٥" to "5 ۵ ⑤ ❺ ⓹ ⑸ ⁵ 𝟓 𝟝",
        "6" to "٦ ۶ ⑥ ❻ ⓺ ⑹ ⁶ 𝟔 𝟞",
        "٦" to "6 ۶ ⑥ ❻ ⓺ ⑹ ⁶ 𝟔 𝟞",
        "7" to "٧ ۷ ⑦ ❼ ⓻ ⑺ ⁷ 𝟕 𝟟",
        "٧" to "7 ۷ ⑦ ❼ ⓻ ⑺ ⁷ 𝟕 𝟟",
        "8" to "٨ ۸ ⑧ ❽ ⓼ ⑻ ⁸ 𝟖 𝟠",
        "٨" to "8 ۸ ⑧ ❽ ⓼ ⑻ ⁸ 𝟖 𝟠",
        "9" to "٩ ۹ ⑨ ❾ ⓽ ⑼ ⁹ 𝟗 𝟡",
        "٩" to "9 ۹ ⑨ ❾ ⓽ ⑼ ⁹ 𝟗 𝟡",
        "0" to "٠ ۰ ⓪ ⓿ ⁰ ₀ 𝟎 𝟘",
        "٠" to "0 ۰ ⓪ ⓿ ⁰ ₀ 𝟎 𝟘",
        "(" to "[ { ⟨ ﴾ 「 『 【 ︵ ⦅",
        ")" to "] } ⟩ ﴿ 」 』 】 ︶ ⦆",
        "[" to "【 〖 〔 ⟦ 『 「 ⌈",
        "]" to "】 〗 〕 ⟧ 』 」 ⌉",
        "{" to "❴ ︷ ⦃ ꧁ ⟅ ⌊",
        "}" to "❵ ︸ ⦄ ꧂ ⟆ ⌋",
        "<" to "≤ « ‹ ⟨ 《 ❮",
        ">" to "≥ » › ⟩ 》 ❯",
        "«" to "‹ 《 〈 ❝ “ „",
        "»" to "› 》 〉 ❞ ” ‟",
        "-" to "_ – — ~ •",
        "." to "… ! ؟ ? : ؛ ,",
        "،" to "؟ ! ؛ : \" ' -",
        "," to "? ! ; : \" ' -",
        "؟" to "? ¿ ⸮ ‽",
        "?" to "؟ ¿ ‽",
        "!" to "¡ ‼ ❗ ❕ ⁉",
        "%" to "٪ ‰ ℅",
        "*" to "★ ☆ ✦ ✿ ❀ ×",
        "#" to "№ ♯",
        "\$" to "€ £ ¥ ₪ ﷼ ₺",
        "+" to "± ➕ ✚",
        "=" to "≠ ≈ ≡",
        "\"" to "“ ” „ « »",
        "'" to "‘ ’ ‚ ` ´",
        "/" to "÷ \\ |",
        "•" to "· ● ○ ◆ ◇ ■",
        "♡" to "❤ ♥ 💕 ❥ ღ",
        "~" to "≈ 〜 ∼",
        "&" to "§",
        "@" to "©"
    )

    fun variants(key: String): List<String>? = variantData[key.lowercase()]?.split(" ")

    val emojiCategories: List<Pair<String, String>> = listOf(
        "😀" to "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🥵 🥶 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 🙁 😮 😯 😲 😳 🥺 😦 😨 😰 😢 😭 😱 😖 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 💀 💩 🤡 👻 👽 🤖",
        "👋" to "👋 🤚 ✋ 🖖 👌 🤌 🤏 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 👐 🤲 🤝 🙏 ✍️ 💪 🧠 👀 👁️ 👄 👶 👦 👧 👨 👩 👴 👵",
        "❤️" to "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 💯 💢 💥 💫 💦 💤 ✅ ❌ ❓ ❗ ⚠️ ♻️ 🔴 🟢 🔵 ⭐ 🌟 ✨ ⚡ 🔥",
        "🐱" to "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐸 🐵 🐔 🐧 🐦 🐤 🦅 🦉 🐺 🐴 🦄 🐝 🦋 🐢 🐍 🐙 🐠 🐬 🐳 🐪 🐘 🌵 🌴 🌱 🍀 🍁 🌹 🌺 🌻 🌷 🌸 💐 🌙 ☀️ 🌧️ ❄️ 🌈",
        "🍔" to "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥒 🌽 🥕 🥔 🍞 🧀 🍳 🍗 🍖 🌭 🍔 🍟 🍕 🥙 🧆 🌮 🥗 🍝 🍜 🍣 🍚 🍰 🎂 🍫 🍬 🍩 🍪 🍯 ☕ 🍵 🥤 🧃 🥛",
        "⚽" to "⚽ 🏀 🏈 ⚾ 🎾 🏐 🎱 🏓 🏸 🥊 🏆 🥇 🎮 🎲 🎯 🎁 🎉 🎊 🎈 🚗 🚕 🚌 🚓 🚑 🚒 🚚 🚲 ✈️ 🚀 🚢 🏠 🏢 🏥 🏫 🕌 🕋 🗺️ 📱 💻 ⌚ 📷 🔋 💡 📚 📖 ✏️ 📌 🔒 🔑 💰 💎"
    )

    val moreEmojis: List<Pair<String, String>> = listOf(
        "🏳️" to "🇵🇸 🇯🇴 🇸🇾 🇱🇧 🇮🇶 🇸🇦 🇾🇪 🇪🇬 🇰🇼 🇶🇦 🇦🇪 🇧🇭 🇴🇲 🇱🇾 🇸🇩 🇹🇳 🇩🇿 🇲🇦 🇲🇷 🇸🇴 🇩🇯 🇰🇲 🇹🇷 🇩🇪 🇫🇷 🇬🇧 🇺🇸 🇨🇦 🇸🇪 🇳🇱 🇧🇷 🇦🇷",
        "💼" to "💼 👓 🕶️ 👔 👕 👖 🧥 👗 👠 👟 🧢 👑 💍 👜 🎒 ⌚ 💄 🧴 🧼 🪥 🛏️ 🛋️ 🚪 🪟 🚿 🔧 🔨 🪛 ⚙️ 🧲 💊 💉 🩺 🔭 🔬 📡 🖨️ ⌨️ 🖱️ 💾 📀 🎥 📺 📻 🎙️ ⏰ ⏳ 🔦 🕯️ 🧯 🛒 ✉️ 📦 📅 📊 📎 ✂️ 🗑️"
    )

    private val toneRanges = listOf(0x261D..0x261D, 0x26F9..0x26F9, 0x270A..0x270D, 0x1F385..0x1F385,
        0x1F3C2..0x1F3C4, 0x1F3C7..0x1F3C7, 0x1F3CA..0x1F3CC, 0x1F442..0x1F443, 0x1F446..0x1F450,
        0x1F466..0x1F478, 0x1F47C..0x1F47C, 0x1F481..0x1F483, 0x1F485..0x1F487, 0x1F48F..0x1F48F,
        0x1F491..0x1F491, 0x1F4AA..0x1F4AA, 0x1F574..0x1F575, 0x1F57A..0x1F57A, 0x1F590..0x1F590,
        0x1F595..0x1F596, 0x1F645..0x1F647, 0x1F64B..0x1F64F, 0x1F6A3..0x1F6A3, 0x1F6B4..0x1F6B6,
        0x1F6C0..0x1F6C0, 0x1F6CC..0x1F6CC, 0x1F90C..0x1F90C, 0x1F90F..0x1F90F, 0x1F918..0x1F91F,
        0x1F926..0x1F926, 0x1F930..0x1F939, 0x1F93C..0x1F93E, 0x1F977..0x1F977, 0x1F9B5..0x1F9B6,
        0x1F9B8..0x1F9B9, 0x1F9BB..0x1F9BB, 0x1F9CD..0x1F9CF, 0x1F9D1..0x1F9DD, 0x1FAC3..0x1FAC5,
        0x1FAF0..0x1FAF8)

    // الإيموجي الذي يقبل ألوان البشرة: يُدرج اللون بعد الرمز الأول
    fun tones(emoji: String): List<String>? {
        if (emoji.isEmpty()) return null
        val first = emoji.codePointAt(0)
        if (first == 0x1F46A || first == 0x1F46F || toneRanges.none { first in it }) return null
        if ((0x1F3FB..0x1F3FF).any { emoji.contains(String(Character.toChars(it))) }) return null
        val rest = emoji.substring(Character.charCount(first)).removePrefix("\uFE0F")
        val base = String(Character.toChars(first))
        return listOf(emoji) + (0x1F3FB..0x1F3FF).map { base + String(Character.toChars(it)) + rest }
    }

    val packs: List<Pair<String, String>> = listOf(
        "الكلاسيكي" to "😀 😂 🥰 😍 😘 😎 😢 😭 😡 👍",
        "القلوب" to "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💖 💘",
        "الضحك" to "😂 🤣 😆 😅 😜 🤪 😝 😹 🙃 😁",
        "المناسبات" to "🎉 🎊 🎂 🎁 🎈 🌙 🏮 🕌 🐑 🎓",
        "الطبيعة" to "🌹 🌸 🌷 🌻 🌺 🍀 🌴 🌈 ☀️ 🌙"
    )

    val newEmojis: String = "🥲 🥸 🫠 🫡 🫢 🫣 🫤 🥹 🫨 🩷 🩵 🩶 🫶 🫰 🫱 🫲 🫳 🫴 🫵 🫷 🫸 🧌 🪸 🪷 🪹 🪺 🫘 🫗 🫙 🫚 🫛 🪭 🪮 🪇 🪈 🪯 🛜 🪫 🪪 🪬 🪩 🪅 🪆 🪄 🪞 🪟 🪠 🪤 🪣 🪥 🪦 🪧 🪨 🛝 🛞 🛟 🦾 🦿 🦻 🧏 🧍 🧎 🥷 🫀 🫁 🦷 🦴 🧬 🦠 🧫 🧪 🌡️ 🧹 🧺 🧻 🪒 🧼 🪥 🧽 🪣 🫧 🧯 🛒 🚬 ⚰️ 🪦 ⚱️ 🗿 🪧 🏧 🚮 🚰 ♿ 🚹 🚺 🚻 🚼 🚾 🛂 🛃 🛄 🛅 ⚠️ 🚸 ⛔ 🚫 🚳 🚭 🚯 🚱 🚷 📵 🔞 ☢️ ☣️ ⬆️ ↗️ ➡️ ↘️ ⬇️ ↙️ ⬅️ ↖️ ↕️ ↔️ ↩️ ↪️ ⤴️ ⤵️ 🔃 🔄 🔙 🔚 🔛 🔜 🔝 🛐 ⚛️ 🕉️ ✡️ ☸️ ☯️ ✝️ ☦️ ☪️ ☮️ 🕎 🔯 ♈ ♉ ♊ ♋ ♌ ♍ ♎ ♏ ♐ ♑ ♒ ♓ ⛎ 🔀 🔁 🔂 ▶️ ⏩ ⏭️ ⏯️ ◀️ ⏪ ⏮️ 🔼 ⏫ 🔽 ⏬ ⏸️ ⏹️ ⏺️ ⏏️ 🎦 🔅 🔆 📶 📳 📴"

    val kaomoji: List<String> = listOf("(✪‿✪)", "(◕‿◕)", "(^_^)", "(≧▽≦)", "(｡♥‿♥｡)", "(づ｡◕‿‿◕｡)づ", "(╥﹏╥)", "(ಠ_ಠ)", "(¬‿¬)", "¯\\_(ツ)_/¯", "(ง •̀_•́)ง", "(☞ﾟヮﾟ)☞", "(>_<)", "(⌐■_■)", "(｡•́︿•̀｡)", "ʕ•ᴥ•ʔ", "(=^･ω･^=)", "(╯°□°)╯︵ ┻━┻")
    val decorated: List<String> = listOf("ꪜ صَــبَاحُ الخَـيْر 🌸", "مَــسَاءُ الوَرْد 🌹", "✨ جُــمُعَة مُبَارَكَة ✨", "🌙 رَمَــضَان كَرِيم 🌙", "🎉 كُــلّ عَام وأنتم بِخَيْر 🎉", "﴿ الحَــمْدُ لِلَّه ﴾", "💐 ألـف مَبْرُوك 💐", "🤲 اللّــهُم آمِين 🤲")
    val love: List<String> = listOf("بحبك كتير ❤️", "اشتقتلك 🥺", "إنت أغلى ما عندي 💖", "الله يخليلي ياك 🤲", "صباحك ورد يا غالي 🌹", "تصبح على خير يا روحي 🌙", "وجودك بيكفيني 💞")
    val extraEmojis: String = "🫠 🫡 🫢 🫣 🫥 🥹 🤥 🤧 🥴 😲 🙄 🫶 🫰 🫵 🫱 🫲 👨‍👩‍👦 👪 🧔 🧕 👳 🤵 👰 🤰 🧑‍💻 🧑‍🍳 🧑‍⚕️ 🧑‍🏫 🤷 🤦 🙋 🙇 🚶 🏃 ❤️‍🔥 ❤️‍🩹 🩷 🩵 🩶 🥀 🪷 🪻 🌼 🌾 🌿 ☘️ 🍂 🍃 🌊 ⛄ ☃️ 💨 🌪️ ⛅ 🌤️ 🌍 🌎 🌏 🪐 ☄️ 🦒 🦓 🦌 🐂 🐄 🐏 🐑 🐐 🦚 🦜 🦢 🕊️ 🐇 🐿️ 🦔 🍈 🫐 🥦 🥬 🧄 🧅 🌶️ 🫒 🍠 🥐 🥖 🧇 🥞 🍤 🦐 🧁 🥧 🍦 🍨 🍭 🧋 🍹 🏋️ 🤸 🚴 🏊 🧗 🎨 🎬 🎤 🎧 🎸 🥁 🚂 🚁 ⛵ 🚜 🛵 🏝️ ⛰️ 🏕️ 🌋 🗼 🗽 ⛲ 🎡 🎢"

    private const val NO_JOIN = "اأإآدذرزوؤةءى"
    private fun isArabicLetter(c: Char) = c in '\u0621'..'\u064A'

    private fun joined(text: String, filler: String): String = buildString {
        text.forEachIndexed { i, c ->
            append(c)
            val next = text.getOrNull(i + 1)
            if (next != null && isArabicLetter(c) && isArabicLetter(next) && c !in NO_JOIN) append(filler)
        }
    }

    private fun marked(text: String, mark: String): String = buildString {
        text.forEach { append(it); if (isArabicLetter(it)) append(mark) }
    }

    private fun alphabet(text: String, upper: Int, lower: Int): String = buildString {
        text.forEach {
            when (it) {
                in 'A'..'Z' -> appendCodePoint(upper + (it - 'A'))
                in 'a'..'z' -> appendCodePoint(lower + (it - 'a'))
                else -> append(it)
            }
        }
    }

    fun decorate(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val styles = if (text.any { isArabicLetter(it) }) {
            listOf(
                joined(text, "ـ"), joined(text, "ــــ"), marked(text, "\u064E"), marked(text, "\u0650"),
                marked(joined(text, "ـ"), "\u064F"), joined(text, "ـ❤️ـ"), joined(text, "ـ✨ـ"),
                joined(text, "ـ۪۫ـ"), text.replace("ه", "ہ").replace("ك", "ڪ").replace("ي", "ې")
            )
        } else {
            listOf(
                alphabet(text, 0x1D400, 0x1D41A), alphabet(text, 0x1D4D0, 0x1D4EA), alphabet(text, 0x1D56C, 0x1D586),
                alphabet(text, 0x1D63C, 0x1D656), alphabet(text, 0x1D670, 0x1D68A), alphabet(text, 0xFF21, 0xFF41),
                alphabet(text, 0x1F150, 0x1F150)
            )
        }
        val frames = listOf("꧁ " to " ꧂", "『 " to " 』", "★彡 " to " 彡★", "•°¤ " to " ¤°•", "﴾ " to " ﴿", "🌸 " to " 🌸")
        return (styles + frames.map { it.first + text + it.second }).distinct().filter { it != text }
    }
}
