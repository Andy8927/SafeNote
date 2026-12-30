package com.safenote.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.room3.withWriteTransaction
import com.safenote.app.data.local.SafeNoteDatabase
import com.safenote.app.data.local.entity.NoteEntity
import com.safenote.app.data.local.entity.NoteTagEntity
import com.safenote.app.data.local.entity.TagEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private data class BackupTag(
    val id: Long,
    val name: String,
    val color: String,
)

private data class BackupImage(
    val base64: String,
)

private data class BackupNote(
    val id: Long,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val tagIds: List<Long>,
    val image: BackupImage?,
)

private data class ParsedBackup(
    val exportedAt: Long,
    val tags: List<BackupTag>,
    val notes: List<BackupNote>,
)

class AndroidBackupService(
    private val context: Context,
    private val repository: SafeNoteRepository,
    private val imageStore: ImageStore,
    private val database: SafeNoteDatabase,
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
                    put(JSONObject().apply {
                        put("id", tag.id)
                        put("name", tag.name)
                        put("color", tag.color)
                    })
                }
            })
            put("notes", JSONArray().apply {
                notes.forEach { note ->
                    put(JSONObject().apply {
                        put("id", note.id)
                        put("title", note.title)
                        put("content", note.content)
                        put("createdAt", note.createdAt)
                        put("updatedAt", note.updatedAt)
                        put("tagIds", JSONArray(note.tags.map { it.id }))

                        val imagePath = note.imagePath
                        if (imagePath != null) {
                            val imageFile = File(imagePath)
                            if (imageFile.exists()) {
                                val bytes = imageStore.read(imagePath)
                                put("image", JSONObject().apply {
                                    put("fileName", imageFile.name)
                                    put(
                                        "base64",
                                        Base64.encodeToString(bytes, Base64.NO_WRAP),
                                    )
                                })
                            } else {
                                missingImageCount++
                            }
                        }
                    })
                }
            })
        }

        context.contentResolver.openOutputStream(Uri.parse(targetUri))
            ?.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
            ?: error("Không thể mở vị trí lưu file")

        val exportedAt = root.optLong("exportedAt")
        return BackupPreview(
            noteCount = notes.size,
            tagCount = tags.size,
            exportedAt = exportedAt,
            missingImageCount = missingImageCount,
        )
    }

    override suspend fun inspect(sourceUri: String): BackupPreview {
        val parsed = parseAndValidate(sourceUri)
        return BackupPreview(
            noteCount = parsed.notes.size,
            tagCount = parsed.tags.size,
            exportedAt = parsed.exportedAt,
        )
    }

    override suspend fun restore(sourceUri: String): BackupPreview {
        val parsed = parseAndValidate(sourceUri)
        val createdFiles = mutableListOf<File>()
        val oldImagePaths = repository.observeAll().first()
            .mapNotNull { it.imagePath }

        try {
            val restoredImages = mutableMapOf<Long, String>()

            parsed.notes.forEach { note ->
                val image = note.image ?: return@forEach
                val bytes = decodeBase64Image(image.base64)
                val imageDirectory = File(context.filesDir, "images").apply { mkdirs() }
                val newFile = File(imageDirectory, "${UUID.randomUUID()}.jpg")
                FileOutputStream(newFile).use { it.write(bytes) }
                createdFiles.add(newFile)
                restoredImages[note.id] = newFile.absolutePath
            }

            database.withWriteTransaction {
                database.clearAllTables()

                val tagIdMap = mutableMapOf<Long, Long>()
                parsed.tags.forEach { tag ->
                    val insertedId = database.tagDao().insert(
                        TagEntity(
                            id = tag.id,
                            name = tag.name,
                            nameKey = tag.name.trim().lowercase(),
                            color = tag.color,
                        ),
                    )
                    tagIdMap[tag.id] = insertedId
                }

                parsed.notes.forEach { note ->
                    val insertedId = database.noteDao().insert(
                        NoteEntity(
                            id = note.id,
                            title = note.title,
                            content = note.content,
                            imagePath = restoredImages[note.id],
                            searchText = "${note.title}\n${note.content}".lowercase(),
                            createdAt = note.createdAt,
                            updatedAt = note.updatedAt,
                        ),
                    )

                    val links = note.tagIds.map { tagId ->
                        NoteTagEntity(
                            noteId = insertedId,
                            tagId = tagIdMap[tagId] ?: error("Thẻ khôi phục không tồn tại"),
                        )
                    }
                    if (links.isNotEmpty()) database.noteTagDao().insertAll(links)
                }
            }

            oldImagePaths.forEach { path ->
                File(path).takeIf { it.exists() }?.delete()
            }
        } catch (error: Exception) {
            createdFiles.forEach { it.delete() }
            throw error
        }

        return BackupPreview(
            noteCount = parsed.notes.size,
            tagCount = parsed.tags.size,
            exportedAt = parsed.exportedAt,
        )
    }

    private fun parseAndValidate(sourceUri: String): ParsedBackup {
        val uri = Uri.parse(sourceUri)
        val length = context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?.use { it.length }
            ?: -1L
        if (length > 100L * 1024 * 1024) error("File sao lưu vượt quá 100 MB")

        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Không thể đọc file sao lưu")

        val json = try {
            JSONObject(text)
        } catch (_: Exception) {
            error("File không phải JSON hợp lệ")
        }

        val version = json.optInt("version", -1)
        if (version > 1) error("UNSUPPORTED_BACKUP_VERSION")
        if (version != 1) error("INVALID_BACKUP")
        if (!json.has("exportedAt")) error("Thiếu exportedAt")
        if (!json.has("tags")) error("Thiếu tags")
        if (!json.has("notes")) error("Thiếu notes")

        val exportedAt = json.optLong("exportedAt", -1)
        if (exportedAt <= 0) error("exportedAt không hợp lệ")

        val tagsJson = json.optJSONArray("tags") ?: error("tags không hợp lệ")
        val tagIds = mutableSetOf<Long>()
        val tagNames = mutableSetOf<String>()
        val tags = mutableListOf<BackupTag>()

        for (index in 0 until tagsJson.length()) {
            val tagJson = tagsJson.optJSONObject(index)
                ?: error("Dữ liệu thẻ không hợp lệ")
            val id = tagJson.optLong("id", -1)
            val name = tagJson.optString("name").trim()
            val color = tagJson.optString("color")

            if (id <= 0) error("ID thẻ không hợp lệ")
            if (!tagIds.add(id)) error("ID thẻ bị trùng")
            if (name.length !in 1..30) error("Tên thẻ phải từ 1 đến 30 ký tự")

            val nameKey = name.lowercase()
            if (!tagNames.add(nameKey)) error("Tên thẻ bị trùng")
            if (!Regex("^#[0-9A-Fa-f]{6}$").matches(color)) {
                error("Màu thẻ không hợp lệ")
            }

            tags.add(BackupTag(id, name, color))
        }

        val notesJson = json.optJSONArray("notes") ?: error("notes không hợp lệ")
        val noteIds = mutableSetOf<Long>()
        val notes = mutableListOf<BackupNote>()

        for (index in 0 until notesJson.length()) {
            val noteJson = notesJson.optJSONObject(index)
                ?: error("Dữ liệu ghi chú không hợp lệ")
            val id = noteJson.optLong("id", -1)
            val title = noteJson.optString("title").trim()
            val content = noteJson.optString("content")

            if (id <= 0) error("ID ghi chú không hợp lệ")
            if (!noteIds.add(id)) error("ID ghi chú bị trùng")
            if (title.length > 200) error("Tiêu đề vượt quá 200 ký tự")
            if (content.length > 20_000) error("Nội dung vượt quá 20.000 ký tự")

            val createdAt = noteJson.optLong("createdAt", -1)
            val updatedAt = noteJson.optLong("updatedAt", -1)
            if (createdAt <= 0 || updatedAt <= 0) {
                error("createdAt hoặc updatedAt không hợp lệ")
            }

            val tagIdsJson = noteJson.optJSONArray("tagIds")
                ?: error("Thiếu tagIds")
            val noteTagIds = mutableSetOf<Long>()
            val orderedTagIds = mutableListOf<Long>()
            for (tagIndex in 0 until tagIdsJson.length()) {
                val tagId = tagIdsJson.optLong(tagIndex, -1)
                if (!tagIds.contains(tagId)) error("Ghi chú tham chiếu thẻ không tồn tại")
                if (!noteTagIds.add(tagId)) error("Ghi chú có tagIds trùng")
                orderedTagIds.add(tagId)
            }

            val imageJson = if (noteJson.has("image") && !noteJson.isNull("image")) {
                noteJson.optJSONObject("image") ?: error("Ảnh không hợp lệ")
            } else {
                null
            }

            val image = if (imageJson == null) {
                null
            } else {
                val base64 = imageJson.optString("base64")
                if (base64.isBlank()) error("Ảnh thiếu base64")
                decodeBase64Image(base64)
                BackupImage(base64)
            }

            if (title.isBlank() && content.isBlank() && image == null) {
                error("Ghi chú trống")
            }

            notes.add(
                BackupNote(
                    id = id,
                    title = title,
                    content = content,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    tagIds = orderedTagIds,
                    image = image,
                ),
            )
        }

        return ParsedBackup(exportedAt, tags, notes)
    }

    private fun decodeBase64Image(base64: String): ByteArray {
        val bytes = try {
            Base64.decode(base64, Base64.NO_WRAP)
        } catch (_: Exception) {
            error("Base64 ảnh không hợp lệ")
        }

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outMimeType == null || options.outWidth <= 0 || options.outHeight <= 0) {
            error("Ảnh không hợp lệ")
        }
        return bytes
    }
}
