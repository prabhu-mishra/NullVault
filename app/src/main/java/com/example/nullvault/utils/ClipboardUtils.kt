package com.example.nullvault.utils

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.os.SystemClock
import android.widget.Toast
import java.util.UUID

private const val PASSWORD_CLIP_LABEL_PREFIX = "NullVault-password-"
private const val CLIPBOARD_PREFERENCES = "nullvault_clipboard"
private const val KEY_PENDING_LABEL = "pending_label"
private const val KEY_PENDING_CLEAR_AT = "pending_clear_at_elapsed"
private const val KEY_PENDING_BOOT_ANCHOR = "pending_boot_anchor"

fun copyToClipboard(context: Context, text: String, fieldLabel: String = "Value") {
    if (text.isBlank()) {
        Toast.makeText(context, "Nothing to copy", Toast.LENGTH_SHORT).show()
        return
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("NullVault", text))
    Toast.makeText(context, "$fieldLabel copied", Toast.LENGTH_SHORT).show()
}

fun copyPasswordToClipboard(
    context: Context,
    password: String,
    cleanupEnabled: Boolean,
    timeoutSeconds: Int,
    fieldLabel: String = "Password"
) {
    if (password.isEmpty()) {
        Toast.makeText(context, "No password to copy", Toast.LENGTH_SHORT).show()
        return
    }
    val appContext = context.applicationContext
    val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val cleanupLabel = "$PASSWORD_CLIP_LABEL_PREFIX${UUID.randomUUID()}"
    val clip = ClipData.newPlainText(cleanupLabel, password).apply {
        // Hides the value from the Android 13+ clipboard preview and keyboard suggestions.
        description.extras = PersistableBundle().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            } else {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
    }
    clipboard.setPrimaryClip(clip)
    val timeout = timeoutSeconds.coerceIn(15, 600)
    Toast.makeText(
        context,
        if (cleanupEnabled) "$fieldLabel copied · clears in $timeout sec" else "$fieldLabel copied",
        Toast.LENGTH_SHORT
    ).show()
    if (cleanupEnabled) {
        // Persist the deadline so a killed process can still clear the clip on next launch.
        val clearAt = SystemClock.elapsedRealtime() + timeout * 1_000L
        appContext.getSharedPreferences(CLIPBOARD_PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString(KEY_PENDING_LABEL, cleanupLabel)
            .putLong(KEY_PENDING_CLEAR_AT, clearAt)
            .putLong(KEY_PENDING_BOOT_ANCHOR, bootAnchorMillis())
            .apply()
        Handler(Looper.getMainLooper()).postDelayed({
            clearPasswordClipIfOurs(appContext, cleanupLabel)
        }, timeout * 1_000L)
    } else {
        forgetPendingCleanup(appContext)
    }
}

/** Clears a NullVault password clip whose timeout has passed, e.g. after the process was killed. */
fun clearExpiredPasswordClip(context: Context) {
    val appContext = context.applicationContext
    val preferences = appContext.getSharedPreferences(CLIPBOARD_PREFERENCES, Context.MODE_PRIVATE)
    val label = preferences.getString(KEY_PENDING_LABEL, null) ?: return
    val clearAt = preferences.getLong(KEY_PENDING_CLEAR_AT, 0L)
    // elapsedRealtime resets on reboot, and a reboot clears the clipboard anyway.
    val sameBoot = kotlin.math.abs(preferences.getLong(KEY_PENDING_BOOT_ANCHOR, 0L) - bootAnchorMillis()) < 5_000L
    if (!sameBoot || SystemClock.elapsedRealtime() >= clearAt) clearPasswordClipIfOurs(appContext, label)
}

/** Clears any pending NullVault password clip now, e.g. on a manual vault lock. */
fun clearPendingPasswordClip(context: Context) {
    val appContext = context.applicationContext
    val label = appContext.getSharedPreferences(CLIPBOARD_PREFERENCES, Context.MODE_PRIVATE)
        .getString(KEY_PENDING_LABEL, null) ?: return
    clearPasswordClipIfOurs(appContext, label)
}

private fun clearPasswordClipIfOurs(context: Context, label: String) {
    val preferences = context.getSharedPreferences(CLIPBOARD_PREFERENCES, Context.MODE_PRIVATE)
    // A newer copy owns the cleanup; leave it alone.
    if (preferences.getString(KEY_PENDING_LABEL, null) != label) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    // On Android 10+ a background app cannot read the clipboard and gets null here.
    // In that case the clip cannot be verified, so clear it rather than leave a password behind.
    val currentLabel = runCatching { clipboard.primaryClipDescription?.label?.toString() }.getOrNull()
    if (currentLabel == null || currentLabel == label) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) clipboard.clearPrimaryClip()
        else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
    }
    forgetPendingCleanup(context)
}

private fun forgetPendingCleanup(context: Context) {
    context.getSharedPreferences(CLIPBOARD_PREFERENCES, Context.MODE_PRIVATE).edit()
        .remove(KEY_PENDING_LABEL)
        .remove(KEY_PENDING_CLEAR_AT)
        .remove(KEY_PENDING_BOOT_ANCHOR)
        .apply()
}

/** Wall-clock time of boot; stable within one boot, changes after a reboot. */
private fun bootAnchorMillis(): Long = System.currentTimeMillis() - SystemClock.elapsedRealtime()
