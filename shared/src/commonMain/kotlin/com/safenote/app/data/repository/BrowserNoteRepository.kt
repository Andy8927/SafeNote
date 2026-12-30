package com.safenote.app.data.repository

import com.safenote.app.Note
import com.safenote.app.NoteRepository
import com.safenote.app.loadBrowserNotes
import com.safenote.app.nowMillis
import com.safenote.app.persistBrowserNotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BrowserNoteRepository : NoteRepository {
    private val notes = MutableStateFlow(loadBrowserNotes())
    private var nextId = (notes.value.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeAll(): Flow<List<Note>> = notes.asStateFlow()

    override suspend fun getById(id: Long): Note? = notes.value.firstOrNull { it.id == id }

    override suspend fun create(title: String, content: String, imagePath: String?): Note {
        val now = nowMillis()
        val note = Note(nextId++, title, content, imagePath, now, now)
        publish(notes.value + note)
        return note
    }

    override suspend fun update(
        id: Long,
        title: String,
        content: String,
        imagePath: String?,
    ): Note? {
        val old = notes.value.firstOrNull { it.id == id } ?: return null
        val updated = old.copy(
            title = title,
            content = content,
            imagePath = imagePath,
            updatedAt = nowMillis(),
        )
        publish(notes.value.map { if (it.id == id) updated else it })
        return updated
    }

    private fun publish(updated: List<Note>) {
        val sorted = updated.sortedByDescending { it.updatedAt }
        notes.value = sorted
        persistBrowserNotes(sorted)
    }
}
