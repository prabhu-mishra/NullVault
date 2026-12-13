package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.CsvImportException
import com.example.nullvault.data.model.CsvImporter
import com.example.nullvault.data.model.ItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImportTest {
    private val categories = listOf("Personal", "Work", "Social", "Finance", "Other")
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

    @Test
    fun importsLastPassCardsWifiAndNotes() {
        val csv = "url,username,password,totp,extra,name,grouping,fav\n" +
            "http://sn,,,,\"NoteType:Credit Card\nLanguage:en-US\nName on Card:Jane Doe\nType:Visa\nNumber:4111 1111 1111 1111\nSecurity Code:123\nStart Date:,\nExpiration Date:August,2029\nNotes:Travel card\",Visa,Finance,1\n" +
            "http://sn,,,,\"NoteType:Wi-Fi Password\nLanguage:en-US\nSSID:HomeNet\nPassword:wifi-pass-1\nConnection Type:\nAuthentication:WPA2 Personal\nNotes:\",Home Wi-Fi,,0\n" +
            "http://sn,,,,Gate code 4321,Gate,,0\n" +
            "http://sn,,,,\"NoteType:Bank Account\nBank Name:Example Bank\nAccount Number:123\",Bank,,0\n" +
            "https://example.com,me,pw,,,Example,,0\n"
        val result = import(csv)
        assertEquals("LastPass", result.sourceName)
        assertEquals(0, result.unsupportedSkipped)
        val byName = result.items.associateBy { it.service }

        val card = byName.getValue("Visa")
        assertEquals(ItemType.Card, card.itemType)
        assertEquals("Jane Doe", card.cardholderName)
        assertEquals("4111111111111111", card.cardNumber)
        assertEquals("08/29", card.cardExpiry)
        assertEquals("123", card.cardSecurityCode)
        assertEquals("Travel card", card.notes)
        assertEquals("Finance", card.category)
        assertTrue(card.favorite)

        val wifi = byName.getValue("HomeNet")
        assertEquals(ItemType.Wifi, wifi.itemType)
        assertEquals("wifi-pass-1", wifi.password)
        assertEquals("WPA/WPA2/WPA3", wifi.wifiSecurity)
        assertEquals("", wifi.notes)

        assertEquals(ItemType.Note, byName.getValue("Gate").itemType)
        assertEquals("Gate code 4321", byName.getValue("Gate").notes)
        // Note types without matching fields keep their text instead of being dropped.
        assertTrue("Account Number:123" in byName.getValue("Bank").notes)
        assertEquals(ItemType.Login, byName.getValue("Example").itemType)
    }

    @Test
    fun differentCardsWithTheSameNameAreNotDuplicates() {
        fun row(number: String) = "http://sn,,,,\"NoteType:Credit Card\nName on Card:J\nNumber:$number\",Card,,0\n"
        val result = import("url,username,password,totp,extra,name,grouping,fav\n" + row("4111111111111111") + row("5555555555554444") + row("4111111111111111"))
        assertEquals(2, result.items.size)
        assertEquals(1, result.duplicatesSkipped)
    }

    @Test
    fun lastPassExpiryFormats() {
        assertEquals("08/29", CsvImporter.lastPassExpiry("August,2029"))
        assertEquals("01/27", CsvImporter.lastPassExpiry("1,27"))
        assertEquals("12/30", CsvImporter.lastPassExpiry("12/2030"))
        assertEquals("", CsvImporter.lastPassExpiry(","))
        assertEquals("", CsvImporter.lastPassExpiry("13,2030"))
    }
}
