package com.safenote.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.jetbrains.compose.resources.painterResource
import safenote.shared.generated.resources.Res
import safenote.shared.generated.resources.arrow_back
import safenote.shared.generated.resources.check
import safenote.shared.generated.resources.image
import safenote.shared.generated.resources.label
import safenote.shared.generated.resources.settings

private sealed interface AppScreen {
    data object Notes : AppScreen
    data class Editor(val noteId: Long?) : AppScreen
    data object Tags : AppScreen
    data object Settings : AppScreen
    data object Trash : AppScreen
}

private fun tagColor(value: String): Color {
    val hex = value.removePrefix("#").let { if (it.length == 6) it else "6750A4" }
    val rgb = hex.toLongOrNull(16) ?: 0x6750A4
    return Color(
        red = ((rgb shr 16) and 0xFF) / 255f,
        green = ((rgb shr 8) and 0xFF) / 255f,
        blue = (rgb and 0xFF) / 255f,
    )
}

@Composable
private fun TagChip(
    tag: Tag,
    horizontalPadding: Dp = 8.dp,
    verticalPadding: Dp = 2.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
) {
    val color = tagColor(tag.color)
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color),
    ) {
        Text(
            text = "#${tag.name}",
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            style = textStyle,
            color = color,
        )
    }
}

const val DEFAULT_PRIMARY_COLOR_HEX = "#6750A4"

fun safeNoteColorScheme(
    isDarkTheme: Boolean,
    primaryColorHex: String = DEFAULT_PRIMARY_COLOR_HEX,
): ColorScheme {
    val base = if (isDarkTheme) darkColorScheme() else lightColorScheme()
    if (!isValidHexColor(primaryColorHex) ||
        primaryColorHex.equals(DEFAULT_PRIMARY_COLOR_HEX, ignoreCase = true)
    ) {
        return base
    }
    val customPrimary = parseHexColor(primaryColorHex)
    val luminance =
        0.299f * customPrimary.red + 0.587f * customPrimary.green + 0.114f * customPrimary.blue
    val onPrimary = if (luminance > 0.55f) Color.Black else Color.White
    return base.copy(
        primary = customPrimary,
        onPrimary = onPrimary,
        primaryContainer = customPrimary
            .copy(alpha = if (isDarkTheme) 0.30f else 0.18f)
            .compositeOver(base.surface),
        onPrimaryContainer = if (isDarkTheme) Color.White else customPrimary,
    )
}

