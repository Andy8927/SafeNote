package com.safenote.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class SharedCommonTest {

    @Test
    fun example() {
        assertEquals(3, 1 + 2)
    }

    @Test
    fun repositoryCreatesAndUpdatesNotes() = runBlocking {
        val repository = InMemoryNoteRepository()

        val created = repository.create("Học Kotlin", "Ôn lại Compose Multiplatform")
        assertEquals("Học Kotlin", repository.getById(created.id)?.title)

        repository.update(created.id, "Học Kotlin nâng cao", "Ôn lại state và navigation")
        val updated = repository.getById(created.id)
        assertEquals("Học Kotlin nâng cao", updated?.title)
        assertEquals("Ôn lại state và navigation", updated?.content)
        assertEquals(1, repository.observeAll().first().size)
    }
}
