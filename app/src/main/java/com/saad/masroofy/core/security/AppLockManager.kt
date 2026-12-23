package com.saad.masroofy.core.security

import android.content.Context
import java.security.MessageDigest

/**
 * Stage 5.5: Stores only a salted SHA-256 hash of the optional 4-digit App Lock PIN locally.
 */
class AppLockManager(context: Context) {
    private val prefs = context.getSharedPreferences("masroofy_lock_prefs", Context.MODE_PRIVATE)

    fun isLockEnabled(): Boolean = prefs.getString(KEY_PIN_HASH, null) != null

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, hashPin(pin)).apply()
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return true
        return stored == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("masroofy_pin_v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_sha256"
    }
}
