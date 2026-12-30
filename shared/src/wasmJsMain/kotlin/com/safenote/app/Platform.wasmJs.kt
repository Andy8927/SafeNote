package com.safenote.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.js.Date

class WasmPlatform: Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

actual fun nowMillis(): Long = Date().getTime().toLong()

actual val supportsImageAttachments: Boolean = false

@Composable
actual fun ImagePickerButton(onImageSelected: (String) -> Unit) = Unit

@Composable
actual fun ImagePreview(source: String, modifier: Modifier) {
    Text("Ảnh đính kèm chỉ hỗ trợ trên Android")
}
