package com.safenote.app

import android.os.Build
import android.net.Uri
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import java.io.File
import android.graphics.BitmapFactory

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

actual fun nowMillis(): Long = System.currentTimeMillis()

actual val supportsImageAttachments: Boolean = true

@Composable
actual fun ImagePickerButton(onImageSelected: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    runCatching { AndroidImageStore(context).importImage(uri.toString()) }
                        .onSuccess(onImageSelected)
                }
            }
        },
    )

    Button(onClick = { picker.launch("image/*") }) {
        Text("Chọn ảnh")
    }
}

@Composable
actual fun ImagePreview(source: String, modifier: Modifier) {
    val uri = remember(source) {
        if (source.startsWith("/")) Uri.fromFile(File(source)) else Uri.parse(source)
    }
    val aspectRatio = remember(source) {
        val file = if (source.startsWith("/")) File(source) else null
        if (file != null && file.exists()) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.outWidth.toFloat() / options.outHeight.toFloat()
            } else {
                4f / 3f
            }
        } else {
            4f / 3f
        }
    }
    AndroidView(
        modifier = modifier.aspectRatio(aspectRatio),
        factory = { context ->
            ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE }
        },
        update = { imageView -> imageView.setImageURI(uri) },
    )
}
