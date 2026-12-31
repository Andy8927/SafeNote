package com.safenote.app

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface NoteRepository {
    fun observeAll(): Flow<List<Note>>
    suspend fun getById(id: Long): Note?
    suspend fun create(title: String, content: String, imagePath: String? = null, tags: List<Tag> = emptyList(), showImage: Boolean = true): Note
    suspend fun update(
        id: Long,
        title: String,
        content: String,
        imagePath: String? = null,
        tags: List<Tag> = emptyList(),
        showImage: Boolean = true,
    ): Note?
    suspend fun deleteNote(id: Long)
    suspend fun deleteManyNotes(ids: Set<Long>)
}

interface TagRepository {
    fun observeTags(): Flow<List<Tag>>
    suspend fun createTag(name: String, color: String): Tag
    suspend fun updateTag(id: Long, name: String, color: String): Tag?
    suspend fun deleteTag(id: Long)
}

interface SafeNoteRepository : NoteRepository, TagRepository

interface ImageStore {
    suspend fun importImage(sourceUri: String): String
    suspend fun read(path: String): ByteArray
    suspend fun delete(path: String)
}

/** Temporary repository used by previews and unit tests. */
class InMemoryNoteRepository : SafeNoteRepository {
    private val notes = mutableListOf<Note>()
    private val tags = mutableListOf<Tag>()
    private val notesState = MutableStateFlow<List<Note>>(emptyList())
    private val tagsState = MutableStateFlow<List<Tag>>(emptyList())
    private var nextNoteId = 1L
    private var nextTagId = 1L

    override fun observeAll(): Flow<List<Note>> = notesState.asStateFlow()
    override fun observeTags(): Flow<List<Tag>> = tagsState.asStateFlow()

    override suspend fun getById(id: Long): Note? = notes.firstOrNull { it.id == id }

    override suspend fun create(
        title: String,
        content: String,
        imagePath: String?,
        tags: List<Tag>,
        showImage: Boolean,
    ): Note {
        val now = nowMillis()
        val note = Note(nextNoteId++, title, content, imagePath, now, now, tags, showImage)
        notes += note
        publishNotes()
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
        val index = notes.indexOfFirst { it.id == id }
        if (index == -1) return null
        val updated = notes[index].copy(
            title = title,
            content = content,
            imagePath = imagePath,
            tags = tags,
            showImage = showImage,
            updatedAt = nowMillis(),
        )
        notes[index] = updated
        publishNotes()
        return updated
    }

    override suspend fun deleteNote(id: Long) {
        val removed = notes.firstOrNull { it.id == id } ?: return
        notes.removeAll { it.id == id }
        publishNotes()
    }

    override suspend fun deleteManyNotes(ids: Set<Long>) {
        notes.removeAll { it.id in ids }
        publishNotes()
    }

    override suspend fun createTag(name: String, color: String): Tag {
        val trimmed = name.trim()
        val existing = tags.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing
        val tag = Tag(nextTagId++, trimmed, color)
        tags += tag
        publishTags()
        return tag
    }

    override suspend fun updateTag(id: Long, name: String, color: String): Tag? {
        val index = tags.indexOfFirst { it.id == id }
        if (index == -1) return null
        val trimmed = name.trim()
        if (tags.any { it.id != id && it.name.equals(trimmed, ignoreCase = true) }) return null
        val updated = Tag(id, trimmed, color)
        tags[index] = updated
        for (i in notes.indices) {
            val note = notes[i]
            notes[i] = note.copy(tags = note.tags.map { if (it.id == id) updated else it })
        }
        publishTags()
        publishNotes()
        return updated
    }

    override suspend fun deleteTag(id: Long) {
        tags.removeAll { it.id == id }
        for (i in notes.indices) {
            val note = notes[i]
            notes[i] = note.copy(tags = note.tags.filterNot { it.id == id })
        }
        publishTags()
        publishNotes()
    }

    private fun publishNotes() {
        notesState.value = notes.sortedByDescending { it.updatedAt }
    }

    private fun publishTags() {
        tagsState.value = tags.sortedBy { it.name.lowercase() }
    }
}
