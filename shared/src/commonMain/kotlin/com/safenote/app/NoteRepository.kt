package com.safenote.app

interface NoteRepository {
    fun getAll(): List<Note>
    fun getById(id: Long): Note?
    fun create(title: String, content: String, imagePath: String? = null): Note
    fun update(id: Long, title: String, content: String, imagePath: String? = null): Note?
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
    private var nextId = 1L

    override fun getAll(): List<Note> = notes.sortedByDescending { it.updatedAt }

    override fun getById(id: Long): Note? = notes.firstOrNull { it.id == id }

    override fun create(title: String, content: String, imagePath: String?): Note {
        val note = Note(
            id = nextId,
            title = title,
            content = content,
            imagePath = imagePath,
            createdAt = nextId,
            updatedAt = nextId++,
        )
        notes += note
        return note
    }

    override fun update(id: Long, title: String, content: String, imagePath: String?): Note? {
        val index = notes.indexOfFirst { it.id == id }
        if (index == -1) return null
        return Note(
            id = id,
            title = title,
            content = content,
            imagePath = imagePath,
            createdAt = notes[index].createdAt,
            updatedAt = nextId++,
        ).also { notes[index] = it }
    }
}
