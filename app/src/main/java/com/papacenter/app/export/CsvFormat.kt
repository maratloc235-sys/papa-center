package com.papacenter.app.export

import com.papacenter.app.domain.usecase.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CsvRow(val date: LocalDate, val type: String, val category: String, val note: String, val amount: Long)

/** CSV с «;» и BOM: так русский Excel открывает файл без настройки. */
object CsvFormat {
    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun build(rows: List<CsvRow>): String = buildString {
        append('\uFEFF')
        append("Дата;Тип;Категория;Заметка;Сумма\r\n")
        rows.forEach {
            append(it.date.format(dateFormat)).append(';')
            append(escape(it.type)).append(';')
            append(escape(it.category)).append(';')
            append(escape(it.note)).append(';')
            append(Money.plain(it.amount)).append("\r\n")
        }
    }

    private fun escape(value: String): String {
        // Защита от того, что таблица выполнит текст как формулу.
        val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
        return if (safe.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + safe.replace("\"", "\"\"") + "\""
        } else safe
    }
}
