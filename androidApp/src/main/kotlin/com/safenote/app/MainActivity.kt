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
import com.safenote.app.data.repository.RoomNoteRepository
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.fragment.app.FragmentActivity
import android.content.Context

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appLockService = AndroidAppLockService(this)
        setContent {
            val recentColorPrefs = remember {
                getSharedPreferences("SafeNoteRecentColors", Context.MODE_PRIVATE)
            }
            val settingsPrefs = remember {
                getSharedPreferences("SafeNoteSettings", Context.MODE_PRIVATE)
            }
            var isDarkTheme by remember {
                mutableStateOf(settingsPrefs.getBoolean("dark_theme", false))
            }
            var primaryColorHex by remember {
                mutableStateOf(
                    settingsPrefs.getString("primary_color", DEFAULT_PRIMARY_COLOR_HEX)
                        ?: DEFAULT_PRIMARY_COLOR_HEX,
                )
            }
            val biometricAuthenticator = remember {
                AndroidBiometricAuthenticator(this@MainActivity)
            }
            val database = remember {
                createSafeNoteDatabase(this)
            }
            val imageStore = remember {
                AndroidImageStore(this)
            }
            val repository = remember {
                RoomNoteRepository(database, imageStore)
            }
            val backupService = remember {
                AndroidBackupService(
                    context = this,
                    repository = repository,
                    imageStore = imageStore,
                    database = database,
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
            var pendingRestoreUri by remember { mutableStateOf<String?>(null) }
            var restorePreview by remember { mutableStateOf<BackupPreview?>(null) }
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

            val openBackupLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult

                    scope.launch {
                        try {
                            val preview = backupService.inspect(uri.toString())
                            pendingRestoreUri = uri.toString()
                            restorePreview = preview
                        } catch (error: Exception) {
                            Toast.makeText(
                                this@MainActivity,
                                "Khôi phục thất bại: ${error.message}",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }

            val state = appLockService.getState()
            var unlocked by remember {
                mutableStateOf(!state.lockEnabled)
            }

            MaterialTheme(
                colorScheme = safeNoteColorScheme(
                    isDarkTheme = isDarkTheme,
                    primaryColorHex = primaryColorHex,
                ),
            ) {
            if (unlocked) {
                App(
                    repository = repository,
                    appLockService = appLockService,
                    onBackup = {
                        createBackupLauncher.launch(backupFileName)
                    },
                    onRestore = {
                        openBackupLauncher.launch(
                            arrayOf("application/json"),
                        )
                    },
                    onLoadRecentColors = {
                        recentColorPrefs
                            .getString("colors", "")
                            .orEmpty()
                            .split(',')
                            .map { it.trim().uppercase() }
                            .filter { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
                            .distinct()
                            .take(8)
                    },
                    onSaveRecentColors = { colors ->
                        recentColorPrefs.edit()
                            .putString("colors", colors.take(8).joinToString(","))
                            .apply()
                    },
                    isDarkTheme = isDarkTheme,
                    onDarkThemeChange = { enabled ->
                        isDarkTheme = enabled
                        settingsPrefs.edit()
                            .putBoolean("dark_theme", enabled)
                            .apply()
                    },
                    primaryColorHex = primaryColorHex,
                    onPrimaryColorChange = { hex ->
                        primaryColorHex = hex
                        settingsPrefs.edit()
                            .putString("primary_color", hex)
                            .apply()
                    },
                )
            } else {
                PinLockScreen(
                    appLockService = appLockService,
                    onUnlocked = { unlocked = true },
                    onBiometricUnlock = {
                        if (appLockService.getState().biometricEnabled &&
                            biometricAuthenticator.isAvailable()
                        ) {
                            biometricAuthenticator.authenticate(
                                onSuccess = { unlocked = true },
                                onError = { message ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        message,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "Vân tay không khả dụng",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                )
            }

            val preview = restorePreview
            if (preview != null) {
                AlertDialog(
                    onDismissRequest = {
                        pendingRestoreUri = null
                        restorePreview = null
                    },
                    title = { Text("Xác nhận khôi phục") },
                    text = {
                        Text(
                            "File chứa ${preview.noteCount} ghi chú và ${preview.tagCount} thẻ.\n" +
                                "Khôi phục sẽ thay toàn bộ dữ liệu hiện tại.",
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val uri = pendingRestoreUri
                            if (uri != null) {
                                scope.launch {
                                    try {
                                        val restored = backupService.restore(uri)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Đã khôi phục ${restored.noteCount} ghi chú",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    } catch (error: Exception) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Khôi phục thất bại: ${error.message}",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                }
                            }
                            pendingRestoreUri = null
                            restorePreview = null
                        }) {
                            Text("Xác nhận")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            pendingRestoreUri = null
                            restorePreview = null
                        }) {
                            Text("Hủy")
                        }
                    },
                )
            }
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
        biometricEnabled = false,
        hasPin = false,
    )

    override suspend fun setPin(pin: String) = PinResult.Ok
    override suspend fun verifyPin(pin: String) = PinResult.Ok
    override suspend fun setLockEnabled(enabled: Boolean, pin: String) = PinResult.Ok
    override suspend fun changePin(oldPin: String, newPin: String) = PinResult.Ok
    override suspend fun setBiometricEnabled(enabled: Boolean, pin: String) = PinResult.Ok
}
