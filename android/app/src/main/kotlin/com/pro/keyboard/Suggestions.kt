package com.pro.keyboard

import android.content.Context

// قاموس محلي صغير + الكلمات التي يكتبها المستخدم. لا يرسل شيئاً خارج الجهاز
object Suggestions {
    private val arabic = "من في على الى إلى عن مع هذا هذه هاد هيك هلا هلق شو كيف ليش وين متى مين انا أنا انت أنت هو هي احنا نحن هم كان كانت يكون لا نعم اه لأ مش مو ما لم لن قد كل بعض غير بعد قبل عند عندي عندك بدي بدك بدو لازم ممكن كمان بس تمام طيب اوك يعني عشان علشان لأنه لكن او أو اذا إذا لو حتى الان الآن اليوم بكرا غدا امس مبارح صباح مساء الخير النور السلام عليكم وعليكم ورحمة الله وبركاته مرحبا اهلا وسهلا كيفك كيفكم منيح الحمد لله ان شاء الله ماشاء سبحان استغفر يسلمو شكرا عفوا آسف اسف لو سمحت من فضلك حبيبي حبيبتي اخي اختي صاحبي امي ابوي البيت الشغل المدرسة الجامعة التطبيق الكيبورد الملف المرفق المرفقة الصورة الرابط الرسالة رقم تلفون واتساب اتصل ابعت ارسل احكي قلي خبرني شوف روح تعال استنى خلص يلا كتير شوي واحد اثنين ثلاثة جديد قديم كبير صغير حلو جميل ممتاز رائع صعب سهل مشكلة حل خطأ سؤال جواب وقت يوم اسبوع شهر سنة مبروك الف عقبال تصبح تصبحون وانت وانتم بخير عيد رمضان كريم جمعة مباركة".split(" ")
    private val english = "the and you that was for are with his they this have from one had word but not what all were when your can said there use each which she how their will other about out many then them these some her would make like him into time has look two more write see number way could people than first water been call who now find long down day did get come made may part hello thanks thank please sorry good morning night yes okay love know think want need going today tomorrow yesterday because really great nice friend work home school phone message send file photo link problem question answer".split(" ")

    private fun prefs(context: Context) = context.getSharedPreferences("kb_words", Context.MODE_PRIVATE)

    fun learn(context: Context, word: String) {
        if (word.length !in 2..20 || !word.all { it.isLetter() }) return
        val p = prefs(context)
        p.edit().putInt(word, p.getInt(word, 0) + 1).apply()
    }

    fun get(context: Context, typed: String): List<String> {
        if (typed.isEmpty()) return emptyList()
        val base = if (typed.first() in 'a'..'z' || typed.first() in 'A'..'Z') english else arabic
        val learned = prefs(context).all.entries
            .sortedByDescending { it.value as? Int ?: 0 }
            .map { it.key }
        val matches = (learned + base).filter { it.startsWith(typed, ignoreCase = true) && it != typed }
        return (listOf(typed) + matches).distinct().take(4)
    }
}
