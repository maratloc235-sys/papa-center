package com.papacenter.app.ui.notes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papacenter.app.data.db.entity.Note
import com.papacenter.app.data.repository.NoteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private fun String.fold() = lowercase().replace('ё', 'е')

class NotesViewModel(private val repo: NoteRepository) : ViewModel() {
    val query = MutableStateFlow("")

    /** null — ещё загружается. Поиск в Kotlin: LIKE в SQLite не различает регистр только для латиницы. */
    val notes = combine(repo.notes, query) { list, q ->
        val needle = q.trim().fold()
        list.filter { needle in it.title.fold() || needle in it.content.fold() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

class NoteEditViewModel(
    private val repo: NoteRepository,
    private val appScope: CoroutineScope,
    initialId: Long,
) : ViewModel() {
    var title by mutableStateOf("")
    var content by mutableStateOf("")
    var loaded by mutableStateOf(initialId == 0L)
        private set

    private var id = initialId
    private var original: Note? = null
    private var deleted = false
    private val lock = Mutex()

    val isNew get() = id == 0L

    init {
        if (initialId != 0L) viewModelScope.launch {
            repo.get(initialId)?.let { original = it; title = it.title; content = it.content }
            loaded = true
        }
    }

    /** Выполняется в области приложения, чтобы закрытие экрана не прервало запись. */
    fun save() {
        if (!loaded) return
        appScope.launch {
            lock.withLock {
                if (deleted) return@withLock
                val body = content.trim()
                val heading = title.trim().ifEmpty { body.lineSequence().first().take(40) }
                if (heading.isEmpty()) return@withLock
                val old = original
                if (old != null && old.title == heading && old.content == body) return@withLock
                val now = System.currentTimeMillis()
                val note = Note(id, heading, body, old?.createdAt ?: now, now)
                id = repo.save(note)
                original = note.copy(id = id)
            }
        }
    }

    fun delete() {
        appScope.launch {
            lock.withLock {
                deleted = true
                if (id != 0L) repo.delete(id)
            }
        }
    }
}
