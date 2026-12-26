package com.pro.keyboard

import android.content.Context

// قاموس محلي صغير + الكلمات التي يكتبها المستخدم. لا يرسل شيئاً خارج الجهاز
object Suggestions {
    private val arabic = "الو هلو ولك والله يلا طيب ليك هيك هون هناك كيفكن شلونك وينك شوفي تسلم يعطيك العافية الله يعافيك بالتوفيق ان إن أن أنه كنت صار بصير رح راح حكيت قلت بحكي بعرف مابعرف فهمت بتعرف بقدر بتقدر ياريت أكيد اكيد طبعا ابدا دايما أحيانا كل شي ولا اشي تعبان مبسوط زعلان مشتاق بحبك الغالي العزيز الأهل العيلة الاولاد السيارة الطريق السوق المطعم الأكل المي القهوة الشاي الفطور الغدا العشا النوم السفر الموعد الساعة دقيقة الجمعة السبت الأحد الاثنين الثلاثاء الأربعاء الخميس من في على الى إلى عن مع هذا هذه هاد هيك هلا هلق شو كيف ليش وين متى مين انا أنا انت أنت هو هي احنا نحن هم كان كانت يكون لا نعم اه لأ مش مو ما لم لن قد كل بعض غير بعد قبل عند عندي عندك بدي بدك بدو لازم ممكن كمان بس تمام طيب اوك يعني عشان علشان لأنه لكن او أو اذا إذا لو حتى الان الآن اليوم بكرا غدا امس مبارح صباح مساء الخير النور السلام عليكم وعليكم ورحمة الله وبركاته مرحبا اهلا وسهلا كيفك كيفكم منيح الحمد لله ان شاء الله ماشاء سبحان استغفر يسلمو شكرا عفوا آسف اسف لو سمحت من فضلك حبيبي حبيبتي اخي اختي صاحبي امي ابوي البيت الشغل المدرسة الجامعة التطبيق الكيبورد الملف المرفق المرفقة الصورة الرابط الرسالة رقم تلفون واتساب اتصل ابعت ارسل احكي قلي خبرني شوف روح تعال استنى خلص يلا كتير شوي واحد اثنين ثلاثة جديد قديم كبير صغير حلو جميل ممتاز رائع صعب سهل مشكلة حل خطأ سؤال جواب وقت يوم اسبوع شهر سنة مبروك الف عقبال تصبح تصبحون وانت وانتم بخير عيد رمضان كريم جمعة مباركة".split(" ")
    private val english = "just about your what which would their also back after most over think where much should very even here still take make good great well want say she him than our two how them been some could people into year time them see other then now look only come its also use work first new way because any these give day us are is am be do go can will yes no hey dear welcome soon later never always maybe sure done busy happy sad miss wait call meet help need the and you that was for are with his they this have from one had word but not what all were when your can said there use each which she how their will other about out many then them these some her would make like him into time has look two more write see number way could people than first water been call who now find long down day did get come made may part hello thanks thank please sorry good morning night yes okay love know think want need going today tomorrow yesterday because really great nice friend work home school phone message send file photo link problem question answer".split(" ")

    private val emojiWords: Map<String, String> = """
قلب:❤️ 💕 💖|حب:😍 ❤️ 🥰|بحبك:❤️ 😘 🥰|ورد:🌹 🌸 🌷|وردة:🌹|ضحك:😂 🤣|هههه:😂 🤣 😆|حزين:😢 😞|زعلان:😔 😠|بكي:😭 😢|نار:🔥|قمر:🌙 🌝|شمس:☀️ 🌞|مطر:🌧️ ☔|قهوة:☕|شاي:🍵|اكل:🍽️ 🍔|بيتزا:🍕|كيك:🎂 🍰|ميلاد:🎂 🎉|مبروك:🎉 👏 🎊|عيد:🎉 🌙 🐑|رمضان:🌙 🕌 🏮|مسجد:🕌|دعاء:🤲|امين:🤲|شكرا:🙏 🌹|تمام:👍 👌|اوك:👌 👍|برافو:👏|سلام:👋 ✌️|باي:👋|صباح:☀️ 🌹 ☕|مساء:🌙 🌸|نوم:😴 🛌|تعبان:😩 🥱|مريض:🤒 😷|سيارة:🚗|سفر:✈️ 🧳|بيت:🏠|شغل:💼|مدرسة:🏫 📚|كتاب:📖|مصاري:💰 💵|هدية:🎁|تلفون:📱|قطة:🐱|كلب:🐶|اسد:🦁|كرة:⚽|فلسطين:🇵🇸|الاردن:🇯🇴|سوريا:🇸🇾|العراق:🇮🇶|مصر:🇪🇬|السعودية:🇸🇦|لبنان:🇱🇧|اليمن:🇾🇪|love:❤️ 😍|heart:❤️ 💕|happy:😊 😄|sad:😢 😞|lol:😂 🤣|fire:🔥|ok:👌 👍|thanks:🙏|coffee:☕|pizza:🍕|car:🚗|home:🏠|sun:☀️|moon:🌙|flower:🌸 🌹|party:🎉 🥳|birthday:🎂 🎉|sleep:😴|cool:😎|cry:😭|angry:😡
""".trim().split("|").associate { it.substringBefore(":") to it.substringAfter(":") }

