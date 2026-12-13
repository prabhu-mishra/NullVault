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
            fun keep(account: Account) {
                if (seen.add(duplicateKey(account))) imported += account else duplicates++
            }
            val folder = cell(folderColumn).substringAfterLast('/').trim()
            val category = categories.firstOrNull { it.equals(folder, ignoreCase = true) } ?: "Other"
            val favorite = cell(favoriteColumn).lowercase() in setOf("1", "true", "yes", "y")

            // LastPass exports secure notes, cards and Wi-Fi as rows with the URL "http://sn".
            if (cell(urlColumn).equals(LASTPASS_SECURE_NOTE_URL, ignoreCase = true)) {
                val item = lastPassItem(cell(nameColumn), row.getOrNull(notesColumn ?: -1).orEmpty())
                if (item == null) {
                    empty++
                } else {
                    keep(item.copy(id = nextId++, category = category, favorite = favorite, createdAt = now, updatedAt = now, passwordUpdatedAt = now))
                }
                return@forEach
            }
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
                favorite = favorite,
                createdAt = now,
                updatedAt = now,
                totpSecret = cell(totpColumn).takeIf { type == ItemType.Login && Totp.isValid(it) }.orEmpty(),
                passwordUpdatedAt = changedAt ?: now,
                itemType = type
            )
            keep(account)
        }
        return CsvImportResult(imported, detectSource(header), duplicates, unsupported, empty)
    }

    /**
     * Turns a LastPass secure-note row into a note, card or Wi-Fi item. Typed notes start with
     * "NoteType:" followed by "Key:Value" lines; free text after "Notes:" becomes the item's notes.
     * Note types NullVault has no fields for (bank accounts, addresses, ...) keep all their text as a note.
     */
    internal fun lastPassItem(name: String, extra: String): Account? {
        val lines = extra.replace("\r\n", "\n").lines()
        val noteType = lines.firstOrNull()?.takeIf { it.startsWith("NoteType:") }?.substringAfter(':')?.trim()
        val fields = mutableMapOf<String, String>()
        var notes = ""
        if (noteType != null) {
            for ((index, line) in lines.withIndex().drop(1)) {
                if (line.startsWith("Notes:")) {
                    notes = (listOf(line.removePrefix("Notes:")) + lines.drop(index + 1)).joinToString("\n").trim()
                    break
                }
                val key = line.substringBefore(':', "").trim().lowercase()
                if (key.isNotEmpty()) fields[key] = line.substringAfter(':').trim()
            }
        }
        fun field(key: String) = fields[key].orEmpty()
        val base = Account(id = 0, service = name, nickname = "", username = "", password = "", url = "", category = "Other", notes = "", favorite = false, createdAt = 0, updatedAt = 0)
        val item = when (noteType?.lowercase()) {
            "credit card" -> base.copy(
                itemType = ItemType.Card,
                cardholderName = field("name on card"),
                cardNumber = CardNumbers.digits(field("number")),
                cardExpiry = lastPassExpiry(field("expiration date")),
                cardSecurityCode = field("security code"),
                notes = notes
            )
            "wi-fi password" -> base.copy(
                itemType = ItemType.Wifi,
                service = field("ssid").ifBlank { name },
                password = field("password"),
                wifiSecurity = wifiSecurityOf(field("authentication")),
                notes = notes
            )
            else -> base.copy(itemType = ItemType.Note, notes = extra.trim())
        }
        val hasContent = when (item.itemType) {
            ItemType.Card -> item.cardNumber.isNotEmpty() || item.cardholderName.isNotBlank()
            ItemType.Wifi -> item.password.isNotEmpty()
            else -> item.notes.isNotBlank()
        }
        return item.takeIf { hasContent && it.service.isNotBlank() }
    }

    /** "January,2027", "01/2027" or "1,27" -> "01/27"; anything else -> "". */
    internal fun lastPassExpiry(value: String): String {
        val parts = value.split(',', '/', ' ', '-').map(String::trim).filter(String::isNotEmpty)
        if (parts.size != 2) return ""
        val month = parts[0].toIntOrNull()
            ?: MONTHS.indexOfFirst { parts[0].lowercase().startsWith(it) }.takeIf { it >= 0 }?.plus(1)
            ?: return ""
        val year = parts[1].takeIf { it.all(Char::isDigit) && it.length in setOf(2, 4) }?.takeLast(2) ?: return ""
        if (month !in 1..12) return ""
        return "%02d/%s".format(java.util.Locale.ROOT, month, year)
    }

    private fun wifiSecurityOf(authentication: String): String {
        val value = authentication.lowercase()
        return when {
            "wep" in value -> "WEP"
            value.isBlank() || "wpa" in value -> WifiSecurity.options.first()
            "open" in value || "none" in value -> "None"
            else -> WifiSecurity.options.first()
        }
    }

    private const val LASTPASS_SECURE_NOTE_URL = "http://sn"
    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    private fun duplicateKey(account: Account) =
        Triple(
            account.service.trim().lowercase(),
            account.username.trim().lowercase(),
            listOf(
                account.password,
                account.notes.takeIf { account.itemType == ItemType.Note }.orEmpty(),
                CardNumbers.digits(account.cardNumber)
            ).joinToString("\u0000")
        )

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
