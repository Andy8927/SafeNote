package com.safenote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appLockService = AndroidAppLockService(this)
        setContent {
            val repository = remember {
                createNoteRepository(this)
            }
            val imageStore = remember {
                AndroidImageStore(this)
            }
            val backupService = remember {
                AndroidBackupService(
                    context = this,
                    repository = repository,
                    imageStore = imageStore,
                )
            }
            val backupFileName = remember {
                val formatter = SimpleDateFormat(
                    "yyyyMMdd-HHmm",
                    Locale.US,
                )
                "safenote-backup-${formatter.format(Date())}.json"
            }
            val scope = rememberCoroutineScope()
            val createBackupLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult

                    scope.launch {
                        try {
                            val preview = backupService.export(uri.toString())
                            val missingImagesMessage =
                                if (preview.missingImageCount > 0) {
                                    "\n${preview.missingImageCount} ảnh bị thiếu và không được sao lưu."
                                } else {
                                    ""
                                }
                            Toast.makeText(
                                this@MainActivity,
                                "Đã sao lưu ${preview.noteCount} ghi chú và " +
                                    "${preview.tagCount} thẻ.$missingImagesMessage",
                                Toast.LENGTH_LONG,
                            ).show()
                        } catch (error: Exception) {
                            Toast.makeText(
                                this@MainActivity,
                                "Sao lưu thất bại: ${error.message}",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }

            val state = appLockService.getState()
            var unlocked by remember {
                mutableStateOf(!state.lockEnabled)
            }

            if (unlocked) {
                App(
                    repository = repository,
                    appLockService = appLockService,
                    onBackup = {
                        createBackupLauncher.launch(backupFileName)
                    },
                )
            } else {
                PinLockScreen(
                    appLockService = appLockService,
                    onUnlocked = { unlocked = true },
                )
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App(
        repository = InMemoryNoteRepository(),
        appLockService = PreviewAppLockService(),
    )
}

private class PreviewAppLockService : AppLockService {
    override fun getState() = LockState(
        lockEnabled = false,
        hasPin = false,
    )

    override suspend fun setPin(pin: String) = PinResult.Ok
    override suspend fun verifyPin(pin: String) = PinResult.Ok
    override suspend fun setLockEnabled(enabled: Boolean, pin: String) = PinResult.Ok
    override suspend fun changePin(oldPin: String, newPin: String) = PinResult.Ok
}
