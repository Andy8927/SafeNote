package com.safenote.app.data.repository

import com.safenote.app.Note
import com.safenote.app.ImageStore
import com.safenote.app.SafeNoteRepository
import com.safenote.app.TRASH_RETENTION_MILLIS
import com.safenote.app.Tag
import com.safenote.app.data.local.SafeNoteDatabase
import com.safenote.app.data.local.entity.NoteEntity
import com.safenote.app.data.local.entity.NoteTagEntity
import com.safenote.app.data.local.entity.TagEntity
import com.safenote.app.nowMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomNoteRepository(
    private val database: SafeNoteDatabase,
    private val imageStore: ImageStore? = null,
) : SafeNoteRepository {
    private val noteDao = database.noteDao()
    private val tagDao = database.tagDao()
    private val noteTagDao = database.noteTagDao()

    override fun observeAll(): Flow<List<Note>> = observeNotes(noteDao.observeAll())

    override fun observeTrash(): Flow<List<Note>> = observeNotes(noteDao.observeTrash())

    private fun observeNotes(source: Flow<List<NoteEntity>>): Flow<List<Note>> = combine(
        source,
        tagDao.observeAll(),
        noteTagDao.observeAll(),
    ) { noteEntities, tagEntities, links ->
        val tagsById = tagEntities.associateBy { it.id }
        val tagsByNoteId = links.groupBy { it.noteId }.mapValues { (_, noteLinks) ->
            noteLinks.mapNotNull { tagsById[it.tagId]?.toDomain() }
        }
        noteEntities.map { it.toDomain(tagsByNoteId[it.id].orEmpty()) }
    }

    override fun observeTags(): Flow<List<Tag>> = tagDao.observeAll().map { tags ->
        tags.map(TagEntity::toDomain)
    }

    override suspend fun getById(id: Long): Note? {
        val entity = noteDao.getById(id) ?: return null
        val tags = noteTagDao.getTagIdsForNote(id).mapNotNull { tagDao.getById(it)?.toDomain() }
        return entity.toDomain(tags)
    }

    override suspend fun create(
        title: String,
        content: String,
        imagePath: String?,
        tags: List<Tag>,
        showImage: Boolean,
    ): Note {
        val now = nowMillis()
        val entity = NoteEntity(
            title = title,
            content = content,
            imagePath = imagePath,
            searchText = "$title\n$content".lowercase(),
            createdAt = now,
            updatedAt = now,
            showImage = showImage,
        )
        val id = noteDao.insert(entity)
        replaceTags(id, tags)
        return entity.copy(id = id).toDomain(tags)
    }

    override suspend fun update(
        id: Long,
        title: String,
        content: String,
        imagePath: String?,
        tags: List<Tag>,
        showImage: Boolean,
    ): Note? {
        val existing = noteDao.getById(id) ?: return null
        val entity = existing.copy(
            title = title,
            content = content,
            imagePath = imagePath,
            searchText = "$title\n$content".lowercase(),
            updatedAt = nowMillis(),
            showImage = showImage,
        )
        noteDao.update(entity)
        if (existing.imagePath != null && existing.imagePath != imagePath) {
            imageStore?.delete(existing.imagePath)
        }
        replaceTags(id, tags)
        return entity.toDomain(tags)
    }

    override suspend fun deleteNote(id: Long) {
        noteDao.updateDeletedAt(id, nowMillis())
    }

    override suspend fun deleteManyNotes(ids: Set<Long>) {
        val now = nowMillis()
        ids.forEach { id ->
            noteDao.updateDeletedAt(id, now)
        }
    }

    override suspend fun restoreNote(id: Long) {
        noteDao.updateDeletedAt(id, null)
    }

    override suspend fun restoreManyNotes(ids: Set<Long>) {
        ids.forEach { id ->
            noteDao.updateDeletedAt(id, null)
        }
    }

    override suspend fun deleteNotePermanently(id: Long) {
        val existing = noteDao.getById(id) ?: return
        noteDao.deleteById(id)
        existing.imagePath?.let { path ->
            imageStore?.delete(path)
        }
    }

    override suspend fun deleteManyNotesPermanently(ids: Set<Long>) {
        ids.forEach { id ->
            deleteNotePermanently(id)
        }
    }

    override suspend fun purgeExpiredTrash(now: Long): Int {
        val expired = noteDao.getExpiredTrash(now - TRASH_RETENTION_MILLIS)
        expired.forEach { entity ->
            noteDao.deleteById(entity.id)
            entity.imagePath?.let { path ->
                imageStore?.delete(path)
            }
        }
        return expired.size
    }

    override suspend fun createTag(name: String, color: String): Tag {
        val trimmed = name.trim()
        val existing = tagDao.getByNameKey(trimmed.lowercase())
        if (existing != null) return existing.toDomain()
        val tag = Tag(name = trimmed, color = color)
        val id = tagDao.insert(tag.toEntity())
        return tag.copy(id = id)
    }

    override suspend fun updateTag(id: Long, name: String, color: String): Tag? {
        val existing = tagDao.getById(id) ?: return null
        val trimmed = name.trim()
        val key = trimmed.lowercase()
        val duplicate = tagDao.getByNameKey(key)
        if (duplicate != null && duplicate.id != id) return null
        val updated = existing.copy(name = trimmed, nameKey = key, color = color)
        tagDao.update(updated)
        return updated.toDomain()
    }

    override suspend fun deleteTag(id: Long) {
        noteTagDao.deleteForTag(id)
        tagDao.deleteById(id)
    }

    private suspend fun replaceTags(noteId: Long, tags: List<Tag>) {
        noteTagDao.deleteForNote(noteId)
        noteTagDao.insertAll(tags.map { NoteTagEntity(noteId = noteId, tagId = it.id) })
    }
}

private fun NoteEntity.toDomain(tags: List<Tag>) = Note(
    id = id,
    title = title,
    content = content,
    imagePath = imagePath,
    createdAt = createdAt,
    updatedAt = updatedAt,
    tags = tags,
    showImage = showImage,
    deletedAt = deletedAt,
)

private fun TagEntity.toDomain() = Tag(id = id, name = name, color = color)

private fun Tag.toEntity() = TagEntity(
    id = id,
    name = name,
    nameKey = name.trim().lowercase(),
    color = color,
)
