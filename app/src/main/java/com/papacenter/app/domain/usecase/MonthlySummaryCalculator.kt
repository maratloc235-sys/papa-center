package com.papacenter.app.domain.usecase

import com.papacenter.app.domain.model.TxType

data class Amount(val value: Long, val type: TxType, val category: String)

data class CategoryShare(val category: String, val sum: Long, val fraction: Float)

data class MonthlySummary(
    val income: Long = 0,
    val expense: Long = 0,
    val shares: List<CategoryShare> = emptyList(),
) {
    val balance: Long get() = income - expense
}

object MonthlySummaryCalculator {
    fun calculate(items: List<Amount>): MonthlySummary {
        val income = items.filter { it.type == TxType.INCOME }.sumOf { it.value }
        val expenses = items.filter { it.type == TxType.EXPENSE }
        val expense = expenses.sumOf { it.value }
        val shares = expenses.groupBy { it.category }
            .map { (name, list) ->
                val sum = list.sumOf { it.value }
                CategoryShare(name, sum, sum.toFloat() / expense)
            }
            .sortedByDescending { it.sum }
        return MonthlySummary(income, expense, shares)
    }
}
