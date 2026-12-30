package com.safenote.app.data.repository

import com.safenote.app.Note
import com.safenote.app.NoteRepository
import com.safenote.app.data.local.SafeNoteDatabase
import com.safenote.app.data.local.entity.NoteEntity
import com.safenote.app.nowMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomNoteRepository(
    private val database: SafeNoteDatabase,
) : NoteRepository {
    private val noteDao = database.noteDao()

    override fun observeAll(): Flow<List<Note>> = noteDao.observeAll().map { entities ->
        entities.map(NoteEntity::toDomain)
    }

    override suspend fun getById(id: Long): Note? = noteDao.getById(id)?.toDomain()

    override suspend fun create(title: String, content: String, imagePath: String?): Note {
        val now = nowMillis()
        val entity = NoteEntity(
            title = title,
            content = content,
            imagePath = imagePath,
            searchText = "$title\n$content".lowercase(),
            createdAt = now,
            updatedAt = now,
        )
        val id = noteDao.insert(entity)
        return entity.copy(id = id).toDomain()
    }

    override suspend fun update(
        id: Long,
        title: String,
        content: String,
        imagePath: String?,
    ): Note? {
        val existing = noteDao.getById(id) ?: return null
        val entity = existing.copy(
            title = title,
            content = content,
            imagePath = imagePath,
            searchText = "$title\n$content".lowercase(),
            updatedAt = nowMillis(),
        )
        noteDao.update(entity)
        return entity.toDomain()
    }
}

private fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    content = content,
    imagePath = imagePath,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
