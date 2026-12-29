package com.papacenter.app.domain.usecase

/** Деньги хранятся в копейках (Long), чтобы не было ошибок округления. */
object Money {
    private val pattern = Regex("""\d{1,12}(\.\d{0,2})?""")

    /** «1 234,5» -> 123450. null, если это не сумма. */
    fun parse(text: String): Long? {
        val clean = text.filterNot { it.isWhitespace() || it == '\u00A0' }.replace(',', '.')
        if (!pattern.matches(clean)) return null
        val rubles = clean.substringBefore('.').toLong()
        val kopecks = clean.substringAfter('.', "").padEnd(2, '0').toLong()
        return rubles * 100 + kopecks
    }

    /** 123450 -> «1234,50» (для полей ввода и CSV). */
    fun plain(value: Long): String {
        val sign = if (value < 0) "-" else ""
        val abs = kotlin.math.abs(value)
        val kopecks = abs % 100
        return sign + (abs / 100) + if (kopecks == 0L) "" else "," + kopecks.toString().padStart(2, '0')
    }

    /** 123450 -> «1 234,50 ₽» */
    fun format(value: Long): String {
        val text = plain(value)
        val sign = if (value < 0) "-" else ""
        val body = text.removePrefix("-")
        val rubles = body.substringBefore(',').reversed().chunked(3).joinToString("\u00A0").reversed()
        val tail = if (',' in body) "," + body.substringAfter(',') else ""
        return "$sign$rubles$tail\u00A0₽"
    }
}
