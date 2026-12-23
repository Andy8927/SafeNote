package com.safenote.app

interface NoteRepository {
    fun getAll(): List<Note>
    fun getById(id: Long): Note?
    fun create(title: String, content: String): Note
    fun update(id: Long, title: String, content: String): Note?
}

/** Temporary adapter for the first UI slice; Room can implement NoteRepository later. */
class InMemoryNoteRepository : NoteRepository {
    private val notes = mutableListOf<Note>()
    private var nextId = 1L

    override fun getAll(): List<Note> = notes.sortedByDescending { it.updatedAt }

    override fun getById(id: Long): Note? = notes.firstOrNull { it.id == id }

    override fun create(title: String, content: String): Note {
        val note = Note(nextId, title, content, nextId++)
        notes += note
        return note
    }

    override fun update(id: Long, title: String, content: String): Note? {
        val index = notes.indexOfFirst { it.id == id }
        if (index == -1) return null
        return Note(id, title, content, nextId++).also { notes[index] = it }
    }
}
