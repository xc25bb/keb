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
}
