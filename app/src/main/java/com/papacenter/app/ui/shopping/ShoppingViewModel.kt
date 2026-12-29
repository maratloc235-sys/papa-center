package com.papacenter.app.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.data.repository.CategoryRepository
import com.papacenter.app.data.repository.ShoppingRepository
import com.papacenter.app.domain.model.DefaultCategories
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

class ShoppingViewModel(
    private val repo: ShoppingRepository,
    private val categoryRepo: CategoryRepository,
) : ViewModel() {
    private val collator = Collator.getInstance(Locale("ru"))

    val items = repo.items.map { list ->
        list.sortedWith(compareBy<ShoppingItem> { it.isBought }.thenComparator { a, b -> collator.compare(a.name, b.name) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categories = categoryRepo.categories
        .map { list -> list.filter { it.type == DefaultCategories.SHOPPING }.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(item: ShoppingItem) { viewModelScope.launch { repo.save(item) } }
    fun delete(item: ShoppingItem) { viewModelScope.launch { repo.delete(item) } }
    fun clearBought() { viewModelScope.launch { repo.clearBought() } }
    fun addCategory(name: String) { viewModelScope.launch { categoryRepo.add(name, DefaultCategories.SHOPPING) } }
}
