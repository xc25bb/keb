package com.pro.keyboard

object Calculator {
    // يحسب آخر عملية مكتوبة مثل 12+3×2
    fun calculate(line: String): String? {
        val text = line.map { c ->
            val i = "٠١٢٣٤٥٦٧٨٩".indexOf(c)
            if (i >= 0) '0' + i else c
        }.joinToString("").replace('×', '*').replace('÷', '/')
            .replace(Regex("(\\d+(\\.\\d+)?)%")) { (it.groupValues[1].toDouble() / 100).toString() }
        val found = Regex("\\d+(\\.\\d+)?([-+*/]\\d+(\\.\\d+)?)+$").find(text)?.value ?: return null
        var total = 0.0
        Regex("[+-]?[^+-]+").findAll(found).forEach { term ->
            val sign = if (term.value.startsWith("-")) -1 else 1
            var value = 0.0
            Regex("([*/]?)([\\d.]+)").findAll(term.value.trimStart('+', '-')).forEach {
                val n = it.groupValues[2].toDoubleOrNull() ?: return null
                value = when (it.groupValues[1]) {
                    "*" -> value * n
                    "/" -> value / n
                    else -> n
                }
            }
            total += sign * value
        }
        if (total.isNaN() || total.isInfinite()) return null
        return if (total == Math.floor(total) && Math.abs(total) < 1e15) total.toLong().toString() else total.toString()
    }

    private val ones = listOf("", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة", "عشرة",
        "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر", "ستة عشر", "سبعة عشر", "ثمانية عشر", "تسعة عشر")
    private val tens = listOf("", "", "عشرون", "ثلاثون", "أربعون", "خمسون", "ستون", "سبعون", "ثمانون", "تسعون")
    private val hundreds = listOf("", "مئة", "مئتان", "ثلاثمئة", "أربعمئة", "خمسمئة", "ستمئة", "سبعمئة", "ثمانمئة", "تسعمئة")

    private fun below1000(n: Int): String {
        val parts = mutableListOf<String>()
        if (n / 100 > 0) parts.add(hundreds[n / 100])
        val rest = n % 100
        if (rest in 1..19) parts.add(ones[rest])
        else if (rest >= 20) parts.add(if (rest % 10 > 0) ones[rest % 10] + " و" + tens[rest / 10] else tens[rest / 10])
        return parts.joinToString(" و")
    }

    private fun scaled(n: Long, one: String, two: String, few: String, many: String): String = when {
        n == 1L -> one
        n == 2L -> two
        n in 3..10 -> below1000(n.toInt()) + " " + few
        else -> below1000(n.toInt()) + " " + many
    }

    fun words(value: Long): String {
        if (value == 0L) return "صفر"
        if (value < 0) return "سالب " + words(-value)
        if (value >= 1_000_000_000_000L) return value.toString()
        val parts = mutableListOf<String>()
        val billions = value / 1_000_000_000
        val millions = value / 1_000_000 % 1000
        val thousands = value / 1000 % 1000
        val rest = (value % 1000).toInt()
        if (billions > 0) parts.add(scaled(billions, "مليار", "ملياران", "مليارات", "مليار"))
        if (millions > 0) parts.add(scaled(millions, "مليون", "مليونان", "ملايين", "مليون"))
        if (thousands > 0) parts.add(scaled(thousands, "ألف", "ألفان", "آلاف", "ألف"))
        if (rest > 0) parts.add(below1000(rest))
        return parts.joinToString(" و")
    }
}
