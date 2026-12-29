package com.papacenter.app.export

import androidx.room.withTransaction
import com.papacenter.app.data.db.AppDatabase
import com.papacenter.app.data.db.entity.Category
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.data.db.entity.Transaction
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.domain.model.TxType
import org.json.JSONArray
import org.json.JSONObject

class JsonBackup(private val db: AppDatabase) {

    suspend fun export(): String = db.withTransaction {
        JSONObject()
            .put("app", APP).put("version", 1)
            .put("notes", db.notes().all().toJson {
                put("id", it.id).put("title", it.title).put("content", it.content)
                    .put("createdAt", it.createdAt).put("updatedAt", it.updatedAt)
            })
            .put("reminders", db.reminders().all().toJson {
                put("id", it.id).put("title", it.title).put("description", it.description)
                    .put("anchorAt", it.anchorAt).put("triggerAt", it.triggerAt)
                    .put("repeatRule", it.repeatRule.name).put("isDone", it.isDone)
                    .put("snoozeUntil", it.snoozeUntil).put("firedAt", it.firedAt)
            })
            .put("shopping", db.shopping().all().toJson {
                put("id", it.id).put("name", it.name).put("quantity", it.quantity)
                    .put("price", it.price).put("isBought", it.isBought).put("category", it.category)
            })
            .put("transactions", db.transactions().all().toJson {
                put("id", it.id).put("amount", it.amount).put("category", it.category)
                    .put("note", it.note).put("date", it.date).put("type", it.type.name)
            })
            .put("categories", db.categories().all().toJson {
                put("name", it.name).put("type", it.type).put("colorHex", it.colorHex)
            })
            .toString(2)
    }

    /** Заменяет все данные. Файл сначала разбирается целиком: при ошибке база не меняется. */
    suspend fun import(text: String) {
        val root = JSONObject(text)
        require(root.optString("app") == APP && root.optInt("version") == 1) { "Это не резервная копия «Папиного центра»" }
        val notes = root.getJSONArray("notes").map {
            Note(it.getLong("id"), it.getString("title"), it.getString("content"), it.getLong("createdAt"), it.getLong("updatedAt"))
        }
        val reminders = root.getJSONArray("reminders").map {
            Reminder(
                it.getLong("id"), it.getString("title"), it.getString("description"),
                it.getLong("anchorAt"), it.getLong("triggerAt"), RepeatRule.valueOf(it.getString("repeatRule")),
                it.getBoolean("isDone"), it.longOrNull("snoozeUntil"), it.longOrNull("firedAt"),
            )
        }
        val shopping = root.getJSONArray("shopping").map {
            ShoppingItem(it.getLong("id"), it.getString("name"), it.getInt("quantity"), it.longOrNull("price"), it.getBoolean("isBought"), it.getString("category"))
        }
        val transactions = root.getJSONArray("transactions").map {
            Transaction(it.getLong("id"), it.getLong("amount"), it.getString("category"), it.getString("note"), it.getLong("date"), TxType.valueOf(it.getString("type")))
        }
        val categories = root.getJSONArray("categories").map {
            Category(it.getString("name"), it.getString("type"), it.getString("colorHex"))
        }
        db.withTransaction {
            db.notes().clear(); db.reminders().clear(); db.shopping().clear()
            db.transactions().clear(); db.categories().clear()
            categories.forEach { db.categories().insert(it) }
            notes.forEach { db.notes().insert(it) }
            reminders.forEach { db.reminders().upsert(it) }
            shopping.forEach { db.shopping().upsert(it) }
            transactions.forEach { db.transactions().upsert(it) }
        }
    }

    private companion object { const val APP = "papa-center" }
}

private fun <T> List<T>.toJson(fill: JSONObject.(T) -> Unit) =
    JSONArray().also { array -> forEach { array.put(JSONObject().apply { fill(it) }) } }

private fun <T> JSONArray.map(read: (JSONObject) -> T): List<T> = List(length()) { read(getJSONObject(it)) }

private fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)