    private val extraArabic: Map<String, String> = "مبسوط:😊 😄|فرحان:😄 🥳|ضحكة:😁 😂|بكاء:😭 😢|دموع:😢 😭|غضب:😡 🤬|زعل:😔 😞|خايف:😨 😱|خوف:😱 😨|مصدوم:😲 😱|تفكير:🤔|نايم:😴|نعسان:🥱 😴|مريض:🤒 🤧|كمامة:😷|برد:🥶|حر:🥵|خجل:😳|حب:❤️ 😍|عشق:😍 💘|قبلة:😘 💋|حضن:🤗|احبك:❤️ 😘|وحشتني:🥺 💔|مرحبا:👋 😊|اهلا:👋 🌹|تحية:🫡 👋|عفوا:🙏|لا:🙅 ❌|نعم:✅ 👍|اكيد:💯 👍|ممتاز:👌 💯|رائع:🤩 👏|ممنوع:🚫 ⛔|تحذير:⚠️|خطر:⚠️ ☠️|سؤال:❓ 🤔|مهم:❗ ⚠️|فكرة:💡|قوة:💪|فوز:🏆 🥇|بطل:🏆 💪|جائزة:🏆 🥇|نجمة:⭐ 🌟|ذهب:🥇 💰|فلوس:💰 💵|مال:💰 💵|بنك:🏦|طيارة:✈️|قطار:🚆|باص:🚌|دراجة:🚲|سفينة:🚢|مدينة:🏙️|بحر:🌊 🏖️|شاطئ:🏖️|جبل:⛰️|ثلج:❄️ ⛄|رعد:⚡ ⛈️|ريح:💨|شجرة:🌳|وردة:🌹|زهرة:🌸 🌼|ليل:🌙 ✨|نجوم:⭐ ✨|كوكب:🪐|ارض:🌍|فضاء:🚀 🪐|حصان:🐴|بقرة:🐮|خروف:🐑|جمل:🐪|فيل:🐘|نمر:🐯|قرد:🐵|دجاجة:🐔|عصفور:🐦|سمكة:🐟|حوت:🐳|فراشة:🦋|نحلة:🐝|ثعبان:🐍|تفاح:🍎|موز:🍌|برتقال:🍊|عنب:🍇|بطيخ:🍉|فراولة:🍓|خبز:🍞|جبن:🧀|بيض:🥚|لحم:🥩|دجاج:🍗|برغر:🍔|بطاطا:🍟|سمك:🐟 🍣|رز:🍚|شوربة:🍲|حلوى:🍰 🍬|شوكولاتة:🍫|بوظة:🍦|عصير:🧃|ماء:💧 🚰|حليب:🥛|مشروب:🥤|ملعب:🏟️|لعبة:🎮|موسيقى:🎵 🎶|اغنية:🎤 🎶|فيلم:🎬|كاميرا:📷|صورة:📸 🖼️|هاتف:📱 ☎️|كمبيوتر:💻|لابتوب:💻|انترنت:🌐 📶|بطارية:🔋|مفتاح:🔑|قفل:🔒|رسالة:✉️ 💬|بريد:📧|كتاب:📖 📚|قلم:✏️ 🖊️|دراسة:📚 ✏️|نجاح:🎉 🏆|امتحان:📝|ساعة:⏰ ⌚|وقت:⏰ ⏳|تاريخ:📅|طبيب:🩺|دواء:💊|مستشفى:🏥|صلاة:🤲 🕌|قران:📖 🕌|الله:🤲 🕌|كعبة:🕋|هلال:🌙|علم:🏳️ 🚩|تاج:👑|خاتم:💍|بالون:🎈|ضيف:🤝|صديق:🤝 👫|اخي:🤝|امي:❤️ 👩|ابي:❤️ 👨|طفل:👶|عروس:👰|عريس:🤵|زواج:💍 👰|مباراة:⚽ 🏟️|هدف:⚽ 🥅|سباق:🏁|ضحك:😂 🤣|تصفيق:👏|دعوة:🤲|بركة:🤲|تهنئة:🎉 🎊"
        .split("|").associate { it.substringBefore(":") to it.substringAfter(":") }

    private fun learnedEmoji(context: Context) = context.getSharedPreferences("kb_emoji", Context.MODE_PRIVATE)

    // يتذكر الإيموجي الذي تختاره بعد كل كلمة
    fun learnEmoji(context: Context, word: String, emoji: String) {
        val key = word.lowercase()
        if (key.length < 2) return
        val store = learnedEmoji(context)
        val old = store.getString(key, "")!!.split(" ").filter { it.isNotEmpty() && it != emoji }
        store.edit().putString(key, (listOf(emoji) + old).take(6).joinToString(" ")).apply()
    }

