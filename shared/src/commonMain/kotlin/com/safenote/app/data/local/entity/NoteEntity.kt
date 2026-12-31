package com.safenote.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [Index("updatedAt")],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,
    val content: String,
    val imagePath: String?,
    val searchText: String,
    val createdAt: Long,
    val updatedAt: Long,
    val showImage: Boolean = true,
    val deletedAt: Long? = null,
)