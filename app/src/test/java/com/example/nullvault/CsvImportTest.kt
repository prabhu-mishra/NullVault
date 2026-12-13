package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.CsvImportException
import com.example.nullvault.data.model.CsvImporter
import com.example.nullvault.data.model.ItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImportTest {
    private val categories = listOf("Personal", "Work", "Social", "Other")
    private val now = 1_800_000_000_000L

    private fun import(csv: String, existing: List<Account> = emptyList()) = CsvImporter.import(csv, existing, categories, now)

    @Test
    fun parsesQuotedFieldsCommasNewlinesAndEscapedQuotes() {
        val rows = CsvImporter.parseCsv("a,\"b, c\",\"say \"\"hi\"\"\"\r\n\"multi\nline\",,end\n")
        assertEquals(listOf(listOf("a", "b, c", "say \"hi\""), listOf("multi\nline", "", "end")), rows)
    }

    @Test
    fun importsChromeExport() {
        val result = import(
            "\uFEFFname,url,username,password,note\n" +
                "github.com,https://github.com/login,octo,\"p@ss,word\",work account\n" +
                "Example,https://example.com,,only-password,\n"
        )
        assertEquals("browser", result.sourceName)
        assertEquals(2, result.items.size)
        val github = result.items.first()
        assertEquals("github.com", github.service)
        assertEquals("octo", github.username)
        assertEquals("p@ss,word", github.password)
        assertEquals("work account", github.notes)
        assertEquals(ItemType.Login, github.itemType)
        assertEquals("Other", github.category)
    }

    @Test
    fun importsFirefoxExportUsingHostAsNameAndPasswordChangeTime() {
        val result = import(
            "\"url\",\"username\",\"password\",\"httpRealm\",\"formActionOrigin\",\"guid\",\"timeCreated\",\"timeLastUsed\",\"timePasswordChanged\"\n" +
                "\"https://www.reddit.com\",\"redditor\",\"hunter2-long\",,\"https://www.reddit.com\",\"{1}\",\"1600000000000\",\"1600000000000\",\"1650000000000\"\n"
        )
        assertEquals("Firefox", result.sourceName)
        val item = result.items.single()
        assertEquals("reddit.com", item.service)
        assertEquals(1_650_000_000_000L, item.passwordUpdatedAt)
    }

    @Test
    fun importsBitwardenLoginsNotesFoldersFavoritesAndTotp() {
        val result = import(
            "folder,favorite,type,name,notes,fields,reprompt,login_uri,login_username,login_password,login_totp\n" +
                "Social,1,login,Discord,,,0,https://discord.com,gamer,discord-pass,GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ\n" +
                ",,note,Wi-Fi at mum's,\"SSID: Home\nKey: abc\",,0,,,,\n" +
                ",,card,My Visa,,,0,,,,\n" +
                ",,login,Bad TOTP,,,0,https://x.com,u,p,not-a-key!\n"
        )
        assertEquals("Bitwarden", result.sourceName)
        assertEquals(1, result.unsupportedSkipped)
        val discord = result.items.first { it.service == "Discord" }
        assertEquals("Social", discord.category)
        assertTrue(discord.favorite)
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", discord.totpSecret)
        val note = result.items.first { it.itemType == ItemType.Note }
        assertEquals("SSID: Home\nKey: abc", note.notes)
        assertEquals("", note.password)
        assertEquals("", result.items.first { it.service == "Bad TOTP" }.totpSecret)
    }

    @Test
    fun importsKeePassWithNestedGroups() {
        val result = import(
            "\"Group\",\"Title\",\"Username\",\"Password\",\"URL\",\"Notes\",\"TOTP\",\"Icon\",\"Last Modified\",\"Created\"\n" +
                "\"Root/Work\",\"Jira\",\"me\",\"jira-pass\",\"https://jira.example.com\",\"\",\"\",\"0\",\"\",\"\"\n"
        )
        assertEquals("KeePass", result.sourceName)
        assertEquals("Work", result.items.single().category)
    }

    @Test
    fun skipsDuplicatesAgainstVaultAndWithinFile() {
        val existing = listOf(Account(5, "GitHub", "", "octo", "same-pass", "", "Other", "", false, 1, 1))
        val result = import(
            "name,url,username,password\n" +
                "github,https://github.com,OCTO,same-pass\n" +
                "Mail,https://mail.example,me,mail-pass\n" +
                "Mail,https://mail.example,me,mail-pass\n" +
                "Empty,https://empty.example,,\n",
            existing
        )
        assertEquals(listOf("Mail"), result.items.map { it.service })
        assertEquals(2, result.duplicatesSkipped)
        assertEquals(1, result.emptySkipped)
    }

    @Test
    fun assignsUniqueIdsAboveExistingOnes() {
        val existing = listOf(Account(now + 50, "Old", "", "", "x", "", "Other", "", false, 1, 1))
        val ids = import("name,password\nA,1\nB,2\nC,3\n", existing).items.map { it.id }
        assertEquals(3, ids.toSet().size)
        assertTrue(ids.all { it > now + 50 })
    }

    @Test(expected = CsvImportException::class)
    fun rejectsFilesWithoutPasswordColumn() {
        import("first,last,phone\nJane,Doe,123\n")
    }

    @Test
    fun hostExtraction() {
        assertEquals("example.com", CsvImporter.hostOf("https://user@www.example.com:8443/path?q=1"))
        assertEquals("example.com", CsvImporter.hostOf("example.com/login"))
        assertEquals("", CsvImporter.hostOf(""))
    }
}
