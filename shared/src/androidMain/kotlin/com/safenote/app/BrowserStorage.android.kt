package com.safenote.app

/** Browser storage is not used on Android; Android persists notes through Room. */
actual fun loadBrowserNotes(): List<Note> = emptyList()

actual fun persistBrowserNotes(notes: List<Note>) = Unit

actual fun loadBrowserTags(): List<Tag> = emptyList()

actual fun persistBrowserTags(tags: List<Tag>) = Unit
