package com.papacenter.app.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.domain.model.TxType

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/**
 * anchorAt — дата и время, выбранные пользователем (от них считаются повторы),
 * triggerAt — ближайшее плановое срабатывание, snoozeUntil — «отложить»,
 * firedAt — когда уведомление было показано в последний раз.
 */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val anchorAt: Long,
    val triggerAt: Long,
    val repeatRule: RepeatRule,
    val isDone: Boolean = false,
    val snoozeUntil: Long? = null,
    val firedAt: Long? = null,
)

@Entity(tableName = "shopping_items")
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Int,
    /** Цена за единицу в копейках. */
    val price: Long?,
    val isBought: Boolean = false,
    val category: String,
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Сумма в копейках. */
    val amount: Long,
    val category: String,
    val note: String,
    /** LocalDate.toEpochDay() */
    val date: Long,
    val type: TxType,
)

@Entity(tableName = "categories", primaryKeys = ["name", "type"])
data class Category(
    val name: String,
    /** EXPENSE, INCOME или SHOPPING */
    val type: String,
    val colorHex: String,
)
