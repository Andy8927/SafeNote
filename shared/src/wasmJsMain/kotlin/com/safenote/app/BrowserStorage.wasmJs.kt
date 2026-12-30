package com.safenote.app

import kotlin.js.Date
import web.storage.localStorage

private const val IDS_KEY = "safenote.note.ids"
private const val PREFIX = "safenote.note."

actual fun loadBrowserNotes(): List<Note> {
    val ids = localStorage.getItem(IDS_KEY)?.split(',').orEmpty().filter { it.isNotBlank() }
    return ids.mapNotNull { idText ->
        val id = idText.toLongOrNull() ?: return@mapNotNull null
        val title = localStorage.getItem("$PREFIX$id.title") ?: return@mapNotNull null
        Note(
            id = id,
            title = title,
            content = localStorage.getItem("$PREFIX$id.content").orEmpty(),
            imagePath = localStorage.getItem("$PREFIX$id.image"),
            createdAt = localStorage.getItem("$PREFIX$id.created")?.toLongOrNull() ?: Date().getTime().toLong(),
            updatedAt = localStorage.getItem("$PREFIX$id.updated")?.toLongOrNull() ?: 0,
        )
    }.sortedByDescending { it.updatedAt }
}

actual fun persistBrowserNotes(notes: List<Note>) {
    localStorage.setItem(IDS_KEY, notes.joinToString(",") { it.id.toString() })
    notes.forEach { note ->
        localStorage.setItem("$PREFIX${note.id}.title", note.title)
        localStorage.setItem("$PREFIX${note.id}.content", note.content)
        localStorage.setItem("$PREFIX${note.id}.image", note.imagePath.orEmpty())
        localStorage.setItem("$PREFIX${note.id}.created", note.createdAt.toString())
        localStorage.setItem("$PREFIX${note.id}.updated", note.updatedAt.toString())
    }
}
