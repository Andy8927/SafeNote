package com.safenote.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    data object Settings: AppScreen
}

private val tagColorPalette = listOf(
    "#E53935", "#D81B60", "#8E24AA", "#5E35B1", "#3949AB", "#1E88E5",
    "#039BE5", "#00ACC1", "#00897B", "#43A047", "#7CB342", "#C0CA33",
    "#FDD835", "#FFB300", "#FB8C00", "#F4511E", "#6D4C41", "#757575",
)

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
private fun TagChip(tag: Tag) {
    val color = tagColor(tag.color)
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color),
    ) {
        Text(
            text = "#${tag.name}",
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
fun App(
    repository: SafeNoteRepository,
    appLockService: AppLockService,
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {},
) {
    MaterialTheme {
        val notes by repository.observeAll().collectAsState(emptyList())
        val tags by repository.observeTags().collectAsState(emptyList())
        var screen by remember { mutableStateOf<AppScreen>(AppScreen.Notes) }
        val scope = rememberCoroutineScope()

        PlatformBackHandler(enabled = screen != AppScreen.Notes) {
            screen = AppScreen.Notes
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
                )
                AppScreen.Tags -> TagManagementScreen(
                    tags = tags,
                    onBack = { screen = AppScreen.Notes },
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
                    onSave = { title, content, imagePath, selectedTags ->
                        scope.launch {
                            if (currentScreen.noteId == null) {
                                repository.create(title, content, imagePath, selectedTags)
                            } else {
                                repository.update(currentScreen.noteId, title, content, imagePath, selectedTags)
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
) {
    var query by remember { mutableStateOf("") }
    var noteToDelete by remember { mutableStateOf<Note?>(null) }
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
                    Column {
                        Text("SafeNote", fontWeight = FontWeight.Bold)
                        Text("Ghi chú của bạn", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenTags) {
                        Icon(painterResource(Res.drawable.label), contentDescription = "Quản lý thẻ")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(painterResource(Res.drawable.settings), contentDescription = "Cài đặt")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateNote) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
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
                        onClick = { onOpenNote(note.id) },
                        onLongClick = { noteToDelete = note },
                        onDeleteClick = { noteToDelete = note },
                    )
                }
            }
        }
    }

    noteToDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Xóa ghi chú") },
            text = { Text("Bạn có chắc muốn xóa ghi chú này không?") },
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

}

@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                if (note.tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        note.tags.forEach { tag -> TagChip(tag) }
                    }
                }
                if (supportsImageAttachments && note.imagePath != null) {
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

            TextButton(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 8.dp),
                onClick = onDeleteClick,
            ) {
                Text(
                    "Xóa",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ImageAttachmentPreview(source: String) {
    var showFullScreen by remember(source) { mutableStateOf(false) }

    ImagePreview(
        source = source,
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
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
    onSave: (String, String, String?, List<Tag>) -> Unit,
) {
    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var content by remember(note?.id) { mutableStateOf(note?.content.orEmpty()) }
    var imagePath by remember(note?.id) { mutableStateOf(note?.imagePath) }
    var showImage by remember(note?.id) { mutableStateOf(true) }
    var selectedTags by remember(note?.id) { mutableStateOf(note?.tags.orEmpty()) }
    var showTagPicker by remember(note?.id) { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (note == null) "Ghi chú mới" else "Chỉnh sửa ghi chú") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(Res.drawable.arrow_back), contentDescription = "Quay lại")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onSave(title.trim(), content.trim(), imagePath, selectedTags) },
                        enabled = title.isNotBlank() || content.isNotBlank() || imagePath != null,
                    ) {
                        Icon(painterResource(Res.drawable.check), contentDescription = "Lưu")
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
                            Icon(painterResource(Res.drawable.image), contentDescription = "Chọn ảnh")
                        },
                    )
                    if (imagePath != null) {
                        TextButton(onClick = { showImage = !showImage }) {
                            Text(if (showImage) "Ẩn ảnh" else "Hiện ảnh")
                        }
                        TextButton(onClick = { imagePath = null }) { Text("Xóa ảnh") }
                    }
                }
                Button(onClick = { showTagPicker = !showTagPicker }) {
                    Icon(painterResource(Res.drawable.label), contentDescription = "Gắn thẻ")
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
                            }
                            TagChip(tag)
                        }
                    }
                }
            }
            if (supportsImageAttachments && showImage) {
                imagePath?.let { ImageAttachmentPreview(it) }
            }
            if (selectedTags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedTags.forEach { tag -> TagChip(tag) }
                }
            }
            OutlinedTextField(value = content, onValueChange = { content = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp),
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
    onSave: (Long?, String, String) -> Unit,
    onDelete: (Tag) -> Unit,
) {
    var editingTag by remember { mutableStateOf<Tag?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("#6750A4") }

    fun openEditor(tag: Tag?) {
        editingTag = tag
        name = tag?.name.orEmpty()
        color = tag?.color ?: "#6750A4"
        showEditor = true
    }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            TopAppBar(title = { Text("Quản lý thẻ") }, navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(Res.drawable.arrow_back), contentDescription = "Quay lại")
                }
            }, actions = { TextButton(onClick = { openEditor(null) }) { Text("Thêm") } })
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
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                TagChip(tag)
                                Text(tag.color, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { openEditor(tag) }) { Text("Sửa") }
                            TextButton(onClick = { onDelete(tag) }) { Text("Xóa") }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingTag == null) "Thêm thẻ" else "Sửa thẻ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên thẻ") }, singleLine = true)
                    Text("Chọn màu", style = MaterialTheme.typography.labelLarge)
                    tagColorPalette.chunked(6).forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowColors.forEach { option ->
                                val selected = option.equals(color, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(tagColor(option), CircleShape)
                                        .then(
                                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        )
                                        .clickable { color = option },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            painterResource(Res.drawable.check),
                                            contentDescription = "Màu đang chọn",
                                            tint = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TagChip(Tag(name = name.ifBlank { "thẻ" }, color = color))
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    onSave(editingTag?.id, name.trim(), color.trim())
                    showEditor = false
                }) {
                    Icon(painterResource(Res.drawable.check), contentDescription = "Lưu")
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
) {
    val lockState = appLockService.getState()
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
            TopAppBar(
                title = { Text("Cài đặt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(Res.drawable.arrow_back), contentDescription = "Quay lại")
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
