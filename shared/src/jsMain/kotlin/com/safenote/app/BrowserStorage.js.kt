package com.safenote.app

import kotlin.js.Date
import web.storage.localStorage

private const val IDS_KEY = "safenote.note.ids"
private const val PREFIX = "safenote.note."
private const val TAG_IDS_KEY = "safenote.tag.ids"
private const val TAG_PREFIX = "safenote.tag."

actual fun loadBrowserNotes(): List<Note> {
    val tagsById = loadBrowserTags().associateBy { it.id }
    val ids = localStorage.getItem(IDS_KEY)?.split(',').orEmpty().filter { it.isNotBlank() }
    return ids.mapNotNull { idText ->
        val id = idText.toLongOrNull() ?: return@mapNotNull null
        val title = localStorage.getItem("$PREFIX$id.title") ?: return@mapNotNull null
        Note(
            id = id,
            title = title,
            content = localStorage.getItem("$PREFIX$id.content").orEmpty(),
            imagePath = localStorage.getItem("$PREFIX$id.image")?.takeIf { it.isNotBlank() },
            createdAt = localStorage.getItem("$PREFIX$id.created")?.toLongOrNull() ?: Date().getTime().toLong(),
            updatedAt = localStorage.getItem("$PREFIX$id.updated")?.toLongOrNull() ?: 0,
            tags = localStorage.getItem("$PREFIX$id.tags").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.mapNotNull(tagsById::get),
            showImage = localStorage.getItem("$PREFIX$id.showImage") != "false",
            deletedAt = localStorage.getItem("$PREFIX$id.deletedAt")?.toLongOrNull(),
        )
    }.sortedByDescending { it.updatedAt }
}

actual fun persistBrowserNotes(notes: List<Note>) {
    localStorage.setItem(IDS_KEY, notes.joinToString(",") { it.id.toString() })
    notes.forEach { note ->
        localStorage.setItem("$PREFIX${note.id}.title", note.title)
        localStorage.setItem("$PREFIX${note.id}.content", note.content)
        val image = note.imagePath
        if (image != null) {
            localStorage.setItem("$PREFIX${note.id}.image", image)
        } else {
            localStorage.removeItem("$PREFIX${note.id}.image")
        }
        localStorage.setItem("$PREFIX${note.id}.created", note.createdAt.toString())
        localStorage.setItem("$PREFIX${note.id}.updated", note.updatedAt.toString())
        localStorage.setItem("$PREFIX${note.id}.tags", note.tags.joinToString(",") { it.id.toString() })
        localStorage.setItem("$PREFIX${note.id}.showImage", note.showImage.toString())
        val deletedAt = note.deletedAt
        if (deletedAt != null) {
            localStorage.setItem("$PREFIX${note.id}.deletedAt", deletedAt.toString())
        } else {
            localStorage.removeItem("$PREFIX${note.id}.deletedAt")
        }
    }
}

actual fun loadBrowserTags(): List<Tag> {
    val ids = localStorage.getItem(TAG_IDS_KEY)?.split(',').orEmpty().filter { it.isNotBlank() }
    return ids.mapNotNull { idText ->
        val id = idText.toLongOrNull() ?: return@mapNotNull null
        val name = localStorage.getItem("$TAG_PREFIX$id.name") ?: return@mapNotNull null
        Tag(id, name, localStorage.getItem("$TAG_PREFIX$id.color") ?: "#6750A4")
    }.sortedBy { it.name.lowercase() }
}

actual fun persistBrowserTags(tags: List<Tag>) {
    localStorage.setItem(TAG_IDS_KEY, tags.joinToString(",") { it.id.toString() })
    tags.forEach { tag ->
        localStorage.setItem("$TAG_PREFIX${tag.id}.name", tag.name)
        localStorage.setItem("$TAG_PREFIX${tag.id}.color", tag.color)
    }
}
