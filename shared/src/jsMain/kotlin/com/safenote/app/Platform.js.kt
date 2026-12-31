package com.safenote.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.js.Date
import org.jetbrains.skia.Image as SkiaImage
import web.dom.document
import web.events.EventHandler
import web.file.FileReader
import web.html.HTMLInputElement
import web.navigator.navigator

class JsPlatform: Platform {
    private val userAgent = navigator.userAgent
    private val browserList = listOf("Chrome", "Firefox", "Safari", "Edge")

    override val name: String = userAgent.findAnyOf(browserList, ignoreCase = true)
            ?.let { (startIndex) -> userAgent.substring(startIndex).substringBefore(" ") }
            ?: "Unknown"
}

actual fun getPlatform(): Platform = JsPlatform()

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

actual fun nowMillis(): Long = Date().getTime().toLong()

actual val supportsImageAttachments: Boolean = true

@Composable
actual fun ImagePickerButton(
    onImageSelected: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    Button(
        onClick = {
            val input = document.createElement("input") as HTMLInputElement
            input.setAttribute("type", "file")
            input.setAttribute("accept", "image/*")
            input.onchange = EventHandler {
                val file = input.files?.item(0) ?: return@EventHandler
                val reader = FileReader()
                reader.onload = EventHandler {
                    val dataUrl = reader.result?.toString()
                    if (!dataUrl.isNullOrBlank()) {
                        onImageSelected(dataUrl)
                    }
                }
                reader.readAsDataURL(file)
            }
            input.click()
        },
    ) { content() }
}

@OptIn(ExperimentalEncodingApi::class)
@Composable
actual fun ImagePreview(source: String, modifier: Modifier) {
    val bitmap = remember(source) {
        runCatching {
            val base64 = source.substringAfter("base64,", "")
            if (base64.isBlank()) return@runCatching null
            val bytes = Base64.decode(base64)
            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Text("Không thể hiển thị ảnh")
    }
}
