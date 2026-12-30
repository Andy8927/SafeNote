package com.safenote.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private sealed interface AppScreen {
    data object Notes : AppScreen
    data class Editor(val noteId: Long?) : AppScreen
}

@Composable
@Preview
fun App(repository: NoteRepository) {
    MaterialTheme {
        val notes by repository.observeAll().collectAsState(emptyList())
        var screen by remember { mutableStateOf<AppScreen>(AppScreen.Notes) }
        val scope = rememberCoroutineScope()

        Surface(modifier = Modifier.fillMaxSize()) {
            when (val currentScreen = screen) {
                AppScreen.Notes -> NotesListScreen(
                    notes = notes,
                    onCreateNote = { screen = AppScreen.Editor(null) },
                    onOpenNote = { screen = AppScreen.Editor(it) },
                )
                is AppScreen.Editor -> NoteEditorScreen(
                    note = currentScreen.noteId?.let { id -> notes.firstOrNull { it.id == id } },
                    onBack = { screen = AppScreen.Notes },
                    onSave = { title, content, imagePath ->
                        scope.launch {
                            if (currentScreen.noteId == null) {
                                repository.create(title, content, imagePath)
                            } else {
                                repository.update(currentScreen.noteId, title, content, imagePath)
                            }
                            screen = AppScreen.Notes
                        }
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
) {
    var query by remember { mutableStateOf("") }
    val visibleNotes = notes.filter { note ->
        query.isBlank() || note.title.contains(query, ignoreCase = true) ||
            note.content.contains(query, ignoreCase = true)
    }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SafeNote", fontWeight = FontWeight.Bold)
                        Text(
                            "Ghi chú của bạn",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Tìm kiếm ghi chú") },
                placeholder = { Text("Theo tiêu đề hoặc nội dung") },
            )
            Spacer(Modifier.height(20.dp))
            Text(
                if (query.isBlank()) "Gần đây" else "Kết quả tìm kiếm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            if (visibleNotes.isEmpty()) {
                EmptyNotesState(query, onCreateNote)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visibleNotes, key = { it.id }) { note ->
                        NoteCard(note) { onOpenNote(note.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                note.title.ifBlank { "Chưa có tiêu đề" },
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
            if (supportsImageAttachments && note.imagePath != null) {
                Spacer(Modifier.height(10.dp))
                ImagePreview(note.imagePath, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Đã cập nhật",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun EmptyNotesState(query: String, onCreateNote: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (query.isBlank()) "Chưa có ghi chú nào" else "Không tìm thấy ghi chú",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                if (query.isBlank()) "Bắt đầu lưu lại điều quan trọng của bạn." else "Thử từ khóa khác nhé.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (query.isBlank()) Button(onClick = onCreateNote) { Text("Tạo ghi chú đầu tiên") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorScreen(
    note: Note?,
    onBack: () -> Unit,
    onSave: (String, String, String?) -> Unit,
) {
    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var content by remember(note?.id) { mutableStateOf(note?.content.orEmpty()) }
    var imagePath by remember(note?.id) { mutableStateOf(note?.imagePath) }

    Scaffold(
        modifier = Modifier.safeContentPadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (note == null) "Ghi chú mới" else "Chỉnh sửa ghi chú") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Quay lại") } },
                actions = {
                    TextButton(
                        onClick = { onSave(title.trim(), content.trim(), imagePath) },
                        enabled = title.isNotBlank() || content.isNotBlank() || imagePath != null,
                    ) { Text("Lưu") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Tiêu đề") },
                placeholder = { Text("Ví dụ: Việc cần làm hôm nay") },
            )
            if (supportsImageAttachments) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ImagePickerButton(onImageSelected = { imagePath = it })
                    if (imagePath != null) {
                        TextButton(onClick = { imagePath = null }) { Text("Xóa ảnh") }
                    }
                }
                imagePath?.let { ImagePreview(it, Modifier.fillMaxWidth()) }
            }
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                label = { Text("Nội dung") },
                placeholder = { Text("Bắt đầu ghi chép...") },
            )
            Text(
                "Bản nháp chỉ được lưu khi bạn nhấn Lưu.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
