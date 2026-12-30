package com.safenote.app

expect fun loadBrowserNotes(): List<Note>
expect fun persistBrowserNotes(notes: List<Note>)
