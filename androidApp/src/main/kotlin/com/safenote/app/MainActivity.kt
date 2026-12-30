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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appLockService = AndroidAppLockService(this)
        setContent {
            val state = appLockService.getState()
            var unlocked by remember {
                mutableStateOf(!state.lockEnabled)
            }

            if (unlocked) {
                App(
                    repository = createNoteRepository(this),
                    appLockService = appLockService,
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
