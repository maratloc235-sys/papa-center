package com.papacenter.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.papacenter.app.data.db.dao.CategoryDao
import com.papacenter.app.data.db.dao.NoteDao
import com.papacenter.app.data.db.dao.ReminderDao
import com.papacenter.app.data.db.dao.ShoppingDao
import com.papacenter.app.data.db.dao.TransactionDao
import com.papacenter.app.data.db.entity.Category
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.data.db.entity.Transaction
import com.papacenter.app.domain.model.DefaultCategories

@Database(
    entities = [Note::class, Reminder::class, ShoppingItem::class, Transaction::class, Category::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notes(): NoteDao
    abstract fun reminders(): ReminderDao
    abstract fun shopping(): ShoppingDao
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao

    companion object {
        val seed = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                DefaultCategories.all.forEach { (name, type, color) ->
                    db.execSQL(
                        "INSERT INTO categories (name, type, colorHex) VALUES (?, ?, ?)",
                        arrayOf<Any>(name, type, color),
                    )
                }
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "papa.db").addCallback(seed).build()
    }
}
