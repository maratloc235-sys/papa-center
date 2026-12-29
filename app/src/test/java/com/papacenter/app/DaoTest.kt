package com.papacenter.app

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.papacenter.app.data.db.AppDatabase
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.db.entity.Transaction
import com.papacenter.app.domain.model.DefaultCategories
import com.papacenter.app.domain.model.TxType
import com.papacenter.app.export.JsonBackup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DaoTest {
    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .addCallback(AppDatabase.seed).allowMainThreadQueries().build()
    }

    @After fun close() = db.close()

    @Test fun defaultCategories() = runBlocking {
        assertEquals(DefaultCategories.all.size, db.categories().all().size)
    }

    @Test fun notesNewestFirst() = runBlocking {
        db.notes().insert(Note(title = "старая", content = "", createdAt = 1, updatedAt = 1))
        db.notes().insert(Note(title = "новая", content = "", createdAt = 2, updatedAt = 2))
        assertEquals("новая", db.notes().observe().first().first().title)
    }

    @Test fun monthBounds() = runBlocking {
        listOf(9L, 10L, 20L, 21L).forEach {
            db.transactions().upsert(Transaction(amount = it, category = "Прочее", note = "", date = it, type = TxType.EXPENSE))
        }
        assertEquals(listOf(20L, 10L), db.transactions().observeBetween(10, 20).first().map { it.date })
    }

    @Test fun backupRestoresData() = runBlocking {
        db.notes().insert(Note(title = "важное", content = "текст", createdAt = 1, updatedAt = 1))
        val backup = JsonBackup(db)
        val json = backup.export()
        db.notes().clear()
        backup.import(json)
        assertEquals("важное", db.notes().all().single().title)
        assertEquals(DefaultCategories.all.size, db.categories().all().size)
    }
}
