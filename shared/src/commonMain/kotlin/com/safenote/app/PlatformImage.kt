package com.safenote.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

expect val supportsImageAttachments: Boolean

@Composable
expect fun ImagePickerButton(
    onImageSelected: (String) -> Unit,
    content: @Composable () -> Unit,
)

@Composable
expect fun ImagePreview(source: String, modifier: Modifier = Modifier)
