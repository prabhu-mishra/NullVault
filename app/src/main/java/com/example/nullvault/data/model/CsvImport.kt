package com.example.nullvault.data.model

import com.example.nullvault.utils.Totp

data class CsvImportResult(
    val items: List<Account>,
    val sourceName: String,
    val duplicatesSkipped: Int,
    val unsupportedSkipped: Int,
    val emptySkipped: Int
)

class CsvImportException(message: String) : Exception(message)

/**
 * Imports password-manager CSV exports by matching column names, so one parser handles
 * Chrome/Edge/Brave, Firefox, Bitwarden, KeePass(XC), 1Password and LastPass.
 */
object CsvImporter {
    private val NAME = listOf("name", "title")
    private val URL = listOf("url", "login_uri", "website", "uri", "web site", "login url")
    private val USERNAME = listOf("username", "login_username", "login", "email", "user name", "user")
    private val PASSWORD = listOf("password", "login_password")
    private val NOTES = listOf("notes", "note", "extra", "comments", "comment")
    private val TOTP = listOf("totp", "login_totp", "otpauth", "one-time password", "otp")
    private val FOLDER = listOf("folder", "group", "grouping", "category")
    private val FAVORITE = listOf("favorite", "fav", "favourite")
    private val TYPE = listOf("type")
    private val PASSWORD_CHANGED = listOf("timepasswordchanged")

    fun import(
        text: String,
        existing: List<Account>,
        categories: List<String>,
        now: Long = System.currentTimeMillis()
    ): CsvImportResult {
        val rows = parseCsv(text.removePrefix("\uFEFF")).filter { row -> row.any(String::isNotBlank) }
        if (rows.isEmpty()) throw CsvImportException("The file is empty.")
        val header = rows.first().map { it.trim().lowercase() }
        fun column(names: List<String>) = names.firstNotNullOfOrNull { name -> header.indexOf(name).takeIf { it >= 0 } }

        val passwordColumn = column(PASSWORD)
        val nameColumn = column(NAME)
        val urlColumn = column(URL)
        if (passwordColumn == null || (nameColumn == null && urlColumn == null)) {
            throw CsvImportException("This doesn't look like a password export. NullVault needs a header row with a password column and a name, title or URL column.")
        }
        val usernameColumn = column(USERNAME)
        val notesColumn = column(NOTES)
        val totpColumn = column(TOTP)
        val folderColumn = column(FOLDER)
        val favoriteColumn = column(FAVORITE)
        val typeColumn = column(TYPE)
        val changedColumn = column(PASSWORD_CHANGED)

        val seen = existing.map(::duplicateKey).toMutableSet()
        var nextId = maxOf(now, (existing.maxOfOrNull { it.id } ?: 0L) + 1)
        val imported = mutableListOf<Account>()
        var duplicates = 0
        var unsupported = 0
        var empty = 0

        rows.drop(1).forEach { row ->
            fun cell(index: Int?) = index?.let { row.getOrNull(it) }?.trim().orEmpty()
            val type = when (cell(typeColumn).lowercase()) {
                "", "login" -> ItemType.Login
                "note", "securenote", "secure note" -> ItemType.Note
                else -> null
            }
            if (type == null) {
                unsupported++
                return@forEach
            }
            val url = cell(urlColumn)
            val username = cell(usernameColumn)
            val password = row.getOrNull(passwordColumn)?.takeIf { type == ItemType.Login }.orEmpty()
            val notes = cell(notesColumn)
            val name = cell(nameColumn).ifBlank { hostOf(url) }.ifBlank { username }
            if (name.isBlank() || (type == ItemType.Login && password.isEmpty() && username.isBlank()) || (type == ItemType.Note && notes.isBlank())) {
                empty++
                return@forEach
            }
            val folder = cell(folderColumn).substringAfterLast('/').trim()
            val category = categories.firstOrNull { it.equals(folder, ignoreCase = true) } ?: "Other"
            val changedAt = cell(changedColumn).toLongOrNull()?.takeIf { it in 1..now }
            val account = Account(
                id = nextId++,
                service = name,
                nickname = "",
                username = if (type == ItemType.Login) username else "",
                password = password,
                url = if (type == ItemType.Login) url else "",
                category = category,
                notes = notes,
                favorite = cell(favoriteColumn).lowercase() in setOf("1", "true", "yes", "y"),
                createdAt = now,
                updatedAt = now,
                totpSecret = cell(totpColumn).takeIf { type == ItemType.Login && Totp.isValid(it) }.orEmpty(),
                passwordUpdatedAt = changedAt ?: now,
                itemType = type
            )
            if (!seen.add(duplicateKey(account))) {
                duplicates++
                return@forEach
            }
            imported += account
        }
        return CsvImportResult(imported, detectSource(header), duplicates, unsupported, empty)
    }

    private fun duplicateKey(account: Account) =
        Triple(account.service.trim().lowercase(), account.username.trim().lowercase(), account.password + "\u0000" + account.notes.takeIf { account.itemType == ItemType.Note }.orEmpty())

    /** "https://www.example.com/login" -> "example.com". */
    internal fun hostOf(url: String): String {
        val withoutScheme = url.trim().substringAfter("://")
        return withoutScheme.substringBefore('/').substringBefore('?').substringBefore(':')
            .substringAfter('@').removePrefix("www.").lowercase()
    }

    private fun detectSource(header: List<String>): String = when {
        "login_uri" in header -> "Bitwarden"
        "httprealm" in header || "guid" in header -> "Firefox"
        "grouping" in header -> "LastPass"
        "otpauth" in header -> "1Password"
        "group" in header && "title" in header -> "KeePass"
        "name" in header && "url" in header -> "browser"
        else -> "CSV"
    }

    /** RFC 4180: quoted fields, doubled quotes, commas and line breaks inside quotes, CRLF or LF. */
    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < text.length) {
            val char = text[index]
            if (inQuotes) {
                when {
                    char == '"' && text.getOrNull(index + 1) == '"' -> { field.append('"'); index++ }
                    char == '"' -> inQuotes = false
                    else -> field.append(char)
                }
            } else {
                when (char) {
                    '"' -> inQuotes = true
                    ',' -> { row += field.toString(); field.clear() }
                    '\r' -> Unit
                    '\n' -> { row += field.toString(); field.clear(); rows += row; row = mutableListOf() }
                    else -> field.append(char)
                }
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row
        }
        return rows
    }
}
