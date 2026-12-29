package com.papacenter.app.data.repository

import com.papacenter.app.data.db.dao.CategoryDao
import com.papacenter.app.data.db.dao.NoteDao
import com.papacenter.app.data.db.dao.ShoppingDao
import com.papacenter.app.data.db.dao.TransactionDao
import com.papacenter.app.data.db.entity.Category
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.data.db.entity.Transaction
import com.papacenter.app.domain.model.DefaultCategories
import java.time.YearMonth

class NoteRepository(private val dao: NoteDao) {
    val notes = dao.observe()
    suspend fun get(id: Long) = dao.get(id)
    /** Возвращает id сохранённой заметки. */
    suspend fun save(note: Note): Long =
        if (note.id == 0L) dao.insert(note) else { dao.upsert(note); note.id }
    suspend fun delete(id: Long) = dao.delete(id)
}

class CategoryRepository(private val dao: CategoryDao) {
    val categories = dao.observe()
    suspend fun add(name: String, type: String) {
        val color = DefaultCategories.palette[dao.all().count { it.type == type } % DefaultCategories.palette.size]
        dao.insert(Category(name, type, color))
    }
}

class ShoppingRepository(private val dao: ShoppingDao) {
    val items = dao.observe()
    suspend fun save(item: ShoppingItem) { dao.upsert(item) }
    suspend fun delete(item: ShoppingItem) = dao.delete(item)
    suspend fun clearBought() = dao.clearBought()
}

class FinanceRepository(private val dao: TransactionDao) {
    fun month(month: YearMonth) =
        dao.observeBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
    fun period(end: YearMonth, months: Int) = dao.observeBetween(
        end.minusMonths(months - 1L).atDay(1).toEpochDay(), end.atEndOfMonth().toEpochDay(),
    )
    suspend fun get(id: Long) = dao.get(id)
    suspend fun save(tx: Transaction) { dao.upsert(tx) }
    suspend fun delete(id: Long) = dao.delete(id)
}
