package com.example.nullvault.data.model

/**
 * Picks the saved logins to offer for an app or website. Pure logic so it can be unit-tested;
 * the autofill service supplies the requesting package name and, for browsers, the web domain.
 */
object AutofillMatcher {
    private const val EXACT = 3
    private const val NAME_MATCHES_LABEL = 2
    private const val NAME_IN_PACKAGE = 1

    /** Two-part public suffixes common enough to matter for "registrable domain" matching. */
    private val TWO_PART_SUFFIXES = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk", "com.au", "net.au", "org.au", "co.in", "net.in", "org.in",
        "co.jp", "ne.jp", "com.br", "com.mx", "co.nz", "co.za", "com.sg", "com.tr", "com.cn", "co.kr"
    )

    /** Generic package/domain parts that say nothing about which service it is. */
    private val NOISE = setOf("com", "org", "net", "app", "android", "www", "mobile", "m", "login", "auth", "accounts", "account", "io", "co")

    fun match(accounts: List<Account>, packageName: String, webDomain: String?): List<Account> {
        val domain = webDomain?.trim()?.lowercase()?.removePrefix("www.")?.takeIf(String::isNotBlank)
        val targetBase = domain?.let(::baseDomain)
        val labels = (domain?.split('.') ?: packageName.lowercase().split('.'))
            .filter { it.length >= 3 && it !in NOISE }
            .toSet()
        val searchable = (domain ?: packageName).lowercase().filter(Char::isLetterOrDigit)

        return accounts.asSequence()
            .filter { it.itemType == ItemType.Login && (it.username.isNotBlank() || it.password.isNotEmpty()) }
            .mapNotNull { account ->
                val score = score(account, domain, targetBase, packageName, labels, searchable)
                if (score > 0) account to score else null
            }
            .sortedWith(compareByDescending<Pair<Account, Int>> { it.second }
                .thenByDescending { it.first.favorite }
                .thenBy { it.first.service.lowercase() })
            .map { it.first }
            .toList()
    }

    private fun score(account: Account, domain: String?, targetBase: String?, packageName: String, labels: Set<String>, searchable: String): Int {
        val url = account.url.trim()
        if (url.startsWith("androidapp://", ignoreCase = true)) {
            return if (domain == null && url.substringAfter("://").trimEnd('/').equals(packageName, true)) EXACT else 0
        }
        val accountBase = hostOf(url).takeIf(String::isNotBlank)?.let(::baseDomain)
        if (domain != null && accountBase != null) {
            // A login saved for another website must never be offered to this one.
            return if (accountBase == targetBase) EXACT else 0
        }
        val name = account.service.lowercase().filter(Char::isLetterOrDigit)
        if (name.length < 3) return 0
        if (name in labels) return NAME_MATCHES_LABEL
        if (domain == null && accountBase != null && accountBase.substringBefore('.') in labels) return NAME_MATCHES_LABEL
        if (name.length >= 4 && searchable.contains(name)) return NAME_IN_PACKAGE
        return 0
    }

    /** "accounts.google.co.uk" -> "google.co.uk"; "mail.example.com" -> "example.com". */
    fun baseDomain(host: String): String {
        val parts = host.lowercase().trimEnd('.').split('.').filter(String::isNotEmpty)
        if (parts.size <= 2) return parts.joinToString(".")
        val lastTwo = parts.takeLast(2).joinToString(".")
        return if (lastTwo in TWO_PART_SUFFIXES) parts.takeLast(3).joinToString(".") else lastTwo
    }

    private fun hostOf(url: String): String = CsvImporter.hostOf(url)
}
