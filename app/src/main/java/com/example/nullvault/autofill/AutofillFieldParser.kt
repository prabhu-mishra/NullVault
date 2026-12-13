package com.example.nullvault.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.service.autofill.SaveInfo
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

/** The login fields found on a screen, plus where the screen came from. */
@RequiresApi(Build.VERSION_CODES.O)
data class LoginFields(
    val usernameId: AutofillId?,
    val passwordId: AutofillId?,
    val packageName: String,
    val webDomain: String?
) {
    val ids: List<AutofillId> get() = listOfNotNull(usernameId, passwordId)
}

/**
 * Finds username and password fields: autofill hints first, then input types, HTML attributes,
 * and finally view ids and hint text.
 */
@RequiresApi(Build.VERSION_CODES.O)
object AutofillFieldParser {
    private enum class Kind { Username, Password, Other }

    fun parse(structure: AssistStructure): LoginFields? {
        var username: AutofillId? = null
        var password: AutofillId? = null
        var lastTextField: AutofillId? = null
        var usernameGuess: AutofillId? = null
        var webDomain: String? = null

        fun visit(node: AssistStructure.ViewNode) {
            if (webDomain == null) node.webDomain?.takeIf(String::isNotBlank)?.let { webDomain = it }
            val id = node.autofillId
            if (id != null && node.autofillType == View.AUTOFILL_TYPE_TEXT && node.visibility == View.VISIBLE) {
                when (classify(node)) {
                    Kind.Password -> if (password == null) {
                        password = id
                        if (username == null) usernameGuess = lastTextField
                    }
                    Kind.Username -> if (username == null) username = id
                    Kind.Other -> if (isEditable(node)) lastTextField = id
                }
            }
            for (index in 0 until node.childCount) visit(node.getChildAt(index))
        }
        for (index in 0 until structure.windowNodeCount) visit(structure.getWindowNodeAt(index).rootViewNode)

        val user = username ?: usernameGuess
        if (user == null && password == null) return null
        return LoginFields(user, password, structure.activityComponent.packageName, webDomain)
    }

    /** The text typed into the view with [id], if it is in [structure]. */
    fun textValue(structure: AssistStructure, id: AutofillId): String? {
        fun find(node: AssistStructure.ViewNode): String? {
            if (node.autofillId == id) return node.autofillValue?.takeIf { it.isText }?.textValue?.toString()
            for (index in 0 until node.childCount) find(node.getChildAt(index))?.let { return it }
            return null
        }
        for (index in 0 until structure.windowNodeCount) find(structure.getWindowNodeAt(index).rootViewNode)?.let { return it }
        return null
    }

    private fun classify(node: AssistStructure.ViewNode): Kind {
        node.autofillHints?.map(String::lowercase)?.let { hints ->
            if (hints.any { "password" in it }) return Kind.Password
            if (hints.any { it == View.AUTOFILL_HINT_USERNAME.lowercase() || it == View.AUTOFILL_HINT_EMAIL_ADDRESS.lowercase() || "username" in it || "email" in it }) {
                return Kind.Username
            }
        }
        val inputType = node.inputType
        if (inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT) {
            when (inputType and InputType.TYPE_MASK_VARIATION) {
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> return Kind.Password
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> return Kind.Username
            }
        }
        node.htmlInfo?.attributes?.let { attributes ->
            val map = attributes.associate { it.first.lowercase() to it.second.orEmpty().lowercase() }
            when (map["type"]) {
                "password" -> return Kind.Password
                "email" -> return Kind.Username
            }
            if (map["autocomplete"]?.let { "username" in it || "email" in it } == true) return Kind.Username
            val nameOrId = "${map["name"].orEmpty()} ${map["id"].orEmpty()}"
            if (USER_WORDS.any { it in nameOrId }) return Kind.Username
        }
        val text = "${node.idEntry.orEmpty()} ${node.hint.orEmpty()}".lowercase()
        if ("pass" in text || "pwd" in text) return Kind.Password
        if (USER_WORDS.any { it in text }) return Kind.Username
        return Kind.Other
    }

    private fun isEditable(node: AssistStructure.ViewNode) =
        node.className?.contains("EditText") == true || node.htmlInfo?.tag.equals("input", ignoreCase = true)

    private val USER_WORDS = listOf("user", "email", "e-mail", "login", "account", "phone")
}

/** Offers to save the login after the user signs in. Without a password field there is nothing to save. */
@RequiresApi(Build.VERSION_CODES.O)
internal fun saveInfoFor(usernameId: AutofillId?, passwordId: AutofillId?): SaveInfo? {
    if (passwordId == null) return null
    val type = SaveInfo.SAVE_DATA_TYPE_PASSWORD or (if (usernameId != null) SaveInfo.SAVE_DATA_TYPE_USERNAME else 0)
    return SaveInfo.Builder(type, arrayOf(passwordId))
        .apply { usernameId?.let { setOptionalIds(arrayOf(it)) } }
        // Many login screens stay on the same activity after signing in.
        .setFlags(SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE)
        .build()
}
