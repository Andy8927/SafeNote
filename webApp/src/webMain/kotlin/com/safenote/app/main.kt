package com.safenote.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeViewport
import web.storage.localStorage

private const val DARK_THEME_KEY = "safenote.web.darkTheme"
private const val PRIMARY_COLOR_KEY = "safenote.web.primaryColor"

fun main() {
    ComposeViewport {
        WebAppRoot()
    }
}

@Composable
private fun WebAppRoot() {
    val appLockService = remember { WebAppLockService() }
    val repository = remember { createNoteRepository(null) }
    val initialState = remember { appLockService.getState() }
    var unlocked by remember { mutableStateOf(!initialState.lockEnabled) }
    var isDarkTheme by remember {
        mutableStateOf(localStorage.getItem(DARK_THEME_KEY) == "true")
    }
    var primaryColorHex by remember {
        mutableStateOf(localStorage.getItem(PRIMARY_COLOR_KEY) ?: DEFAULT_PRIMARY_COLOR_HEX)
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
                isDarkTheme = isDarkTheme,
                onDarkThemeChange = { enabled ->
                    isDarkTheme = enabled
                    localStorage.setItem(DARK_THEME_KEY, enabled.toString())
                },
                primaryColorHex = primaryColorHex,
                onPrimaryColorChange = { hex ->
                    primaryColorHex = hex
                    localStorage.setItem(PRIMARY_COLOR_KEY, hex)
                },
            )
        } else {
            PinLockScreen(
                appLockService = appLockService,
                onUnlocked = { unlocked = true },
                onBiometricUnlock = {},
            )
        }
    }
}

private class WebAppLockService : AppLockService {
    private companion object {
        const val PIN_KEY = "safenote.web.pin"
        const val LOCK_KEY = "safenote.web.lock.enabled"
    }

    override fun getState() = LockState(
        lockEnabled = localStorage.getItem(LOCK_KEY) == "true",
        biometricEnabled = false,
        hasPin = !localStorage.getItem(PIN_KEY).isNullOrBlank(),
    )

    override suspend fun setPin(pin: String): PinResult {
        if (!pin.isSixDigitPin()) return PinResult.Error
        localStorage.setItem(PIN_KEY, pin)
        localStorage.setItem(LOCK_KEY, "true")
        return PinResult.Ok
    }

    override suspend fun verifyPin(pin: String): PinResult {
        if (!pin.isSixDigitPin()) return PinResult.Error
        return if (localStorage.getItem(PIN_KEY) == pin) PinResult.Ok
        else PinResult.Wrong(attemptsLeft = 4)
    }

    override suspend fun setLockEnabled(enabled: Boolean, pin: String): PinResult {
        if (enabled && localStorage.getItem(PIN_KEY).isNullOrBlank()) return PinResult.Error
        if (!enabled && verifyPin(pin) !is PinResult.Ok) return PinResult.Wrong(0)
        localStorage.setItem(LOCK_KEY, enabled.toString())
        return PinResult.Ok
    }

    override suspend fun changePin(oldPin: String, newPin: String): PinResult {
        if (verifyPin(oldPin) !is PinResult.Ok || !newPin.isSixDigitPin()) return PinResult.Error
        localStorage.setItem(PIN_KEY, newPin)
        return PinResult.Ok
    }

    override suspend fun setBiometricEnabled(enabled: Boolean, pin: String) = PinResult.Error
}

private fun String.isSixDigitPin(): Boolean = length == 6 && all(Char::isDigit)
