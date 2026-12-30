package com.safenote.app

data class BackupPreview(
    val noteCount: Int,
    val tagCount: Int,
    val missingImageCount: Int = 0,
)

interface BackupService {
    suspend fun export(targetUri: String): BackupPreview
}