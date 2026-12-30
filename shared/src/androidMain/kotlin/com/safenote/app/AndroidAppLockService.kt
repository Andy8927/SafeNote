package com.safenote.app

import android.content.Context
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AndroidAppLockService(context: Context) : AppLockService {

    private val prefs = context.applicationContext
        .getSharedPreferences("SafeNoteSecurity", Context.MODE_PRIVATE)

    private val iterations = 100_000
    private val failedAttemptsKey = "failedAttempts"
    private val lockedUntilKey = "lockedUntil"

    override fun getState(): LockState =
        LockState(
            lockEnabled = prefs.getBoolean("lockEnabled", false),
            biometricEnabled = prefs.getBoolean("biometricEnabled", false),
            hasPin = prefs.contains("pinHash"),
        )

    override suspend fun setPin(pin: String): PinResult {
        if (!isValidPin(pin)) return PinResult.Error

        val salt = ByteArray(16).also {
            SecureRandom().nextBytes(it)
        }

        val hash = hashPin(pin, salt)

        prefs.edit()
            .putString("salt", salt.toBase64())
            .putString("pinHash", hash.toBase64())
            .putInt("iterations", iterations)
            .putBoolean("lockEnabled", true)
            .putInt(failedAttemptsKey, 0)
            .remove(lockedUntilKey)
            .apply()

        return PinResult.Ok
    }

    override suspend fun verifyPin(pin: String): PinResult {
        val lockedUntil = prefs.getLong(lockedUntilKey, 0)
        val remaining = lockedUntil - System.currentTimeMillis()

        if (remaining > 0) {
            return PinResult.LockedOut((remaining / 1000).toInt() + 1)
        }

        if (!isValidPin(pin)) return PinResult.Error
        if (!isPinCorrect(pin)) {
            val failed = prefs.getInt(failedAttemptsKey, 0) + 1

            if (failed >= 5) {
                prefs.edit()
                    .putInt(failedAttemptsKey, 0)
                    .putLong(
                        lockedUntilKey,
                        System.currentTimeMillis() + 30_000,
                    )
                    .apply()

                return PinResult.LockedOut(30)
            }

            prefs.edit().putInt(failedAttemptsKey, failed).apply()

            return PinResult.Wrong(attemptsLeft = 5 - failed)
        }

        prefs.edit()
            .putInt(failedAttemptsKey, 0)
            .remove(lockedUntilKey)
            .apply()

        return PinResult.Ok
    }

    override suspend fun setLockEnabled(
        enabled: Boolean,
        pin: String,
    ): PinResult {
        if (enabled) {
            if (!prefs.contains("pinHash")) return PinResult.Error
            prefs.edit().putBoolean("lockEnabled", true).apply()
            return PinResult.Ok
        }

        val result = verifyPin(pin)
        if (result is PinResult.Ok) {
            prefs.edit().putBoolean("lockEnabled", false).apply()
        }
        return result
    }

    override suspend fun changePin(
        oldPin: String,
        newPin: String,
    ): PinResult {
        val verified = verifyPin(oldPin)

        if (verified is PinResult.Ok) {
            val result = setPin(newPin)
            if (result is PinResult.Ok) {
                prefs.edit().putBoolean("lockEnabled", true).apply()
            }
            return result
        }

        return verified
    }

    override suspend fun setBiometricEnabled(
        enabled: Boolean,
        pin: String,
    ): PinResult {
        val verified = if (enabled) verifyPin(pin) else PinResult.Ok
        if (verified is PinResult.Ok) {
            prefs.edit()
                .putBoolean("biometricEnabled", enabled)
                .apply()
        }
        return verified
    }

    private fun isValidPin(pin: String): Boolean =
        pin.length == 6 && pin.all(Char::isDigit)

    private fun isPinCorrect(pin: String): Boolean {
        val salt = prefs.getString("salt", null)?.fromBase64()
            ?: return false
        val savedHash = prefs.getString("pinHash", null)?.fromBase64()
            ?: return false
        val savedIterations = prefs.getInt("iterations", iterations)

        val enteredHash = hashPin(pin, salt, savedIterations)

        return savedHash.contentEquals(enteredHash)
    }

    private fun hashPin(
        pin: String,
        salt: ByteArray,
        usedIterations: Int = iterations,
    ): ByteArray {
        val spec = PBEKeySpec(
            pin.toCharArray(),
            salt,
            usedIterations,
            256,
        )

        return try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}

private fun ByteArray.toBase64(): String =
    android.util.Base64.encodeToString(
        this,
        android.util.Base64.NO_WRAP,
    )

private fun String.fromBase64(): ByteArray =
    android.util.Base64.decode(this, android.util.Base64.NO_WRAP)