package com.example.nullvault

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/** Launcher long-press shortcuts. Created in code so they follow the installed application ID. */
object AppShortcuts {
    const val ACTION_SEARCH = "com.example.nullvault.action.SEARCH"
    const val ACTION_ADD_ITEM = "com.example.nullvault.action.ADD_ITEM"
    const val ACTION_GENERATE = "com.example.nullvault.action.GENERATE"
    private val actions = setOf(ACTION_SEARCH, ACTION_ADD_ITEM, ACTION_GENERATE)

    fun isShortcutAction(action: String?) = action in actions

    fun publish(context: Context) {
        fun shortcut(id: String, action: String, label: Int, icon: Int) =
            ShortcutInfoCompat.Builder(context, id)
                .setShortLabel(context.getString(label))
                .setIcon(IconCompat.createWithResource(context, icon))
                .setIntent(Intent(context, MainActivity::class.java).setAction(action))
                .build()
        val shortcuts = listOf(
            shortcut("search", ACTION_SEARCH, R.string.shortcut_search, R.drawable.ic_shortcut_search),
            shortcut("add", ACTION_ADD_ITEM, R.string.shortcut_add, R.drawable.ic_shortcut_add),
            shortcut("generate", ACTION_GENERATE, R.string.shortcut_generate, R.drawable.ic_shortcut_key)
        )
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts) }
    }
}
