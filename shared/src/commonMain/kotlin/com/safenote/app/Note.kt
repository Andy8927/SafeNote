package com.safenote.app

data class Note(
    val id: Long = 0,
    val title: String,
    val content: String,
    val imagePath: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val tags: List<Tag> = emptyList(),
    val showImage: Boolean = true,
)
