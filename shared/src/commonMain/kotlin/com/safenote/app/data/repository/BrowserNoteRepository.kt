package com.safenote.app.data.repository

import com.safenote.app.Note
import com.safenote.app.SafeNoteRepository
import com.safenote.app.TRASH_RETENTION_MILLIS
import com.safenote.app.Tag
import com.safenote.app.loadBrowserNotes
import com.safenote.app.loadBrowserTags
import com.safenote.app.nowMillis
import com.safenote.app.persistBrowserNotes
import com.safenote.app.persistBrowserTags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class BrowserNoteRepository : SafeNoteRepository {
    private val notes = MutableStateFlow(loadBrowserNotes())
    private val tags = MutableStateFlow(loadBrowserTags())
    private var nextId = (notes.value.maxOfOrNull { it.id } ?: 0) + 1
    private var nextTagId = (tags.value.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeAll(): Flow<List<Note>> = notes.map { list ->
        list.filter { it.deletedAt == null }.sortedByDescending { it.updatedAt }
    }

    override fun observeTrash(): Flow<List<Note>> = notes.map { list ->
        list.filter { it.deletedAt != null }.sortedByDescending { it.deletedAt }
    }

    override fun observeTags(): Flow<List<Tag>> = tags.asStateFlow()

    override suspend fun getById(id: Long): Note? = notes.value.firstOrNull { it.id == id }

    override suspend fun create(
        title: String,
        content: String,
        imagePath: String?,
        tags: List<Tag>,
        showImage: Boolean,
    ): Note {
        val now = nowMillis()
        val note = Note(nextId++, title, content, imagePath, now, now, tags, showImage)
        publish(notes.value + note)
        return note
    }

    override suspend fun update(
        id: Long,
        title: String,
        content: String,
        imagePath: String?,
        tags: List<Tag>,
        showImage: Boolean,
    ): Note? {
        val old = notes.value.firstOrNull { it.id == id } ?: return null
        val updated = old.copy(
            title = title,
            content = content,
            imagePath = imagePath,
            tags = tags,
            showImage = showImage,
            updatedAt = nowMillis(),
        )
        publish(notes.value.map { if (it.id == id) updated else it })
        return updated
    }

    override suspend fun deleteNote(id: Long) {
        val now = nowMillis()
        publish(notes.value.map { if (it.id == id) it.copy(deletedAt = now) else it })
    }

    override suspend fun deleteManyNotes(ids: Set<Long>) {
        val now = nowMillis()
        publish(notes.value.map { if (it.id in ids) it.copy(deletedAt = now) else it })
    }

    override suspend fun restoreNote(id: Long) {
        publish(notes.value.map { if (it.id == id) it.copy(deletedAt = null) else it })
    }

    override suspend fun restoreManyNotes(ids: Set<Long>) {
        publish(notes.value.map { if (it.id in ids) it.copy(deletedAt = null) else it })
    }

    override suspend fun deleteNotePermanently(id: Long) {
        publish(notes.value.filterNot { it.id == id })
    }

    override suspend fun deleteManyNotesPermanently(ids: Set<Long>) {
        publish(notes.value.filterNot { it.id in ids })
    }

    override suspend fun purgeExpiredTrash(now: Long): Int {
        val cutoff = now - TRASH_RETENTION_MILLIS
        val remaining = notes.value.filterNot { it.deletedAt != null && it.deletedAt <= cutoff }
        val removed = notes.value.size - remaining.size
        if (removed > 0) publish(remaining)
        return removed
    }

    private fun publish(updated: List<Note>) {
        val sorted = updated.sortedByDescending { it.updatedAt }
        notes.value = sorted
        persistBrowserNotes(sorted)
    }

    override suspend fun createTag(name: String, color: String): Tag {
        val trimmed = name.trim()
        val existing = tags.value.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing
        val tag = Tag(nextTagId++, trimmed, color)
        publishTags(tags.value + tag)
        return tag
    }

    override suspend fun updateTag(id: Long, name: String, color: String): Tag? {
        val old = tags.value.firstOrNull { it.id == id } ?: return null
        val trimmed = name.trim()
        if (tags.value.any { it.id != id && it.name.equals(trimmed, ignoreCase = true) }) return null
        val updated = old.copy(name = trimmed, color = color)
        publishTags(tags.value.map { if (it.id == id) updated else it })
        publish(notes.value.map { note ->
            note.copy(tags = note.tags.map { if (it.id == id) updated else it })
        })
        return updated
    }

    override suspend fun deleteTag(id: Long) {
        publishTags(tags.value.filterNot { it.id == id })
        publish(notes.value.map { it.copy(tags = it.tags.filterNot { tag -> tag.id == id }) })
    }

    private fun publishTags(updated: List<Tag>) {
        val sorted = updated.sortedBy { it.name.lowercase() }
        tags.value = sorted
        persistBrowserTags(sorted)
    }
}
