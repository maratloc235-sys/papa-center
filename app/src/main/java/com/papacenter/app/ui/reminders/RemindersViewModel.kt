package com.papacenter.app.ui.reminders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.data.repository.ReminderRepository
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.domain.usecase.RepeatRuleCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class RemindersViewModel(private val repo: ReminderRepository) : ViewModel() {
    val reminders = repo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun setDone(id: Long, done: Boolean) { viewModelScope.launch { repo.setDone(id, done) } }
    fun delete(id: Long) { viewModelScope.launch { repo.delete(id) } }
}

class ReminderEditViewModel(private val repo: ReminderRepository, private val id: Long) : ViewModel() {
    var title by mutableStateOf("")
    var description by mutableStateOf("")
    private val start = LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS)
    var date by mutableStateOf<LocalDate>(start.toLocalDate())
    var time by mutableStateOf<LocalTime>(start.toLocalTime())
    var rule by mutableStateOf(RepeatRule.NONE)
    var error by mutableStateOf<String?>(null)
    var loaded by mutableStateOf(id == 0L)
        private set
    var finished by mutableStateOf(false)
        private set

    private var original: Reminder? = null
    private var originalAt: LocalDateTime? = null

    init {
        if (id != 0L) viewModelScope.launch {
            repo.get(id)?.let {
                original = it
                title = it.title
                description = it.description
                rule = it.repeatRule
                val at = Instant.ofEpochMilli(it.anchorAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
                originalAt = at
                date = at.toLocalDate()
                time = at.toLocalTime()
            }
            loaded = true
        }
    }

    fun save() {
        val name = title.trim()
        if (name.isEmpty()) { error = "Введите заголовок"; return }
        val chosen = LocalDateTime.of(date, time)
        val old = original
        val now = System.currentTimeMillis()
        val sameSchedule = old != null && chosen == originalAt && rule == old.repeatRule && !old.isDone
        val reminder = if (old != null && sameSchedule) {
            old.copy(title = name, description = description.trim())
        } else {
            val anchor = chosen.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val trigger = if (anchor > now) anchor else RepeatRuleCalculator.next(anchor, rule, now)
            if (trigger == null) { error = "Это время уже прошло. Выберите другое."; return }
            Reminder(id, name, description.trim(), anchor, trigger, rule)
        }
        viewModelScope.launch {
            repo.save(reminder)
            finished = true
        }
    }

    fun delete() {
        viewModelScope.launch {
            if (id != 0L) repo.delete(id)
            finished = true
        }
    }
}