    // اقتراحات الإيموجي: ما تعلمه من اختياراتك أولاً، ثم العربي، ثم الإنجليزي من أسماء يونيكود
    fun emojis(context: Context, word: String): List<String> {
        if (word.isEmpty()) return emptyList()
        val key = word.lowercase().replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').removePrefix("ال")
        val result = LinkedHashSet<String>()
        learnedEmoji(context).getString(word.lowercase(), null)?.split(" ")?.let { result.addAll(it) }
        (emojiWords[key] ?: extraArabic[key])?.split(" ")?.let { result.addAll(it) }
        if (result.size < 6 && key.length >= 2) {
            extraArabic.entries.filter { it.key.startsWith(key) && key.length >= 3 }
                .forEach { result.addAll(it.value.split(" ")) }
            emojiWords.entries.filter { it.key.startsWith(key) && key.length >= 3 }
                .forEach { result.addAll(it.value.split(" ")) }
        }
        if (result.size < 6 && key.all { it in 'a'..'z' }) result.addAll(EmojiKeywords.search(key))
        return result.filter { it.isNotEmpty() }.take(8)
    }

    private fun prefs(context: Context) = context.getSharedPreferences("kb_words", Context.MODE_PRIVATE)
    private fun pairs(context: Context) = context.getSharedPreferences("kb_pairs", Context.MODE_PRIVATE)

    // يتعلم الكلمة، ويتعلم أي كلمة تأتي عادة بعد التي قبلها
    fun learn(context: Context, previous: String, word: String) {
        if (word.length !in 2..20 || !word.all { it.isLetter() }) return
        val p = prefs(context)
        p.edit().putInt(word, p.getInt(word, 0) + 1).apply()
        if (previous.isNotEmpty()) {
            val q = pairs(context)
            val key = "$previous>$word"
            q.edit().putInt(key, q.getInt(key, 0) + 1).apply()
        }
    }

    private val misspelled = mapOf("لاكن" to "لكن", "هاذا" to "هذا", "هاذه" to "هذه", "هاذي" to "هذه",
        "ذالك" to "ذلك", "اولائك" to "أولئك", "انشالله" to "إن شاء الله", "الى" to "إلى", "اذا" to "إذا", "ان" to "أن")

    // تصحيح الهمزات والتاء المربوطة والألف المقصورة بالاعتماد على القاموس
    private fun spell(context: Context, typed: String): List<String> {
        val dictionary = (arabic + prefs(context).all.keys).toSet()
        val guesses = mutableListOf<String>()
        misspelled[typed]?.let { guesses.add(it) }
        if (typed.startsWith("ا")) { guesses.add("أ" + typed.drop(1)); guesses.add("إ" + typed.drop(1)) }
        if (typed.endsWith("ه")) guesses.add(typed.dropLast(1) + "ة")
        if (typed.endsWith("ي")) guesses.add(typed.dropLast(1) + "ى")
        if (typed.endsWith("ى")) guesses.add(typed.dropLast(1) + "ي")
        return guesses.filter { it in dictionary || it in misspelled.values }.distinct()
    }

    // التاريخ والوقت عند كتابة كلمة مثل "اليوم" أو "الساعة"
    fun special(word: String): List<String> {
        val now = java.util.Date()
        val time = java.text.SimpleDateFormat("hh:mm a", java.util.Locale("ar")).format(now)
        val date = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("ar")).format(now)
        return when (word.lowercase()) {
            "اليوم", "التاريخ", "today", "date" -> listOf(date) + hijri()
            "الساعة", "الوقت", "time" -> listOf(time)
            else -> emptyList()
        }
    }

    fun hijriDate(): String = hijri().firstOrNull() ?: ""

    private fun hijri(): List<String> {
        if (android.os.Build.VERSION.SDK_INT < 24) return emptyList()
        val months = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب",
            "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
        val calendar = android.icu.util.IslamicCalendar()
        return listOf("${calendar.get(android.icu.util.Calendar.DAY_OF_MONTH)} " +
            "${months[calendar.get(android.icu.util.Calendar.MONTH)]} ${calendar.get(android.icu.util.Calendar.YEAR)} هـ")
    }

    fun get(context: Context, typed: String, previous: String, arabicLayout: Boolean): List<String> {
        val next = pairs(context).all.entries
            .filter { previous.isNotEmpty() && it.key.startsWith("$previous>") }
            .sortedByDescending { it.value as? Int ?: 0 }
            .map { it.key.substringAfter(">") }
        val latin = if (typed.isEmpty()) !arabicLayout else typed.first() in 'a'..'z' || typed.first() in 'A'..'Z'
        val base = if (latin) english else arabic
        val learned = prefs(context).all.entries
            .sortedByDescending { it.value as? Int ?: 0 }
            .map { it.key }
        if (typed.isEmpty()) {
            return if (previous.isEmpty()) emptyList() else (next + learned + base).distinct().take(12)
        }
        val matches = (next + learned + base).filter { it.startsWith(typed, ignoreCase = true) && it != typed }
        val fixes = if (!latin && KeyboardPrefs.flag(context, "spell")) spell(context, typed) else emptyList()
        return (listOf(typed) + fixes + matches).distinct().take(12)
    }
}
