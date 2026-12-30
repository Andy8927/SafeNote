package com.safenote.app

import com.safenote.app.data.repository.BrowserNoteRepository

actual fun createNoteRepository(platformContext: Any?): SafeNoteRepository = BrowserNoteRepository()
