package com.papacenter.app.ui.finance

import com.papacenter.app.domain.usecase.DatedAmount
import com.papacenter.app.domain.usecase.Statistics
import com.papacenter.app.domain.usecase.StatisticsCalculator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papacenter.app.data.db.entity.Category
import com.papacenter.app.data.db.entity.Transaction
import com.papacenter.app.data.repository.CategoryRepository
import com.papacenter.app.data.repository.FinanceRepository
import com.papacenter.app.domain.model.TxType
import com.papacenter.app.domain.usecase.Amount
import com.papacenter.app.domain.usecase.Money
import com.papacenter.app.domain.usecase.MonthlySummary
import com.papacenter.app.domain.usecase.MonthlySummaryCalculator
import com.papacenter.app.export.CsvRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class FinanceState(
    val month: YearMonth,
    val items: List<Transaction>,
    val summary: MonthlySummary,
    val colors: Map<String, String>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(private val repo: FinanceRepository, categoryRepo: CategoryRepository) : ViewModel() {
    val month = MutableStateFlow(YearMonth.now())

    private val monthData = month.flatMapLatest { m ->
        combine(repo.month(m), categoryRepo.categories) { items, categories ->
            FinanceState(
                m, items,
                MonthlySummaryCalculator.calculate(items.map { Amount(it.amount, it.type, it.category) }),
                categories.filter { it.type == TxType.EXPENSE.name }.associate { it.name to it.colorHex },
            )
        }
    }
    val state = monthData.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun shift(months: Long) { month.value = month.value.plusMonths(months) }

    fun csvRows(items: List<Transaction>) = items.sortedBy { it.date }.map {
        CsvRow(LocalDate.ofEpochDay(it.date), it.type.label, it.category, it.note, it.amount)
    }
}

data class StatisticsState(val statistics: Statistics, val colors: Map<String, String>)

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(repo: FinanceRepository, categoryRepo: CategoryRepository) : ViewModel() {
    val period = MutableStateFlow(6)

    val state = period.flatMapLatest { months ->
        val end = YearMonth.now()
        combine(repo.period(end, months), categoryRepo.categories) { items, categories ->
            val amounts = items.map {
                DatedAmount(LocalDate.ofEpochDay(it.date), Amount(it.amount, it.type, it.category))
            }
            StatisticsState(
                StatisticsCalculator.calculate(amounts, end, months),
                categories.filter { it.type == TxType.EXPENSE.name }.associate { it.name to it.colorHex },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

class TransactionEditViewModel(
    private val repo: FinanceRepository,
    private val categoryRepo: CategoryRepository,
    private val id: Long,
) : ViewModel() {
    var amount by mutableStateOf("")
    var type by mutableStateOf(TxType.EXPENSE)
        private set
    var category by mutableStateOf("")
    var note by mutableStateOf("")
    var date by mutableStateOf<LocalDate>(LocalDate.now())
    var error by mutableStateOf<String?>(null)
    var loaded by mutableStateOf(id == 0L)
        private set
    var finished by mutableStateOf(false)
        private set

    val categories = categoryRepo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<Category>())

    init {
        if (id != 0L) viewModelScope.launch {
            repo.get(id)?.let {
                amount = Money.plain(it.amount); type = it.type; category = it.category
                note = it.note; date = LocalDate.ofEpochDay(it.date)
            }
            loaded = true
        }
    }

    fun changeType(value: TxType) {
        if (value != type) { type = value; category = "" }
    }

    fun addCategory(name: String) {
        val kind = type.name
        viewModelScope.launch { categoryRepo.add(name, kind) }
    }

    fun save() {
        val value = Money.parse(amount)
        when {
            value == null || value <= 0 -> error = "Введите сумму больше нуля"
            category.isEmpty() -> error = "Выберите категорию"
            else -> viewModelScope.launch {
                repo.save(Transaction(id, value, category, note.trim(), date.toEpochDay(), type))
                finished = true
            }
        }
    }

    fun delete() {
        viewModelScope.launch { repo.delete(id); finished = true }
    }
}
