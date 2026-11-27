package com.example.nullvault.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.util.UUID

fun copyToClipboard(context: Context, text: String, fieldLabel: String = "Value") {
    if (text.isBlank()) {
        Toast.makeText(context, "Nothing to copy", Toast.LENGTH_SHORT).show()
        return
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("NullVault", text))
    Toast.makeText(context, "$fieldLabel copied", Toast.LENGTH_SHORT).show()
}

fun copyPasswordToClipboard(context: Context, password: String, cleanupEnabled: Boolean, timeoutSeconds: Int) {
    if (password.isEmpty()) {
        Toast.makeText(context, "No password to copy", Toast.LENGTH_SHORT).show()
        return
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val cleanupLabel = "NullVault-password-${UUID.randomUUID()}"
    clipboard.setPrimaryClip(ClipData.newPlainText(cleanupLabel, password))
    Toast.makeText(
        context,
        if (cleanupEnabled) "Password copied · clears in ${timeoutSeconds.coerceIn(15, 600)} sec" else "Password copied",
        Toast.LENGTH_SHORT
    ).show()
    if (cleanupEnabled) {
        Handler(Looper.getMainLooper()).postDelayed({
            if (clipboard.primaryClipDescription?.label == cleanupLabel) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) clipboard.clearPrimaryClip()
                else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }, timeoutSeconds.coerceIn(15, 600) * 1_000L)
    }
}
