package com.safenote.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AndroidImageStore(private val context: Context) : ImageStore {
    override suspend fun importImage(sourceUri: String): String {
        val source = Uri.parse(sourceUri)
        val mimeType = context.contentResolver.getType(source)
        require(mimeType in setOf("image/jpeg", "image/png", "image/webp")) {
            "Định dạng ảnh không được hỗ trợ"
        }
        val sourceSize = context.contentResolver.openAssetFileDescriptor(source, "r")?.length ?: -1
        require(sourceSize < 0 || sourceSize <= 10L * 1024 * 1024) {
            "Ảnh vượt quá giới hạn 10 MB"
        }
        val input = requireNotNull(context.contentResolver.openInputStream(source))
        val original = input.use(BitmapFactory::decodeStream)
            ?: error("Không thể đọc ảnh")

        val resized = resize(original, maxEdge = 1600)
        val imageDirectory = File(context.filesDir, "images").apply { mkdirs() }
        val outputFile = File(imageDirectory, "${UUID.randomUUID()}.jpg")

        FileOutputStream(outputFile).use { output ->
            check(resized.compress(Bitmap.CompressFormat.JPEG, 80, output)) {
                "Không thể lưu ảnh"
            }
        }
        if (resized !== original) resized.recycle()
        original.recycle()
        return outputFile.absolutePath
    }

    override suspend fun read(path: String): ByteArray = File(path).readBytes()

    override suspend fun delete(path: String) {
        File(path).delete()
    }

    private fun resize(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longestEdge = maxOf(bitmap.width, bitmap.height)
        if (longestEdge <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longestEdge
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt(),
            (bitmap.height * ratio).toInt(),
            true,
        )
    }
}