@Composable
fun App(
    repository: SafeNoteRepository,
    appLockService: AppLockService,
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {},
    onLoadRecentColors: () -> List<String> = { emptyList() },
    onSaveRecentColors: (List<String>) -> Unit = {},
    isDarkTheme: Boolean? = null,
    onDarkThemeChange: ((Boolean) -> Unit)? = null,
    primaryColorHex: String? = null,
    onPrimaryColorChange: ((String) -> Unit)? = null,
) {
    var localDarkTheme by remember { mutableStateOf(false) }
    val darkTheme = isDarkTheme ?: localDarkTheme
    val handleDarkThemeChange: (Boolean) -> Unit = { enabled ->
        localDarkTheme = enabled
        onDarkThemeChange?.invoke(enabled)
    }

    var localPrimaryColor by remember { mutableStateOf(DEFAULT_PRIMARY_COLOR_HEX) }
    val currentPrimaryColor = primaryColorHex ?: localPrimaryColor
    val handlePrimaryColorChange: (String) -> Unit = { hex ->
        val normalized = hex.trim().uppercase()
        localPrimaryColor = normalized
        onPrimaryColorChange?.invoke(normalized)
    }

    MaterialTheme(
        colorScheme = safeNoteColorScheme(
            isDarkTheme = darkTheme,
            primaryColorHex = currentPrimaryColor,
        ),
    ) {
        val notes by repository.observeAll().collectAsState(emptyList())
        val trashedNotes by repository.observeTrash().collectAsState(emptyList())
        val tags by repository.observeTags().collectAsState(emptyList())
        var screen by remember { mutableStateOf<AppScreen>(AppScreen.Notes) }
        val scope = rememberCoroutineScope()

        LaunchedEffect(repository) {
            repository.purgeExpiredTrash()
        }

        PlatformBackHandler(enabled = screen != AppScreen.Notes) {
            screen = if (screen == AppScreen.Trash) AppScreen.Settings else AppScreen.Notes
        }

        Surface(modifier = Modifier.fillMaxSize()) {
            when (val currentScreen = screen) {
                AppScreen.Notes -> NotesListScreen(
                    notes = notes,
                    onCreateNote = { screen = AppScreen.Editor(null) },
                    onOpenNote = { screen = AppScreen.Editor(it) },
                    onOpenTags = { screen = AppScreen.Tags },
                    onOpenSettings = { screen = AppScreen.Settings },
                    onDeleteNote = { note ->
                        scope.launch { repository.deleteNote(note.id) }
                    },
                    onDeleteManyNotes = { ids ->
                        scope.launch { repository.deleteManyNotes(ids) }
                    },
                )
                AppScreen.Tags -> TagManagementScreen(
                    tags = tags,
                    onBack = { screen = AppScreen.Notes },
                    onLoadRecentColors = onLoadRecentColors,
                    onSaveRecentColors = onSaveRecentColors,
                    onSave = { id, name, color ->
                        scope.launch {
                            if (id == null) repository.createTag(name, color)
                            else repository.updateTag(id, name, color)
                        }
                    },
                    onDelete = { tag -> scope.launch { repository.deleteTag(tag.id) } },
                )
                is AppScreen.Editor -> NoteEditorScreen(
                    note = currentScreen.noteId?.let { id -> notes.firstOrNull { it.id == id } },
                    availableTags = tags,
                    onBack = { screen = AppScreen.Notes },
                    onSave = { title, content, imagePath, selectedTags, showImage ->
                        scope.launch {
                            if (currentScreen.noteId == null) {
                                repository.create(title, content, imagePath, selectedTags, showImage)
                            } else {
                                repository.update(currentScreen.noteId, title, content, imagePath, selectedTags, showImage)
                            }
                            screen = AppScreen.Notes
                        }
                    },
                )
                AppScreen.Settings -> SettingsScreen(
                    onBack = { screen = AppScreen.Notes },
                    appLockService = appLockService,
                    onBackup = onBackup,
                    onRestore = onRestore,
                    onOpenTrash = { screen = AppScreen.Trash },
                    isDarkTheme = darkTheme,
                    onDarkThemeChange = handleDarkThemeChange,
                    primaryColorHex = currentPrimaryColor,
                    onPrimaryColorChange = handlePrimaryColorChange,
                )
                AppScreen.Trash -> TrashScreen(
                    trashedNotes = trashedNotes,
                    onBack = { screen = AppScreen.Settings },
                    onPurgeExpired = {
                        scope.launch { repository.purgeExpiredTrash() }
                    },
                    onRestoreNote = { note ->
                        scope.launch { repository.restoreNote(note.id) }
                    },
                    onRestoreManyNotes = { ids ->
                        scope.launch { repository.restoreManyNotes(ids) }
                    },
                    onDeletePermanently = { note ->
                        scope.launch { repository.deleteNotePermanently(note.id) }
                    },
                    onDeleteManyPermanently = { ids ->
                        scope.launch { repository.deleteManyNotesPermanently(ids) }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesListScreen(
    notes: List<Note>,
    onCreateNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenTags: () -> Unit,
    onOpenSettings: () -> Unit,
    onDeleteNote: (Note) -> Unit,
    onDeleteManyNotes: (Set<Long>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var noteToDelete by remember { mutableStateOf<Note?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteManyDialog by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
        isSelectionMode = false
    }

    val visibleNotes = notes.filter { note ->
        query.isBlank() || note.title.contains(query, ignoreCase = true) ||
            note.content.contains(query, ignoreCase = true) ||
            note.tags.any { it.name.contains(query, ignoreCase = true) }
    }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            TopAppBar(
                title = {
                    if (isSelectionMode) {
                        Text(
                            "Đã chọn ${selectedIds.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Column {
                            Text("SafeNote", fontWeight = FontWeight.Bold)
                            Text("Ghi chú của bạn", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        TextButton(onClick = {
                            selectedIds = emptySet()
                            isSelectionMode = false
                        }) {
                            Text(
                                "Hủy",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (selectedIds.isNotEmpty()) {
                            IconButton(onClick = { showDeleteManyDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Xóa",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    } else {
                        IconButton(onClick = onOpenTags) {
                            Icon(
                                imageVector = Icons.Outlined.List,
                                contentDescription = "Quản lý thẻ",
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Cài đặt",
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                FloatingActionButton(onClick = onCreateNote) {
                    Text("+", style = MaterialTheme.typography.headlineSmall)
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Tìm kiếm ghi chú") },
                placeholder = { Text("Theo tiêu đề, nội dung hoặc thẻ") },
            )
            Spacer(Modifier.height(20.dp))
            Text(if (query.isBlank()) "Gần đây" else "Kết quả tìm kiếm",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            if (visibleNotes.isEmpty()) EmptyNotesState(query, onCreateNote)
            else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visibleNotes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        isSelected = note.id in selectedIds,
                        isSelectionMode = isSelectionMode,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (note.id in selectedIds) {
                                    selectedIds - note.id
                                } else {
                                    selectedIds + note.id
                                }
                            } else {
                                onOpenNote(note.id)
                            }
                        },
                        onLongClick = {
                            isSelectionMode = true
                            selectedIds = setOf(note.id)
                        },
                        onDeleteClick = {
                            if (!isSelectionMode) noteToDelete = note
                        },
                    )
                }
            }
        }
    }

    noteToDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Xóa ghi chú") },
            text = { Text("Chuyển ghi chú này vào thùng rác? Ghi chú sẽ tự động xóa vĩnh viễn sau 30 ngày.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteNote(note)
                    noteToDelete = null
                }) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text("Hủy")
                }
            },
        )
    }

    if (showDeleteManyDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteManyDialog = false },
            title = { Text("Xóa ghi chú") },
            text = { Text("Chuyển ${selectedIds.size} ghi chú đã chọn vào thùng rác? Ghi chú sẽ tự động xóa vĩnh viễn sau 30 ngày.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteManyNotes(selectedIds)
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showDeleteManyDialog = false
                }) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteManyDialog = false }) {
                    Text("Hủy")
                }
            },
        )
    }

}

@Composable
private fun NoteCard(
    note: Note,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .padding(16.dp),
            ) {
                if (note.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 52.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        note.tags.forEach { tag -> TagChip(tag) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    note.title.ifBlank { "Chưa có tiêu đề" },
                    modifier = Modifier.padding(end = 52.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supportsImageAttachments && note.imagePath != null && note.showImage) {
                    Spacer(Modifier.height(10.dp))
                    ImageAttachmentPreview(note.imagePath)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Đã cập nhật",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .width(28.dp)
                        .height(28.dp)
                        .border(
                            width = 2.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                        )
                        .background(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Text(
                            "✓",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

private fun isValidHexColor(value: String): Boolean =
    Regex("^#[0-9A-Fa-f]{6}$").matches(value)

private fun parseHexColor(value: String): Color {
    if (!isValidHexColor(value)) return Color(0xFFE0E0E0)

    val hex = value.removePrefix("#")
    val red = hex.substring(0, 2).toInt(16)
    val green = hex.substring(2, 4).toInt(16)
    val blue = hex.substring(4, 6).toInt(16)
    return Color(red, green, blue)
}

@Composable
private fun HsvColorPicker(
    hue: Float,
    saturation: Float,
    value: Float,
    onColorChanged: (hue: Float, saturation: Float, value: Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .pointerInput(hue) {
                    fun updateColor(offset: Offset) {
                        val newSaturation = (offset.x / size.width).coerceIn(0f, 1f)
                        val newValue = (1f - offset.y / size.height).coerceIn(0f, 1f)
                        onColorChanged(hue, newSaturation, newValue)
                    }

                    detectTapGestures { updateColor(it) }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        val newSaturation =
                            (change.position.x / size.width).coerceIn(0f, 1f)
                        val newValue =
                            (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        onColorChanged(hue, newSaturation, newValue)
                    }
                }
        ) {
            val hueColor = hsvToComposeColor(hue, 1f, 1f)

            drawRect(hueColor)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, Color.Transparent),
                ),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                ),
            )

            val circleX = saturation * size.width
            val circleY = (1f - value) * size.height
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = Offset(circleX, circleY),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        Canvas(
            modifier = Modifier
                .width(24.dp)
                .fillMaxSize()
                .pointerInput(Unit) {
                    fun updateHue(offset: Offset) {
                        val newHue =
                            ((offset.y / size.height) * 360f).coerceIn(0f, 360f)
                        onColorChanged(newHue, saturation, value)
                    }

                    detectTapGestures { updateHue(it) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val newHue =
                            ((change.position.y / size.height) * 360f)
                                .coerceIn(0f, 360f)
                        onColorChanged(newHue, saturation, value)
                    }
                }
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red,
                    ),
                ),
            )

            val markerY = (hue / 360f) * size.height
            drawRect(
                color = Color.White,
                topLeft = Offset(0f, markerY - 3.dp.toPx()),
                size = Size(size.width, 6.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

private fun hexToHsv(hex: String): Triple<Float, Float, Float> {
    val rgb = parseRgb(hex)
    val red = rgb.first / 255f
    val green = rgb.second / 255f
    val blue = rgb.third / 255f

    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min

    val hue = when {
        delta == 0f -> 0f
        max == red -> (60f * (((green - blue) / delta) % 6f) + 360f) % 360f
        max == green -> 60f * (((blue - red) / delta) + 2f)
        else -> 60f * (((red - green) / delta) + 4f)
    }
    val saturation = if (max == 0f) 0f else delta / max
    return Triple(hue, saturation, max)
}

private fun hsvToComposeColor(hue: Float, saturation: Float, value: Float): Color =
    parseHexColor(hsvToHex(hue, saturation, value))

private fun hsvToHex(hue: Float, saturation: Float, value: Float): String {
    val h = ((hue % 360f) + 360f) % 360f
    val c = value * saturation
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = value - c

    val (red, green, blue) = when (h) {
        in 0f..60f -> Triple(c, x, 0f)
        in 60f..120f -> Triple(x, c, 0f)
        in 120f..180f -> Triple(0f, c, x)
        in 180f..240f -> Triple(0f, x, c)
        in 240f..300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    fun channel(value: Float): String =
        ((value + m) * 255f)
            .toInt()
            .coerceIn(0, 255)
            .toString(16)
            .uppercase()
            .padStart(2, '0')

    return "#${channel(red)}${channel(green)}${channel(blue)}"
}

private fun getNearbyUsedColors(
    selectedColor: String,
    usedTags: List<Tag>,
    limit: Int,
): List<String> {
    val reference = if (isValidHexColor(selectedColor)) {
        parseRgb(selectedColor)
    } else {
        Triple(103, 80, 164)
    }

    return usedTags
        .map { it.color.uppercase() }
        .filter(::isValidHexColor)
        .distinct()
        .sortedBy { usedColor ->
            val rgb = parseRgb(usedColor)
            val redDiff = rgb.first - reference.first
            val greenDiff = rgb.second - reference.second
            val blueDiff = rgb.third - reference.third
            redDiff * redDiff +
                greenDiff * greenDiff +
                blueDiff * blueDiff
        }
        .take(limit)
}

private fun parseRgb(value: String): Triple<Int, Int, Int> {
    val hex = value.removePrefix("#")
    return Triple(
        hex.substring(0, 2).toInt(16),
        hex.substring(2, 4).toInt(16),
        hex.substring(4, 6).toInt(16),
    )
}

@Composable
private fun ImageAttachmentPreview(source: String) {
    var showFullScreen by remember(source) { mutableStateOf(false) }

    ImagePreview(
        source = source,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showFullScreen = true },
    )

    if (showFullScreen) {
        Dialog(
            onDismissRequest = { showFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Box(Modifier.fillMaxSize()) {
                    ImagePreview(source, Modifier.fillMaxSize())
                    TextButton(
                        modifier = Modifier.align(Alignment.TopEnd),
                        onClick = { showFullScreen = false },
                    ) { Text("X") }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotesState(query: String, onCreateNote: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (query.isBlank()) "Chưa có ghi chú nào" else "Không tìm thấy ghi chú",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(if (query.isBlank()) "Bắt đầu lưu lại điều quan trọng của bạn." else "Thử từ khóa khác nhé.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (query.isBlank()) Button(onClick = onCreateNote) { Text("Tạo ghi chú đầu tiên") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorScreen(
    note: Note?,
    availableTags: List<Tag>,
    onBack: () -> Unit,
    onSave: (String, String, String?, List<Tag>, Boolean) -> Unit,
) {
    val editorKey = "editor-${note?.id}-${note?.imagePath.orEmpty()}-${note?.updatedAt ?: 0}"

    var title by remember(editorKey) { mutableStateOf(note?.title.orEmpty()) }
    var content by remember(editorKey) { mutableStateOf(note?.content.orEmpty()) }
    var imagePath by remember(editorKey) { mutableStateOf(note?.imagePath) }
    var showImage by remember(editorKey) { mutableStateOf(note?.showImage ?: true) }
    var selectedTags by remember(editorKey) { mutableStateOf(note?.tags.orEmpty()) }
    var showTagPicker by remember(editorKey) { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(if (note == null) "Ghi chú mới" else "Chỉnh sửa ghi chú")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onSave(title.trim(), content.trim(), imagePath, selectedTags, showImage) },
                        enabled = title.isNotBlank() || content.isNotBlank() || imagePath != null,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Lưu",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Tiêu đề") }, placeholder = { Text("Ví dụ: Việc cần làm hôm nay") })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (supportsImageAttachments) {
                    ImagePickerButton(
                        onImageSelected = {
                            imagePath = it
                            showImage = true
                        },
                        content = {
                            Text(
                                "Chọn ảnh",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                    )
                    if (imagePath != null) {
                        TextButton(onClick = {
                            showImage = !showImage
                        }) {
                            Text(if (showImage) "Ẩn ảnh" else "Hiện ảnh")
                        }
                    }
                }
                Button(onClick = { showTagPicker = !showTagPicker }) {
                    Text(
                        "Gắn thẻ",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (showTagPicker) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Chọn một hoặc nhiều thẻ", style = MaterialTheme.typography.labelLarge)
                    if (availableTags.isEmpty()) Text("Chưa có thẻ. Hãy tạo thẻ ở màn hình quản lý.")
                    availableTags.forEach { tag ->
                        val selected = selectedTags.any { it.id == tag.id }
                        TextButton(onClick = {
                            selectedTags = if (selected) selectedTags.filterNot { it.id == tag.id }
                            else selectedTags + tag
                        }) {
                            if (selected) {
                                Icon(painterResource(Res.drawable.check), contentDescription = "Đã chọn")
                                Spacer(Modifier.width(6.dp))
                            }
                            TagChip(tag)
                        }
                    }
                }
            }
            if (selectedTags.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    selectedTags.forEach { tag -> TagChip(tag) }
                }
            }
            if (supportsImageAttachments && showImage) {
                imagePath?.let { ImageAttachmentPreview(it) }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp),
                label = { Text("Nội dung") }, placeholder = { Text("Bắt đầu ghi chép...") })
            Text("Bản nháp chỉ được lưu khi bạn nhấn Lưu.", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagManagementScreen(
    tags: List<Tag>,
    onBack: () -> Unit,
    onLoadRecentColors: () -> List<String>,
    onSaveRecentColors: (List<String>) -> Unit,
    onSave: (Long?, String, String) -> Unit,
    onDelete: (Tag) -> Unit,
) {
    var editingTag by remember { mutableStateOf<Tag?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("#6750A4") }
    var pickerHue by remember { mutableStateOf(0f) }
    var pickerSaturation by remember { mutableStateOf(0f) }
    var pickerValue by remember { mutableStateOf(0f) }
    var usedColors by remember(tags) {
        mutableStateOf(
            onLoadRecentColors()
                .map { it.uppercase() }
                .filter(::isValidHexColor)
                .distinct()
                .take(8)
        )
    }

    fun openEditor(tag: Tag?) {
        editingTag = tag
        name = tag?.name.orEmpty()
        color = tag?.color ?: "#6750A4"
        val hsv = if (isValidHexColor(color)) {
            hexToHsv(color)
        } else {
            Triple(260f, 0.6f, 0.75f)
        }
        pickerHue = hsv.first
        pickerSaturation = hsv.second
        pickerValue = hsv.third
        showEditor = true
    }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Quản lý thẻ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { openEditor(null) }) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Thêm thẻ",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (tags.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Chưa có thẻ nào", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { openEditor(null) }) { Text("Tạo thẻ đầu tiên") }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tags, key = { it.id }) { tag ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openEditor(tag) },
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                TagChip(
                                    tag = tag,
                                    horizontalPadding = 12.dp,
                                    verticalPadding = 6.dp,
                                    textStyle = MaterialTheme.typography.labelLarge,
                                )
                            }
                            IconButton(onClick = { onDelete(tag) }) {
                                Text(
                                    "×",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val nearbyColors = usedColors.take(8)

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingTag == null) "Thêm thẻ" else "Sửa thẻ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên thẻ") }, singleLine = true)


                    HsvColorPicker(
                        hue = pickerHue,
                        saturation = pickerSaturation,
                        value = pickerValue,
                        onColorChanged = { hue, saturation, value ->
                            pickerHue = hue
                            pickerSaturation = saturation
                            pickerValue = value
                            color = hsvToHex(hue, saturation, value)
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(48.dp)
                                .background(
                                    parseHexColor(color),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                )
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                )
                        )

                        OutlinedTextField(
                            value = color,
                            onValueChange = { value ->
                                val digits = value
                                    .removePrefix("#")
                                    .uppercase()
                                    .filter { it in '0'..'9' || it in 'A'..'F' }
                                    .take(6)
                                color = "#$digits"
                                if (isValidHexColor(color)) {
                                    val hsv = hexToHsv(color)
                                    pickerHue = hsv.first
                                    pickerSaturation = hsv.second
                                    pickerValue = hsv.third
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Màu (#RRGGBB)") },
                            placeholder = { Text("#6750A4") },
                            singleLine = true,
                            isError = !isValidHexColor(color),
                            supportingText = {
                                if (!isValidHexColor(color)) {
                                    Text("Nhập đúng dạng #RRGGBB")
                                }
                            },
                        )
                    }

                    val nearbyRows = nearbyColors.chunked(4)
                    nearbyRows.forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowColors.forEach { nearbyColor ->
                                val isSelected =
                                    color.uppercase() == nearbyColor.uppercase()

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .background(
                                            parseHexColor(nearbyColor),
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                        )
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                        )
                                        .clickable {
                                            val selected = nearbyColor.uppercase()
                                            color = selected
                                            val hsv = hexToHsv(selected)
                                            pickerHue = hsv.first
                                            pickerSaturation = hsv.second
                                            pickerValue = hsv.third
                                        },
                                )
                            }

                            repeat(4 - rowColors.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && isValidHexColor(color), onClick = {
                    onSave(editingTag?.id, name.trim(), color.trim().uppercase())
                    val normalizedColor = color.trim().uppercase()
                    val updatedRecentColors = (
                        listOf(normalizedColor) + usedColors
                    )
                        .filter(::isValidHexColor)
                        .distinct()
                        .take(8)
                    usedColors = updatedRecentColors
                    onSaveRecentColors(updatedRecentColors)
                    showEditor = false
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Lưu",
                        modifier = Modifier.size(32.dp),
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Hủy") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    onBack: () -> Unit,
    appLockService: AppLockService,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenTrash: () -> Unit,
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    primaryColorHex: String,
    onPrimaryColorChange: (String) -> Unit,
) {
    val lockState = appLockService.getState()
    var showColorPickerDialog by remember { mutableStateOf(false) }
    var customColorInput by remember { mutableStateOf(primaryColorHex) }
    var customPickerHue by remember { mutableStateOf(260f) }
    var customPickerSaturation by remember { mutableStateOf(0.5f) }
    var customPickerValue by remember { mutableStateOf(0.64f) }
    var lockEnabled by remember(lockState.lockEnabled) {
        mutableStateOf(lockState.lockEnabled)
    }
    var biometricEnabled by remember(lockState.biometricEnabled) {
        mutableStateOf(lockState.biometricEnabled)
    }
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showBiometricPinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var showChangePinDialog by remember { mutableStateOf(false) }
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }
    var changePinError by remember { mutableStateOf<String?>(null) }
    var showBackupWarning by remember { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Cài đặt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại",
                            modifier = Modifier.size(32.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Giao diện tùy chỉnh",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            item {
                SettingsSwitchItem(
                    title = "Chế độ tối",
                    description = if (isDarkTheme) "Đang dùng giao diện tối" else "Đang dùng giao diện sáng",
                    checked = isDarkTheme,
                    onCheckedChange = onDarkThemeChange,
                )
            }

            item {
                SettingsActionItem(
                    title = "Tùy chỉnh màu",
                    description = "Đổi màu chữ và màu icon chính",
                    onClick = {
                        val normalized = if (isValidHexColor(primaryColorHex)) {
                            primaryColorHex.uppercase()
                        } else {
                            DEFAULT_PRIMARY_COLOR_HEX
                        }
                        customColorInput = normalized
                        val hsv = hexToHsv(normalized)
                        customPickerHue = hsv.first
                        customPickerSaturation = hsv.second
                        customPickerValue = hsv.third
                        showColorPickerDialog = true
                    },
                )
            }

            item { Spacer(Modifier.height(8.dp)) }

            item {
                Text(
                    "Bảo mật",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            item {
                SettingsSwitchItem(
                    title = "Khóa ứng dụng",
                    description = "Yêu cầu PIN hoặc vân tay khi mở app",
                    checked = lockEnabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (!lockState.hasPin) {
                                showCreatePinDialog = true
                            } else {
                                scope.launch {
                                    if (appLockService.setLockEnabled(true, "") is PinResult.Ok) {
                                        lockEnabled = true
                                    }
                                }
                            }
                        } else {
                            showDisablePinDialog = true
                        }
                    },
                )
            }

            item {
                SettingsSwitchItem(
                    title = "Mở bằng vân tay",
                    description = "Dùng dấu vân tay đã đăng ký trên thiết bị",
                    checked = biometricEnabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (!lockState.hasPin) {
                                pinError = "Hãy tạo PIN trước"
                            } else {
                                showBiometricPinDialog = true
                            }
                        } else {
                            scope.launch {
                                appLockService.setBiometricEnabled(false, "")
                                biometricEnabled = false
                            }
                        }
                    },
                )
            }

            item {
                SettingsActionItem(
                    title = "Đổi PIN",
                    description = "Thay đổi mã PIN 6 chữ số",
                    onClick = {
                        oldPin = ""
                        newPin = ""
                        confirmNewPin = ""
                        changePinError = null
                        showChangePinDialog = true
                    },
                )
            }

            item { Spacer(Modifier.height(8.dp)) }

            item {
                Text(
                    "Dữ liệu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            item {
                SettingsActionItem(
                    title = "Sao lưu dữ liệu",
                    description = "Xuất ghi chú, thẻ và ảnh ra file JSON",
                    onClick = { showBackupWarning = true },
                )
            }

            item {
                SettingsActionItem(
                    title = "Khôi phục dữ liệu",
                    description = "Chọn file sao lưu để thay toàn bộ dữ liệu",
                    onClick = onRestore,
                )
            }

            item {
                SettingsActionItem(
                    title = "Thùng rác",
                    description = "Xem ghi chú đã xóa (tự xóa sau 30 ngày)",
                    onClick = onOpenTrash,
                )
            }
        }

        if (showColorPickerDialog) {
            AlertDialog(
                onDismissRequest = { showColorPickerDialog = false },
                title = { Text("Tùy chỉnh màu") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HsvColorPicker(
                            hue = customPickerHue,
                            saturation = customPickerSaturation,
                            value = customPickerValue,
                            onColorChanged = { hue, saturation, value ->
                                customPickerHue = hue
                                customPickerSaturation = saturation
                                customPickerValue = value
                                customColorInput = hsvToHex(hue, saturation, value)
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(48.dp)
                                    .background(
                                        parseHexColor(customColorInput),
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(8.dp),
                                    ),
                            )

                            OutlinedTextField(
                                value = customColorInput,
                                onValueChange = { value ->
                                    val digits = value
                                        .removePrefix("#")
                                        .uppercase()
                                        .filter { it in '0'..'9' || it in 'A'..'F' }
                                        .take(6)
                                    customColorInput = "#$digits"
                                    if (isValidHexColor(customColorInput)) {
                                        val hsv = hexToHsv(customColorInput)
                                        customPickerHue = hsv.first
                                        customPickerSaturation = hsv.second
                                        customPickerValue = hsv.third
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = { Text("Màu (#RRGGBB)") },
                                placeholder = { Text(DEFAULT_PRIMARY_COLOR_HEX) },
                                singleLine = true,
                                isError = !isValidHexColor(customColorInput),
                                supportingText = {
                                    if (!isValidHexColor(customColorInput)) {
                                        Text("Nhập đúng dạng #RRGGBB")
                                    }
                                },
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = isValidHexColor(customColorInput),
                        onClick = {
                            onPrimaryColorChange(customColorInput.trim().uppercase())
                            showColorPickerDialog = false
                        },
                    ) {
                        Text("Lưu")
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            customColorInput = DEFAULT_PRIMARY_COLOR_HEX
                            val hsv = hexToHsv(DEFAULT_PRIMARY_COLOR_HEX)
                            customPickerHue = hsv.first
                            customPickerSaturation = hsv.second
                            customPickerValue = hsv.third
                        }) {
                            Text("Mặc định")
                        }
                        TextButton(onClick = { showColorPickerDialog = false }) {
                            Text("Hủy")
                        }
                    }
                },
            )
        }
        if (showCreatePinDialog) {
            AlertDialog(
                onDismissRequest = {
                    showCreatePinDialog = false
                    pin = ""
                    confirmPin = ""
                    pinError = null
                },
                title = { Text("Tạo PIN") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = {
                                pin = it.take(6).filter(Char::isDigit)
                                pinError = null
                            },
                            label = { Text("PIN 6 chữ số") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = {
                                confirmPin = it.take(6).filter(Char::isDigit)
                                pinError = null
                            },
                            label = { Text("Nhập lại PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        pinError?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = pin.length == 6 && confirmPin.length == 6,
                        onClick = {
                            if (pin != confirmPin) {
                                pinError = "Hai PIN không khớp"
                                return@TextButton
                            }

                            scope.launch {
                                when (appLockService.setPin(pin)) {
                                    PinResult.Ok -> {
                                        lockEnabled = true
                                        showCreatePinDialog = false
                                        pin = ""
                                        confirmPin = ""
                                    }
                                    else -> {
                                        pinError = "PIN phải gồm đúng 6 chữ số"
                                    }
                                }
                            }
                        },
                    ) {
                        Text("Xác nhận")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreatePinDialog = false }) {
                        Text("Hủy")
                    }
                },
            )
        }

        if (showDisablePinDialog) {
            AlertDialog(
                onDismissRequest = {
                    showDisablePinDialog = false
                    currentPin = ""
                    pinError = null
                },
                title = { Text("Tắt khóa ứng dụng") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = {
                                currentPin = it.take(6).filter(Char::isDigit)
                                pinError = null
                            },
                            label = { Text("Nhập PIN hiện tại") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        pinError?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = currentPin.length == 6,
                        onClick = {
                            scope.launch {
                                when (appLockService.setLockEnabled(false, currentPin)) {
                                    PinResult.Ok -> {
                                        lockEnabled = false
                                        showDisablePinDialog = false
                                        currentPin = ""
                                        pinError = null
                                    }
                                    is PinResult.Wrong -> {
                                        pinError = "PIN sai"
                                    }
                                    is PinResult.LockedOut -> {
                                        pinError = "Nhập PIN bị khóa tạm thời"
                                    }
                                    PinResult.Error -> {
                                        pinError = "PIN không hợp lệ"
                                    }
                                }
                            }
                        },
                    ) {
                        Text("Xác nhận")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showDisablePinDialog = false
                            currentPin = ""
                            pinError = null
                        },
                    ) {
                        Text("Hủy")
                    }
                },
            )
        }

        if (showBiometricPinDialog) {
            AlertDialog(
                onDismissRequest = {
                    showBiometricPinDialog = false
                    currentPin = ""
                    pinError = null
                },
                title = { Text("Bật mở bằng vân tay") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = {
                                currentPin = it.take(6).filter(Char::isDigit)
                                pinError = null
                            },
                            label = { Text("Nhập PIN hiện tại") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        pinError?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = currentPin.length == 6,
                        onClick = {
                            scope.launch {
                                when (
                                    appLockService.setBiometricEnabled(
                                        true,
                                        currentPin,
                                    )
                                ) {
                                    PinResult.Ok -> {
                                        biometricEnabled = true
                                        showBiometricPinDialog = false
                                        currentPin = ""
                                        pinError = null
                                    }
                                    is PinResult.Wrong -> {
                                        pinError = "PIN sai"
                                    }
                                    is PinResult.LockedOut -> {
                                        pinError = "Nhập PIN bị khóa tạm thời"
                                    }
                                    PinResult.Error -> {
                                        pinError = "PIN không hợp lệ"
                                    }
                                }
                            }
                        },
                    ) {
                        Text("Xác nhận")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showBiometricPinDialog = false
                        currentPin = ""
                        pinError = null
                    }) {
                        Text("Hủy")
                    }
                },
            )
        }

        if (showChangePinDialog) {
            AlertDialog(
                onDismissRequest = {
                    showChangePinDialog = false
                },
                title = { Text("Đổi PIN") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = oldPin,
                            onValueChange = {
                                oldPin = it.take(6).filter(Char::isDigit)
                                changePinError = null
                            },
                            label = { Text("PIN cũ") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        OutlinedTextField(
                            value = newPin,
                            onValueChange = {
                                newPin = it.take(6).filter(Char::isDigit)
                                changePinError = null
                            },
                            label = { Text("PIN mới") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        OutlinedTextField(
                            value = confirmNewPin,
                            onValueChange = {
                                confirmNewPin = it.take(6).filter(Char::isDigit)
                                changePinError = null
                            },
                            label = { Text("Xác nhận PIN mới") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            singleLine = true,
                        )

                        changePinError?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled =
                            oldPin.length == 6 &&
                                    newPin.length == 6 &&
                                    confirmNewPin.length == 6,
                        onClick = {
                            if (newPin != confirmNewPin) {
                                changePinError = "PIN mới không khớp"
                                return@TextButton
                            }
                            if (newPin == oldPin) {
                                changePinError = "PIN mới không được trùng với PIN cũ"
                                return@TextButton
                            }

                            scope.launch {
                                when (appLockService.changePin(oldPin, newPin)) {
                                    PinResult.Ok -> {
                                        showChangePinDialog = false
                                        oldPin = ""
                                        newPin = ""
                                        confirmNewPin = ""
                                    }

                                    is PinResult.Wrong -> {
                                        changePinError =
                                            "PIN cũ không đúng"
                                    }

                                    is PinResult.LockedOut -> {
                                        changePinError =
                                            "Nhập PIN đang bị khóa tạm thời"
                                    }

                                    PinResult.Error -> {
                                        changePinError =
                                            "PIN phải gồm đúng 6 chữ số"
                                    }
                                }
                            }
                        },
                    ) {
                        Text("Xác nhận")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showChangePinDialog = false
                    }) {
                        Text("Hủy")
                    }
                },
            )
        }

        if (showBackupWarning) {
            AlertDialog(
                onDismissRequest = { showBackupWarning = false },
                title = { Text("Cảnh báo sao lưu") },
                text = {
                    Text(
                        "File sao lưu không được mã hóa. Bất kỳ ai truy cập file " +
                            "đều có thể đọc ghi chú và ảnh."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showBackupWarning = false
                        onBackup()
                    }) {
                        Text("Tiếp tục")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showBackupWarning = false
                    }) {
                        Text("Hủy")
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            androidx.compose.material3.Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun SettingsActionItem(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PinLockScreen(
    appLockService: AppLockService,
    onUnlocked: () -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var message by remember {
        mutableStateOf("Nhập PIN để mở SafeNote")
    }
    val lockState = appLockService.getState()
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "SafeNote",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = {
                    pin = it.take(6).filter(Char::isDigit)
                },
                label = { Text("Mã PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                ),
                singleLine = true,
            )

            Spacer(Modifier.height(16.dp))

            if (lockState.biometricEnabled) {
                TextButton(onClick = onBiometricUnlock) {
                    Text("Mở bằng vân tay")
                }
            }

            Button(
                enabled = pin.length == 6,
                onClick = {
                    scope.launch {
                        when (val result =
                            appLockService.verifyPin(pin)
                        ) {
                            PinResult.Ok -> onUnlocked()

                            is PinResult.Wrong -> {
                                pin = ""
                                message =
                                    "PIN sai. Còn ${result.attemptsLeft} lần thử."
                            }

                            is PinResult.LockedOut -> {
                                pin = ""
                                message =
                                    "Thử lại sau ${result.retryAfterSeconds} giây."
                            }

                            PinResult.Error -> {
                                pin = ""
                                message = "Vui lòng nhập đủ 6 chữ số"
                            }
                        }
                    }
                },
            ) {
                Text("Mở khóa")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrashScreen(
    trashedNotes: List<Note>,
    onBack: () -> Unit,
    onPurgeExpired: () -> Unit,
    onRestoreNote: (Note) -> Unit,
    onRestoreManyNotes: (Set<Long>) -> Unit,
    onDeletePermanently: (Note) -> Unit,
    onDeleteManyPermanently: (Set<Long>) -> Unit,
) {
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var noteActionTarget by remember { mutableStateOf<Note?>(null) }
    var noteToDeletePermanently by remember { mutableStateOf<Note?>(null) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onPurgeExpired()
    }

    LaunchedEffect(trashedNotes) {
        val validIds = trashedNotes.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(validIds)
        if (selectedIds.isEmpty()) isSelectionMode = false
    }

    PlatformBackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
        isSelectionMode = false
    }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (isSelectionMode) "Đã chọn ${selectedIds.size}" else "Thùng rác",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    if (!isSelectionMode) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Quay lại",
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        TextButton(onClick = {
                            selectedIds = emptySet()
                            isSelectionMode = false
                        }) {
                            Text(
                                "Hủy",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    } else if (trashedNotes.isNotEmpty()) {
                        TextButton(onClick = { showEmptyTrashDialog = true }) {
                            Text(
                                "Làm trống",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (isSelectionMode) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                onRestoreManyNotes(selectedIds)
                                selectedIds = emptySet()
                                isSelectionMode = false
                            },
                        ) {
                            Text("Khôi phục")
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = selectedIds.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            onClick = { showDeleteSelectedDialog = true },
                        ) {
                            Text("Xóa")
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (trashedNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Thùng rác trống",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Ghi chú sẽ tự động xóa vĩnh viễn sau 30 ngày.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(trashedNotes, key = { it.id }) { note ->
                        TrashNoteCard(
                            note = note,
                            isSelected = note.id in selectedIds,
                            isSelectionMode = isSelectionMode,
                            onClick = {
                                if (isSelectionMode) {
                                    val updated = if (note.id in selectedIds) {
                                        selectedIds - note.id
                                    } else {
                                        selectedIds + note.id
                                    }
                                    selectedIds = updated
                                    if (updated.isEmpty()) isSelectionMode = false
                                } else {
                                    noteActionTarget = note
                                }
                            },
                            onLongClick = {
                                isSelectionMode = true
                                selectedIds = setOf(note.id)
                            },
                        )
                    }
                }
            }
        }
    }

    noteActionTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { noteActionTarget = null },
            title = { Text(note.title.ifBlank { "Chưa có tiêu đề" }) },
            text = { Text("Bạn muốn khôi phục hay xóa vĩnh viễn ghi chú này?") },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                ) {
                    TextButton(onClick = {
                        onRestoreNote(note)
                        noteActionTarget = null
                    }) {
                        Text("Khôi phục")
                    }
                    TextButton(onClick = {
                        noteActionTarget = null
                        noteToDeletePermanently = note
                    }) {
                        Text(
                            "Xóa vĩnh viễn",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )
    }

    noteToDeletePermanently?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDeletePermanently = null },
            title = { Text("Xóa vĩnh viễn") },
            text = { Text("Ghi chú sẽ bị xóa vĩnh viễn và không thể khôi phục.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePermanently(note)
                    noteToDeletePermanently = null
                }) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDeletePermanently = null }) {
                    Text("Hủy")
                }
            },
        )
    }

    if (showDeleteSelectedDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteSelectedDialog = false },
            title = { Text("Xóa vĩnh viễn") },
            text = { Text("Xóa vĩnh viễn ${selectedIds.size} ghi chú đã chọn? Hành động này không thể hoàn tác.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteManyPermanently(selectedIds)
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showDeleteSelectedDialog = false
                }) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedDialog = false }) {
                    Text("Hủy")
                }
            },
        )
    }

    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            title = { Text("Làm trống thùng rác") },
            text = { Text("Xóa vĩnh viễn toàn bộ ${trashedNotes.size} ghi chú trong thùng rác? Hành động này không thể hoàn tác.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteManyPermanently(trashedNotes.map { it.id }.toSet())
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showEmptyTrashDialog = false
                }) {
                    Text("Xóa tất cả", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) {
                    Text("Hủy")
                }
            },
        )
    }
}

@Composable
private fun TrashNoteCard(
    note: Note,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(12.dp),
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .padding(16.dp),
            ) {
                if (note.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 52.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        note.tags.forEach { tag -> TagChip(tag) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    note.title.ifBlank { "Chưa có tiêu đề" },
                    modifier = Modifier.padding(end = if (isSelectionMode) 40.dp else 0.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supportsImageAttachments && note.imagePath != null && note.showImage) {
                    Spacer(Modifier.height(10.dp))
                    ImageAttachmentPreview(note.imagePath)
                }
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .width(28.dp)
                        .height(28.dp)
                        .border(
                            width = 2.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = RoundedCornerShape(50),
                        )
                        .background(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(50),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Text(
                            "✓",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

