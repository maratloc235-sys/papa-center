package com.papacenter.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.papacenter.app.data.db.entity.Category
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.data.db.entity.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC") fun observe(): Flow<List<Note>>
    @Query("SELECT * FROM notes") suspend fun all(): List<Note>
    @Query("SELECT * FROM notes WHERE id = :id") suspend fun get(id: Long): Note?
    @Insert suspend fun insert(note: Note): Long
    @Upsert suspend fun upsert(note: Note): Long
    @Query("DELETE FROM notes WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM notes") suspend fun clear()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isDone, COALESCE(snoozeUntil, triggerAt)")
    fun observe(): Flow<List<Reminder>>
    @Query("SELECT * FROM reminders") suspend fun all(): List<Reminder>
    @Query("SELECT * FROM reminders WHERE id = :id") suspend fun get(id: Long): Reminder?
    @Upsert suspend fun upsert(reminder: Reminder): Long
    @Query("DELETE FROM reminders WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM reminders") suspend fun clear()
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items") fun observe(): Flow<List<ShoppingItem>>
    @Query("SELECT * FROM shopping_items") suspend fun all(): List<ShoppingItem>
    @Upsert suspend fun upsert(item: ShoppingItem): Long
    @Delete suspend fun delete(item: ShoppingItem)
    @Query("DELETE FROM shopping_items WHERE isBought = 1") suspend fun clearBought()
    @Query("DELETE FROM shopping_items") suspend fun clear()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE date BETWEEN :from AND :to ORDER BY date DESC, id DESC")
    fun observeBetween(from: Long, to: Long): Flow<List<Transaction>>
    @Query("SELECT * FROM transactions") suspend fun all(): List<Transaction>
    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun get(id: Long): Transaction?
    @Upsert suspend fun upsert(tx: Transaction): Long
    @Query("DELETE FROM transactions WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM transactions") suspend fun clear()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY rowid") fun observe(): Flow<List<Category>>
    @Query("SELECT * FROM categories") suspend fun all(): List<Category>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(category: Category)
    @Query("DELETE FROM categories") suspend fun clear()
}
