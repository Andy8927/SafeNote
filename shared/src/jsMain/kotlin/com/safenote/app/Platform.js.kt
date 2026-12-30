package com.safenote.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.js.Date
import web.navigator.navigator

class JsPlatform: Platform {
    private val userAgent = navigator.userAgent
    private val browserList = listOf("Chrome", "Firefox", "Safari", "Edge")

    override val name: String = userAgent.findAnyOf(browserList, ignoreCase = true)
            ?.let { (startIndex) -> userAgent.substring(startIndex).substringBefore(" ") }
            ?: "Unknown"
}

actual fun getPlatform(): Platform = JsPlatform()

actual fun nowMillis(): Long = Date().getTime().toLong()

actual val supportsImageAttachments: Boolean = false

@Composable
actual fun ImagePickerButton(onImageSelected: (String) -> Unit) = Unit

@Composable
actual fun ImagePreview(source: String, modifier: Modifier) {
    Text("Ảnh đính kèm chỉ hỗ trợ trên Android")
}
