package com.safenote.app

data class LockState(
    val lockEnabled: Boolean,
    val biometricEnabled: Boolean,
    val hasPin: Boolean,
)

sealed interface PinResult {
    data object Ok : PinResult
    data class Wrong(val attemptsLeft: Int) : PinResult
    data class LockedOut(val retryAfterSeconds: Int) : PinResult
    data object Error : PinResult
}

interface AppLockService {
    fun getState(): LockState
    suspend fun setPin(pin: String): PinResult
    suspend fun verifyPin(pin: String): PinResult
    suspend fun setLockEnabled(enabled: Boolean, pin: String): PinResult
    suspend fun changePin(oldPin: String, newPin: String): PinResult
    suspend fun  setBiometricEnabled(enabled: Boolean, pin: String): PinResult
}