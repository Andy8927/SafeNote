package com.safenote.app

const val TRASH_RETENTION_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L

data class Note(
    val id: Long = 0,
    val title: String,
    val content: String,
    val imagePath: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val tags: List<Tag> = emptyList(),
    val showImage: Boolean = true,
    val deletedAt: Long? = null,
)
