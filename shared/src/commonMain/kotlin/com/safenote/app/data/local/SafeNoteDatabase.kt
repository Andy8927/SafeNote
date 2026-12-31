package com.safenote.app.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.safenote.app.data.local.dao.NoteDao
import com.safenote.app.data.local.dao.NoteTagDao
import com.safenote.app.data.local.dao.TagDao
import com.safenote.app.data.local.entity.NoteEntity
import com.safenote.app.data.local.entity.NoteTagEntity
import com.safenote.app.data.local.entity.TagEntity

@Database(
    entities = [
        NoteEntity::class,
        TagEntity::class,
        NoteTagEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@ConstructedBy(SafeNoteDatabaseConstructor::class)
abstract class SafeNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun noteTagDao(): NoteTagDao
}

@Suppress("KotlinNoActualForExpect", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object SafeNoteDatabaseConstructor :
    RoomDatabaseConstructor<SafeNoteDatabase> {
    override fun initialize(): SafeNoteDatabase
}
