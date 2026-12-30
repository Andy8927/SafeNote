package com.safenote.app

expect fun loadBrowserNotes(): List<Note>
expect fun persistBrowserNotes(notes: List<Note>)
expect fun loadBrowserTags(): List<Tag>
expect fun persistBrowserTags(tags: List<Tag>)
