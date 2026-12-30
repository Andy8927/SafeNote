package com.safenote.app

data class BackupPreview(
    val noteCount: Int,
    val tagCount: Int,
    val exportedAt: Long,
    val missingImageCount: Int = 0,
)

interface BackupService {
    suspend fun export(targetUri: String): BackupPreview
    suspend fun inspect(sourceUri: String): BackupPreview
    suspend fun restore(sourceUri: String): BackupPreview
}