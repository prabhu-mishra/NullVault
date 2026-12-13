package com.example.nullvault

import com.example.nullvault.ui.components.ServiceIconKind
import com.example.nullvault.ui.components.resolveServiceIconKind
import com.example.nullvault.ui.components.serviceIconLogoResource
import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceIconResolverTest {
    @Test
    fun collectedServiceNamesResolveToTheirIconKinds() {
        val cases = mapOf(
            "Canva" to ServiceIconKind.Canva,
            "Clash of Clans" to ServiceIconKind.ClashOfClans,
            "Codex" to ServiceIconKind.Codex,
            "Lords Mobile" to ServiceIconKind.LordsMobile,
            "Pokémon GO" to ServiceIconKind.PokemonGo,
            "Discord" to ServiceIconKind.Discord,
            "Gemini" to ServiceIconKind.Gemini,
            "Google Search" to ServiceIconKind.GoogleSearch,
            "Google" to ServiceIconKind.Google,
            "Google Account" to ServiceIconKind.Google,
            "BGMI" to ServiceIconKind.BGMI,
            "Battlegrounds Mobile India" to ServiceIconKind.BGMI,
            "PUBG Mobile" to ServiceIconKind.PUBGMobile,
            "Codex CLI" to ServiceIconKind.Codex,
            "CoC" to ServiceIconKind.ClashOfClans,
            "X" to ServiceIconKind.XTwitter,
            "Twitter" to ServiceIconKind.XTwitter,
            "Steam" to ServiceIconKind.Steam,
            "Pokemon GO" to ServiceIconKind.PokemonGo
        )

        cases.forEach { (name, kind) ->
            assertEquals(name, kind, resolveServiceIconKind(name, ""))
        }
    }

    @Test
    fun collectedServiceDomainsResolveWithoutSubstringMatches() {
        val cases = listOf(
            ServiceIconKind.ClashOfClans to "accounts.clashofclans.com",
            ServiceIconKind.Codex to "www.openai.com/codex",
            ServiceIconKind.GoogleSearch to "search.google.com",
            ServiceIconKind.GoogleSearch to "https://www.google.com/search?q=icons",
            ServiceIconKind.Gemini to "gemini.google.com",
            ServiceIconKind.PUBGMobile to "www.pubgmobile.com",
            ServiceIconKind.XTwitter to "x.com",
            ServiceIconKind.XTwitter to "www.twitter.com",
            ServiceIconKind.Steam to "store.steampowered.com",
            ServiceIconKind.Discord to "discord.com",
            ServiceIconKind.Canva to "www.canva.com",
            ServiceIconKind.PokemonGo to "pokemongolive.com",
            ServiceIconKind.LordsMobile to "lordsmobile.igg.com",
            ServiceIconKind.Roblox to "www.roblox.com",
            ServiceIconKind.Telegram to "telegram.org"
        )

        cases.forEach { (kind, url) ->
            assertEquals(url, kind, resolveServiceIconKind("", url))
        }
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("", "https://www.google.com"))
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("", "https://accounts.google.com"))
        assertEquals(ServiceIconKind.GoogleSearch, resolveServiceIconKind("", "https://google.com/search?q=icons"))
        assertEquals(ServiceIconKind.GoogleSearch, resolveServiceIconKind("", "https://search.google.com"))
        assertEquals(ServiceIconKind.Gemini, resolveServiceIconKind("", "https://gemini.google.com"))
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("Google", "https://gemini.google.com"))
        assertEquals(ServiceIconKind.BGMI, resolveServiceIconKind("", "https://www.battlegroundsmobileindia.com"))
        assertEquals(ServiceIconKind.PUBGMobile, resolveServiceIconKind("", "https://www.pubgmobile.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "x-login.example.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "pubgmobile.example.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "battlegroundsmobileindia.example.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "pubgmobile.com.evil.example"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "discord.com.evil.example"))
    }

    @Test
    fun productAndAccountAliasesNormalizePunctuationAndCase() {
        val cases = mapOf(
            "Codex CLI" to ServiceIconKind.Codex,
            "OpenAI Codex" to ServiceIconKind.Codex,
            "ChatGPT Plus" to ServiceIconKind.ChatGPT,
            "ChatGPT Plus Account" to ServiceIconKind.ChatGPT,
            "Claude Code" to ServiceIconKind.ClaudeCode,
            "Claude Code Account" to ServiceIconKind.ClaudeCode,
            "Google Account" to ServiceIconKind.Google,
            "Discord Account" to ServiceIconKind.Discord,
            "Steam Account" to ServiceIconKind.Steam,
            "Epic Games Account" to ServiceIconKind.EpicGames,
            "Epic Games Store Account" to ServiceIconKind.EpicGames,
            "Riot Games Account" to ServiceIconKind.RiotGames,
            "Nintendo Switch Account" to ServiceIconKind.Nintendo,
            "Ubisoft Connect Account" to ServiceIconKind.Ubisoft
        )

        cases.forEach { (name, kind) ->
            assertEquals(name, kind, resolveServiceIconKind(name, ""))
        }
        assertEquals(ServiceIconKind.Codex, resolveServiceIconKind("  OPEN.AI-codex ", ""))
    }

    @Test
    fun supportedGamingServicesResolveByNameAndHost() {
        val cases = listOf(
            "Steam" to "store.steampowered.com",
            "Epic Games" to "store.epicgames.com",
            "Riot Games" to "account.riotgames.com",
            "PlayStation" to "www.playstation.com",
            "Xbox" to "login.xbox.com",
            "Nintendo" to "accounts.nintendo.com",
            "Minecraft" to "www.minecraft.net",
            "Roblox" to "www.roblox.com",
            "EA" to "myaccount.ea.com",
            "Ubisoft" to "connect.ubisoft.com"
        )

        cases.forEach { (name, url) ->
            assertEquals(name, resolveServiceIconKind(name, ""), resolveServiceIconKind("$name Account", url))
        }
    }

    @Test
    fun requestedGameAndAppNamesResolveWithoutLooseSubstringMatching() {
        val aliases = mapOf(
            "Clash of Clans" to ServiceIconKind.ClashOfClans,
            "CoC" to ServiceIconKind.ClashOfClans,
            "Lords Mobile" to ServiceIconKind.LordsMobile,
            "BGMI" to ServiceIconKind.BGMI,
            "Battlegrounds Mobile India" to ServiceIconKind.BGMI,
            "Subway Surfers" to ServiceIconKind.SubwaySurfers,
            "Subway Surf" to ServiceIconKind.SubwaySurfers,
            "Pokémon GO" to ServiceIconKind.PokemonGo,
            "Pokemon GO" to ServiceIconKind.PokemonGo,
            "Kick" to ServiceIconKind.Kick,
            "Canva" to ServiceIconKind.Canva,
            "Telegram" to ServiceIconKind.Telegram
        )

        aliases.forEach { (name, kind) ->
            assertEquals(name, kind, resolveServiceIconKind(name, ""))
        }
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("Kickstarter", ""))
    }

    @Test
    fun requestedServiceDomainsMatchOnlyTheirOwnDomainBoundaries() {
        val cases = listOf(
            "Clash of Clans" to "accounts.clashofclans.com",
            "Lords Mobile" to "lordsmobile.igg.com",
            "BGMI" to "www.battlegroundsmobileindia.com",
            "Pokémon GO" to "pokemongolive.com",
            "Kick" to "kick.com",
            "Canva" to "www.canva.com",
            "Telegram" to "telegram.org"
        )

        cases.forEach { (service, host) ->
            assertEquals(service, resolveServiceIconKind(service, ""), resolveServiceIconKind("", host))
        }
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "clashofclans-login.example.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "supercell.com"))
    }

    @Test
    fun bgmiAndPubgMobileUseTheSameCollectedLogo() {
        val pubgMobileLogo = R.drawable.service_logo_pubg_mobile_collected

        assertEquals(pubgMobileLogo, serviceIconLogoResource(ServiceIconKind.BGMI))
        assertEquals(pubgMobileLogo, serviceIconLogoResource(ServiceIconKind.PUBGMobile))
    }

    @Test
    fun creationFormServiceNamesAndUrlsResolveToTheirLocalDrawables() {
        val cases = listOf(
            Triple("BGMI", "", R.drawable.service_logo_pubg_mobile_collected),
            Triple("PUBG Mobile", "", R.drawable.service_logo_pubg_mobile_collected),
            Triple("Codex CLI", "", R.drawable.service_logo_codex_collected),
            Triple("CoC", "", R.drawable.service_logo_clash_of_clans_collected),
            Triple("Discord", "", R.drawable.service_logo_discord),
            Triple("Canva", "", R.drawable.service_logo_canva_collected),
            Triple("Pokémon GO", "", R.drawable.service_logo_pokemon_go_collected),
            Triple("X / Twitter", "", R.drawable.service_logo_x_twitter_collected),
            Triple("Steam", "", R.drawable.service_logo_steam),
            Triple("Roblox", "", R.drawable.service_logo_roblox),
            Triple("Telegram", "", R.drawable.service_logo_telegram),
            Triple("Epic Games", "", R.drawable.service_logo_epic_games),
            Triple("PlayStation", "", R.drawable.service_logo_playstation),
            Triple("", "https://search.google.com", R.drawable.service_logo_google_search_collected),
            Triple("", "https://gemini.google.com", R.drawable.service_logo_gemini_collected),
            Triple("", "https://www.openai.com/codex", R.drawable.service_logo_codex_collected)
        )

        cases.forEach { (service, url, expectedDrawable) ->
            val kind = resolveServiceIconKind(service, url)
            assertEquals("$service $url", expectedDrawable, serviceIconLogoResource(kind))
        }
    }

    @Test
    fun servicesWithoutAFreeLogoUseBrandInitialsInsteadOfADrawing() {
        listOf("Lords Mobile", "Subway Surfers", "Xbox", "Nintendo", "Minecraft").forEach { service ->
            val kind = resolveServiceIconKind(service, "")
            assertEquals(service, null, serviceIconLogoResource(kind))
        }
    }

    @Test
    fun hostMatchingHonorsDomainBoundariesAndSubdomains() {
        assertEquals(ServiceIconKind.Steam, resolveServiceIconKind("", "https://store.steampowered.com/login"))
        assertEquals(ServiceIconKind.Steam, resolveServiceIconKind("", "steamcommunity.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "steam-login.example.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("", "notsteam.com"))
    }

    @Test
    fun explicitNameKeepsPrecedenceOverUrl() {
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("Google Account", "https://discord.com"))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("Website", "https://store.steampowered.com"))
    }

    @Test
    fun unknownAndBlankNamesUseWebsiteInitialsAndGamingFallbacks() {
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("My Service", "https://example.net"))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("", ""))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("Unknown Service", ""))
        assertEquals(ServiceIconKind.GenericGaming, resolveServiceIconKind("Other Game", ""))
        assertEquals(ServiceIconKind.GenericGaming, resolveServiceIconKind("Unknown Gaming Service", ""))
    }

    @Test
    fun ambiguousFormerAliasesDoNotStealOtherNames() {
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("in", ""))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("ps", ""))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("meta", ""))
    }
}
