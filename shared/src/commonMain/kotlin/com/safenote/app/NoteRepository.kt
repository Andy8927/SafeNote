package com.safenote.app

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface NoteRepository {
    fun observeAll(): Flow<List<Note>>
    suspend fun getById(id: Long): Note?
    suspend fun create(title: String, content: String, imagePath: String? = null): Note
    suspend fun update(id: Long, title: String, content: String, imagePath: String? = null): Note?
}

/** Platform storage contract; Android will copy and resize the selected image here. */
interface ImageStore {
    suspend fun importImage(sourceUri: String): String
    suspend fun read(path: String): ByteArray
    suspend fun delete(path: String)
}

/** Temporary adapter for the first UI slice; Room can implement NoteRepository later. */
class InMemoryNoteRepository : NoteRepository {
    private val notes = mutableListOf<Note>()
    private val notesState = MutableStateFlow<List<Note>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<Note>> = notesState.asStateFlow()

    override suspend fun getById(id: Long): Note? = notes.firstOrNull { it.id == id }

    override suspend fun create(title: String, content: String, imagePath: String?): Note {
        val note = Note(
            id = nextId,
            title = title,
            content = content,
            imagePath = imagePath,
            createdAt = nextId,
            updatedAt = nextId++,
        )
        notes += note
        publish()
        return note
    }

    override suspend fun update(id: Long, title: String, content: String, imagePath: String?): Note? {
        val index = notes.indexOfFirst { it.id == id }
        if (index == -1) return null
        return Note(
            id = id,
            title = title,
            content = content,
            imagePath = imagePath,
            createdAt = notes[index].createdAt,
            updatedAt = nextId++,
        ).also {
            notes[index] = it
            publish()
        }
    }

    private fun publish() {
        notesState.value = notes.sortedByDescending { it.updatedAt }
    }
}
