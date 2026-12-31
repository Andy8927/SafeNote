package com.safenote.app

import androidx.compose.ui.window.ComposeViewport
import web.storage.localStorage

fun main() {
    ComposeViewport {
        App(
            repository = createNoteRepository(null),
            appLockService = WebAppLockService(),
        )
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
