package com.safenote.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.collections.associateBy
import kotlin.collections.map

class AndroidBackupService(
    private val context: Context,
    private val repository: SafeNoteRepository,
    private val imageStore: ImageStore,
) : BackupService {

    override suspend fun export(targetUri: String): BackupPreview {
        val tags = repository.observeTags().first()
        val notes = repository.observeAll().first()
        var missingImageCount = 0

        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", nowMillis())
            put("tags", JSONArray().apply {
                tags.forEach { tag ->
                    put(
                        JSONObject().apply {
                            put("id", tag.id)
                            put("name", tag.name)
                            put("color", tag.color)
                        }
                    )
                }
            })
            put("notes", JSONArray().apply {
                notes.forEach { note ->
                    put(
                        JSONObject().apply {
                            put("id", note.id)
                            put("title", note.title)
                            put("content", note.content)
                            put("createdAt", note.createdAt)
                            put("updatedAt", note.updatedAt)
                            put("tagIds", JSONArray(note.tags.map { it.id }))

                            if (note.imagePath != null) {
                                val imageFile = File(note.imagePath)

                                if (imageFile.exists()) {
                                    val bytes = imageStore.read(note.imagePath)
                                    put(
                                        "image",
                                        JSONObject().apply {
                                            put("fileName", imageFile.name)
                                            put(
                                                "base64",
                                                Base64.encodeToString(
                                                    bytes,
                                                    Base64.NO_WRAP,
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    missingImageCount++
                                }
                            }
                        }
                    )
                }
            })
        }

        context.contentResolver.openOutputStream(Uri.parse(targetUri))
            ?.use { output ->
                output.write(
                    root.toString(2).toByteArray(Charsets.UTF_8),
                )
            }
            ?: error("Không thể mở vị trí lưu file")

        return BackupPreview(
            noteCount = notes.size,
            tagCount = tags.size,
            missingImageCount = missingImageCount,
        )
    }
}