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

    @Test
    fun repositoryManagesTagsManyToMany() = runBlocking {
        val repository = InMemoryNoteRepository()

        val work = repository.createTag("Work", "#6750A4")
        val urgent = repository.createTag("Urgent", "#B3261E")
        assertEquals(2, repository.observeTags().first().size)

        val note1 = repository.create("Task 1", "Finish report", tags = listOf(work, urgent))
        val note2 = repository.create("Task 2", "Review PR", tags = listOf(work))
        assertEquals(listOf(work, urgent), repository.getById(note1.id)?.tags)
        assertEquals(listOf(work), repository.getById(note2.id)?.tags)

        val renamed = repository.updateTag(work.id, "Office", "#0061A4")
        assertEquals("Office", renamed?.name)
        assertEquals(listOf("Office", "Urgent"), repository.getById(note1.id)?.tags?.map { it.name })
        assertEquals(listOf("Office"), repository.getById(note2.id)?.tags?.map { it.name })

        repository.deleteTag(urgent.id)
        assertEquals(1, repository.observeTags().first().size)
        assertEquals(listOf("Office"), repository.getById(note1.id)?.tags?.map { it.name })
    }
}
