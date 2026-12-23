package com.safenote.app

data class Note(
    val id: Long,
    val title: String,
    val content: String,
    val updatedAt: Long,
)
