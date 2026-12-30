package com.safenote.app

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.safenote.app.data.local.SafeNoteDatabase
import com.safenote.app.data.repository.RoomNoteRepository

actual fun createNoteRepository(platformContext: Any?): SafeNoteRepository {
    val context = requireNotNull(platformContext as? Context) {
        "Android Context is required to create the Room database"
    }.applicationContext
    return RoomNoteRepository(
        createSafeNoteDatabase(context),
        AndroidImageStore(context),
    )
}

fun createSafeNoteDatabase(context: Context): SafeNoteDatabase {
    val appContext = context.applicationContext
    val databaseFile = appContext.getDatabasePath("safenote.db")
    return Room.databaseBuilder<SafeNoteDatabase>(
        context = appContext,
        name = databaseFile.absolutePath,
    ).setDriver(BundledSQLiteDriver()).build()
}
