package com.papacenter.app.domain.model

enum class RepeatRule(val label: String) {
    NONE("Не повторять"), DAILY("Каждый день"), WEEKLY("Каждую неделю"), MONTHLY("Каждый месяц")
}

enum class TxType(val label: String) { EXPENSE("Расход"), INCOME("Доход") }

data class DefaultCategory(val name: String, val type: String, val colorHex: String)

object DefaultCategories {
    const val SHOPPING = "SHOPPING"

    val palette = listOf("#E0B45A", "#C8734A", "#7FA66B", "#6E9BB5", "#B5728F", "#9C8AA5", "#C9A27E", "#5FA8A0")

    val all: List<DefaultCategory> =
        listOf("Продукты", "ЖКХ", "Транспорт", "Здоровье", "Связь", "Прочее")
            .mapIndexed { i, n -> DefaultCategory(n, TxType.EXPENSE.name, palette[i]) } +
        listOf("Зарплата", "Пенсия", "Прочее")
            .mapIndexed { i, n -> DefaultCategory(n, TxType.INCOME.name, palette[i]) } +
        listOf("Продукты", "Хозтовары", "Аптека", "Прочее")
            .mapIndexed { i, n -> DefaultCategory(n, SHOPPING, palette[i]) }
}
