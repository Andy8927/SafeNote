package com.safenote.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.safenote.app.data.local.entity.NoteTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteTagDao {
    @Query("SELECT * FROM note_tags")
    fun observeAll(): Flow<List<NoteTagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(links: List<NoteTagEntity>)

    @Query("SELECT tagId FROM note_tags WHERE noteId = :noteId")
    suspend fun getTagIdsForNote(noteId: Long): List<Long>

    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: Long): Int

    @Query("DELETE FROM note_tags WHERE tagId = :tagId")
    suspend fun deleteForTag(tagId: Long): Int
}
