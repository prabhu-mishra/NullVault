package com.example.nullvault.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.R
import com.example.nullvault.ui.theme.VaultSurfaceRaised
import java.net.URI
import java.text.Normalizer

enum class ServiceIconKind {
    Instagram, Facebook, Google, YouTube, Gmail, Microsoft, GitHub, OpenAI,
    Codex, ChatGPT, Claude, ClaudeCode, Discord, Steam, PlayStation, Xbox, Spotify, Netflix, Amazon,
    EpicGames, RiotGames, Nintendo, Minecraft, Roblox, EA, Ubisoft,
    ClashOfClans, LordsMobile, BGMI, SubwaySurfers, PokemonGo, Kick, Canva,
    Gemini, GoogleSearch, PUBGMobile, XTwitter,
    LinkedIn, Reddit, Telegram, WhatsApp, GenericGaming, GenericWebsite, Generic
}

private data class ServiceMark(
    val initials: String,
    val ink: Color,
    val background: Color,
    val logo: Int? = null,
    /** App-icon artwork that should fill the whole tile instead of sitting inside it. */
    val fillsTile: Boolean = false,
    /** Bold brand-coloured initials for services without a bundled logo. */
    val brandInitials: Boolean = false
)

/** Services with no freely usable logo get bold initials on their brand colour. */
private val brandInitialTiles = mapOf(
    ServiceIconKind.Xbox to ServiceMark("X", Color.White, Color(0xFF107C10), brandInitials = true),
    ServiceIconKind.Nintendo to ServiceMark("N", Color.White, Color(0xFFE60012), brandInitials = true),
    ServiceIconKind.LordsMobile to ServiceMark("LM", Color(0xFFF2C14E), Color(0xFF2B2350), brandInitials = true),
    ServiceIconKind.SubwaySurfers to ServiceMark("SS", Color.White, Color(0xFFF26B1D), brandInitials = true),
    ServiceIconKind.Minecraft to ServiceMark("MC", Color.White, Color(0xFF3C8527), brandInitials = true)
)

private val appIconArtwork = setOf(
    ServiceIconKind.ClashOfClans, ServiceIconKind.PokemonGo, ServiceIconKind.BGMI,
    ServiceIconKind.PUBGMobile, ServiceIconKind.Canva
)

/** Matches normalized service aliases or a parsed host suffix; arbitrary name substrings do not match. */
internal fun resolveServiceIconKind(service: String, url: String): ServiceIconKind {
    val name = service.normalizedServiceName()
    val byName = when (name) {
        "instagram", "insta", "ig" -> ServiceIconKind.Instagram
        "facebook", "fb" -> ServiceIconKind.Facebook
        "google", "googleaccount", "googleworkspace" -> ServiceIconKind.Google
        "youtube", "yt" -> ServiceIconKind.YouTube
        "gmail" -> ServiceIconKind.Gmail
        "microsoft", "microsoft365", "office365", "outlook", "hotmail" -> ServiceIconKind.Microsoft
        "github", "gh" -> ServiceIconKind.GitHub
        "openai" -> ServiceIconKind.OpenAI
        "codex", "codexcli", "openaicodex" -> ServiceIconKind.Codex
        "chatgpt", "chatgptplus", "chatgptplusaccount" -> ServiceIconKind.ChatGPT
        "claude" -> ServiceIconKind.Claude
        "claudecode", "claudecodeaccount" -> ServiceIconKind.ClaudeCode
        "discord", "discordaccount", "dc" -> ServiceIconKind.Discord
        "steam", "steamaccount" -> ServiceIconKind.Steam
        "playstation", "playstationaccount", "playstationnetwork", "playstationnetworkaccount", "psn" -> ServiceIconKind.PlayStation
        "xbox", "xboxaccount", "xboxlive", "xboxliveaccount" -> ServiceIconKind.Xbox
        "epicgames", "epicgamesaccount", "epic", "epicgamesstore", "epicgamesstoreaccount" -> ServiceIconKind.EpicGames
        "riotgames", "riotgamesaccount", "riot" -> ServiceIconKind.RiotGames
        "nintendo", "nintendoaccount", "nintendoswitch", "nintendoswitchaccount" -> ServiceIconKind.Nintendo
        "minecraft", "minecraftaccount" -> ServiceIconKind.Minecraft
        "roblox", "robloxaccount" -> ServiceIconKind.Roblox
        "ea", "easports", "eaaccount", "electronicarts" -> ServiceIconKind.EA
        "ubisoft", "ubisoftaccount", "ubisoftconnect", "ubisoftconnectaccount" -> ServiceIconKind.Ubisoft
        "clashofclans", "coc", "clashofclansaccount" -> ServiceIconKind.ClashOfClans
        "lordsmobile", "lordsmobileaccount" -> ServiceIconKind.LordsMobile
        "bgmi", "battlegroundsmobileindia", "battlegroundsmobileindiaaccount" -> ServiceIconKind.BGMI
        "subwaysurfers", "subwaysurf", "subwaysurfersaccount" -> ServiceIconKind.SubwaySurfers
        "pokemongo", "pokemongoaccount" -> ServiceIconKind.PokemonGo
        "kick", "kickaccount", "kickstreaming" -> ServiceIconKind.Kick
        "canva", "canvaaccount" -> ServiceIconKind.Canva
        "gemini", "googlegemini" -> ServiceIconKind.Gemini
        "googlesearch", "googlewebsearch" -> ServiceIconKind.GoogleSearch
        "pubg", "pubgmobile", "pubgmobileaccount" -> ServiceIconKind.PUBGMobile
        "x", "xaccount", "twitter", "twitteraccount", "twitterx", "xtwitter" -> ServiceIconKind.XTwitter
        "spotify" -> ServiceIconKind.Spotify
        "netflix" -> ServiceIconKind.Netflix
        "amazon", "amazonprime" -> ServiceIconKind.Amazon
        "linkedin" -> ServiceIconKind.LinkedIn
        "reddit" -> ServiceIconKind.Reddit
        "telegram", "telegramaccount", "tg" -> ServiceIconKind.Telegram
        "whatsapp", "wa" -> ServiceIconKind.WhatsApp
        "gaming", "games", "game", "gameaccount", "gamingaccount", "othergame",
        "unknowngame", "unknowngaming", "unknowngamingservice", "othergamingservice" -> ServiceIconKind.GenericGaming
        "website", "genericwebsite", "web" -> ServiceIconKind.GenericWebsite
        else -> null
    }
    if (byName != null) return byName

    val host = parseHost(url)
    if (host == "openai.com" && parsePath(url).trim('/').substringBefore('/').equals("codex", ignoreCase = true)) {
        return ServiceIconKind.Codex
    }
    if (host.matchesDomain("gemini.google.com")) return ServiceIconKind.Gemini
    if (host.matchesDomain("search.google.com")) return ServiceIconKind.GoogleSearch
    if (host == "google.com" && parsePath(url).trim('/').substringBefore('/').equals("search", ignoreCase = true)) {
        return ServiceIconKind.GoogleSearch
    }
    return when {
        host.matchesDomain("instagram.com") -> ServiceIconKind.Instagram
        host.matchesDomain("facebook.com") || host.matchesDomain("fb.com") -> ServiceIconKind.Facebook
        host.matchesDomain("gmail.com") -> ServiceIconKind.Gmail
        host.matchesDomain("google.com") || host.matchesDomain("googleusercontent.com") -> ServiceIconKind.Google
        host.matchesDomain("youtube.com") || host == "youtu.be" -> ServiceIconKind.YouTube
        host.matchesDomain("microsoft.com") || host.matchesDomain("outlook.com") || host.matchesDomain("hotmail.com") || host.matchesDomain("live.com") -> ServiceIconKind.Microsoft
        host.matchesDomain("github.com") -> ServiceIconKind.GitHub
        host.matchesDomain("chatgpt.com") -> ServiceIconKind.ChatGPT
        host.matchesDomain("openai.com") -> ServiceIconKind.OpenAI
        host.matchesDomain("claude.ai") -> ServiceIconKind.Claude
        host.matchesDomain("discord.com") || host.matchesDomain("discordapp.com") -> ServiceIconKind.Discord
        host.matchesDomain("steampowered.com") || host.matchesDomain("steamcommunity.com") -> ServiceIconKind.Steam
        host.matchesDomain("epicgames.com") -> ServiceIconKind.EpicGames
        host.matchesDomain("riotgames.com") -> ServiceIconKind.RiotGames
        host.matchesDomain("playstation.com") || host.matchesDomain("playstation.net") -> ServiceIconKind.PlayStation
        host.matchesDomain("xbox.com") || host.matchesDomain("xboxlive.com") -> ServiceIconKind.Xbox
        host.matchesDomain("nintendo.com") || host.matchesDomain("nintendo.net") -> ServiceIconKind.Nintendo
        host.matchesDomain("minecraft.net") || host.matchesDomain("minecraft.com") -> ServiceIconKind.Minecraft
        host.matchesDomain("roblox.com") -> ServiceIconKind.Roblox
        host.matchesDomain("ea.com") || host.matchesDomain("electronicarts.com") -> ServiceIconKind.EA
        host.matchesDomain("ubisoft.com") -> ServiceIconKind.Ubisoft
        host.matchesDomain("clashofclans.com") -> ServiceIconKind.ClashOfClans
        host.matchesDomain("lordsmobile.igg.com") -> ServiceIconKind.LordsMobile
        host.matchesDomain("battlegroundsmobileindia.com") -> ServiceIconKind.BGMI
        host.matchesDomain("pokemongolive.com") -> ServiceIconKind.PokemonGo
        host.matchesDomain("kick.com") -> ServiceIconKind.Kick
        host.matchesDomain("canva.com") -> ServiceIconKind.Canva
        host.matchesDomain("pubgmobile.com") -> ServiceIconKind.PUBGMobile
        host.matchesDomain("x.com") || host.matchesDomain("twitter.com") -> ServiceIconKind.XTwitter
        host.matchesDomain("spotify.com") -> ServiceIconKind.Spotify
        host.matchesDomain("netflix.com") -> ServiceIconKind.Netflix
        host.matchesDomain("amazon.com") || host.matchesDomain("amazon.co.uk") || host.matchesDomain("amazon.de") -> ServiceIconKind.Amazon
        host.matchesDomain("linkedin.com") -> ServiceIconKind.LinkedIn
        host.matchesDomain("reddit.com") -> ServiceIconKind.Reddit
        host.matchesDomain("telegram.org") || host.matchesDomain("t.me") -> ServiceIconKind.Telegram
        host.matchesDomain("whatsapp.com") || host.matchesDomain("wa.me") -> ServiceIconKind.WhatsApp
        host.isNotEmpty() -> ServiceIconKind.GenericWebsite
        else -> ServiceIconKind.Generic
    }
}

private fun parseHost(url: String): String = runCatching {
    val candidate = url.trim().let { if ("://" in it) it else "https://$it" }
    URI(candidate).host?.lowercase()?.removePrefix("www.").orEmpty()
}.getOrDefault("")

private fun parsePath(url: String): String = runCatching {
    val candidate = url.trim().let { if ("://" in it) it else "https://$it" }
    URI(candidate).path.orEmpty()
}.getOrDefault("")

private fun String.normalizedServiceName(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).filter(Char::isLetterOrDigit).lowercase()

private fun String.matchesDomain(domain: String): Boolean = this == domain || endsWith(".$domain")

private fun serviceMark(service: String, kind: ServiceIconKind): ServiceMark {
    val graphite = Color(0xFF25272B)
    val white = Color(0xFFF3F3F3)
    val fallback = when (kind) {
        ServiceIconKind.Instagram -> ServiceMark("IG", white, Color(0xFF49313F))
        ServiceIconKind.Facebook -> ServiceMark("f", Color(0xFFD7E4FF), Color(0xFF293D5B))
        ServiceIconKind.Google -> ServiceMark("G", white, Color(0xFF3C424B))
        ServiceIconKind.YouTube -> ServiceMark("YT", Color(0xFFFFDDDD), Color(0xFF512D30))
        ServiceIconKind.Gmail -> ServiceMark("M", Color(0xFFFFE7E7), Color(0xFF493638))
        ServiceIconKind.Microsoft -> ServiceMark("MS", Color(0xFFDDEAFF), Color(0xFF2E3E50))
        ServiceIconKind.GitHub -> ServiceMark("GH", white, graphite)
        ServiceIconKind.OpenAI -> ServiceMark("AI", white, Color(0xFF35433E))
        ServiceIconKind.Codex -> ServiceMark("CX", white, Color(0xFF35433E))
        ServiceIconKind.ChatGPT -> ServiceMark("CG", white, Color(0xFF35433E))
        ServiceIconKind.Claude -> ServiceMark("CL", Color(0xFFFFE6D8), Color(0xFF4A3B35))
        ServiceIconKind.ClaudeCode -> ServiceMark("CC", Color(0xFFFFE6D8), Color(0xFF4A3B35))
        ServiceIconKind.Discord -> ServiceMark("DC", Color(0xFFE0E1FF), Color(0xFF373852))
        ServiceIconKind.Steam -> ServiceMark("ST", Color(0xFFDDE5EF), Color(0xFF2D3743))
        ServiceIconKind.EpicGames -> ServiceMark("EG", white, Color(0xFF292929))
        ServiceIconKind.RiotGames -> ServiceMark("R", white, Color(0xFF552A2A))
        ServiceIconKind.PlayStation -> ServiceMark("PS", white, Color(0xFF303F58))
        ServiceIconKind.Xbox -> ServiceMark("X", Color(0xFFD9F1D9), Color(0xFF304530))
        ServiceIconKind.Nintendo -> ServiceMark("N", white, Color(0xFFB52A39))
        ServiceIconKind.Minecraft -> ServiceMark("MC", white, Color(0xFF40543A))
        ServiceIconKind.Roblox -> ServiceMark("RB", white, Color(0xFF292929))
        ServiceIconKind.EA -> ServiceMark("EA", white, Color(0xFF383838))
        ServiceIconKind.Ubisoft -> ServiceMark("U", white, Color(0xFF384C83))
        ServiceIconKind.ClashOfClans -> ServiceMark("CoC", white, Color(0xFF765A3A))
        ServiceIconKind.LordsMobile -> ServiceMark("LM", white, Color(0xFF393452))
        ServiceIconKind.BGMI -> ServiceMark("BG", white, Color(0xFF39475A))
        ServiceIconKind.SubwaySurfers -> ServiceMark("SS", white, Color(0xFF3A5670))
        ServiceIconKind.PokemonGo -> ServiceMark("GO", white, Color(0xFF3973A8))
        ServiceIconKind.Kick -> ServiceMark("K", Color(0xFF53FC18), Color(0xFF202420))
        ServiceIconKind.Canva -> ServiceMark("C", Color(0xFF3154AA), Color(0xFFEAF1FF))
        ServiceIconKind.Gemini -> ServiceMark("GM", white, Color(0xFF3C3C50))
        ServiceIconKind.GoogleSearch -> ServiceMark("G", white, Color(0xFF3C424B))
        ServiceIconKind.PUBGMobile -> ServiceMark("PG", white, Color(0xFF292929))
        ServiceIconKind.XTwitter -> ServiceMark("X", white, Color(0xFF202020))
        ServiceIconKind.Spotify -> ServiceMark("SP", Color(0xFFD8F0DE), Color(0xFF304638))
        ServiceIconKind.Netflix -> ServiceMark("N", Color(0xFFFFDEDE), Color(0xFF4D3032))
        ServiceIconKind.Amazon -> ServiceMark("a", white, Color(0xFF403B34))
        ServiceIconKind.LinkedIn -> ServiceMark("in", Color(0xFFDDEAFF), Color(0xFF304052))
        ServiceIconKind.Reddit -> ServiceMark("R/", Color(0xFFFFE0D8), Color(0xFF4B3732))
        ServiceIconKind.Telegram -> ServiceMark("TG", Color(0xFFD9EFFB), Color(0xFF304652))
        ServiceIconKind.WhatsApp -> ServiceMark("WA", Color(0xFFDFF0E2), Color(0xFF34473A))
        ServiceIconKind.GenericGaming -> ServiceMark("", white, Color(0xFF343840))
        ServiceIconKind.GenericWebsite -> ServiceMark("", white, VaultSurfaceRaised)
        ServiceIconKind.Generic -> ServiceMark(service.trim().take(2).uppercase().ifBlank { "NV" }, white, VaultSurfaceRaised)
    }
    brandInitialTiles[kind]?.let { return it }
    val logo = serviceIconLogoResource(kind)
    // Keep each logo legible on a neutral tile; Discord's white Clyde uses its brand Blurple tile.
    val logoBackground = when (kind) {
        ServiceIconKind.Discord -> Color(0xFF5865F2)
        ServiceIconKind.Kick -> Color(0xFF0B0E0F)
        ServiceIconKind.BGMI, ServiceIconKind.PUBGMobile -> Color(0xFF1B1B1B)
        else -> Color(0xFFFFFFFF)
    }
    return if (logo == null) fallback else fallback.copy(background = logoBackground, logo = logo, fillsTile = kind in appIconArtwork)
}

internal fun serviceIconLogoResource(kind: ServiceIconKind): Int? = when (kind) {
    ServiceIconKind.Instagram -> R.drawable.service_logo_instagram
    ServiceIconKind.Facebook -> R.drawable.service_logo_facebook
    ServiceIconKind.Google -> R.drawable.service_logo_google_collected
    ServiceIconKind.YouTube -> R.drawable.service_logo_youtube
    ServiceIconKind.Gmail -> R.drawable.service_logo_gmail
    ServiceIconKind.GitHub -> R.drawable.service_logo_github
    ServiceIconKind.OpenAI, ServiceIconKind.ChatGPT -> R.drawable.service_logo_openai
    ServiceIconKind.Codex -> R.drawable.service_logo_codex_collected
    ServiceIconKind.Claude -> R.drawable.service_logo_claude
    ServiceIconKind.ClaudeCode -> R.drawable.service_logo_claude_code
    ServiceIconKind.Discord -> R.drawable.service_logo_discord
    ServiceIconKind.Steam -> R.drawable.service_logo_steam
    ServiceIconKind.EpicGames -> R.drawable.service_logo_epic_games
    ServiceIconKind.RiotGames -> R.drawable.service_logo_riot_games
    ServiceIconKind.PlayStation -> R.drawable.service_logo_playstation
    ServiceIconKind.Roblox -> R.drawable.service_logo_roblox
    ServiceIconKind.EA -> R.drawable.service_logo_ea
    ServiceIconKind.Ubisoft -> R.drawable.service_logo_ubisoft
    ServiceIconKind.ClashOfClans -> R.drawable.service_logo_clash_of_clans_collected
    ServiceIconKind.BGMI, ServiceIconKind.PUBGMobile -> R.drawable.service_logo_pubg_mobile_collected
    ServiceIconKind.PokemonGo -> R.drawable.service_logo_pokemon_go_collected
    ServiceIconKind.Kick -> R.drawable.service_logo_kick
    ServiceIconKind.Canva -> R.drawable.service_logo_canva_collected
    ServiceIconKind.Gemini -> R.drawable.service_logo_gemini_collected
    ServiceIconKind.GoogleSearch -> R.drawable.service_logo_google_search_collected
    ServiceIconKind.XTwitter -> R.drawable.service_logo_x_twitter_collected
    ServiceIconKind.Telegram -> R.drawable.service_logo_telegram
    ServiceIconKind.Spotify -> R.drawable.service_logo_spotify
    ServiceIconKind.Netflix -> R.drawable.service_logo_netflix
    ServiceIconKind.Reddit -> R.drawable.service_logo_reddit
    ServiceIconKind.WhatsApp -> R.drawable.service_logo_whatsapp
    else -> null
}

private val MonogramShape = WavyShape(9)

@Composable
fun ServiceIcon(service: String, url: String, modifier: Modifier = Modifier) {
    val kind = resolveServiceIconKind(service, url)
    val mark = serviceMark(service, kind)
    val monogram = kind == ServiceIconKind.Generic || kind == ServiceIconKind.GenericWebsite
    val ink = if (monogram) MaterialTheme.colorScheme.onSurface else mark.ink
    Surface(
        modifier = modifier,
        shape = if (monogram) MonogramShape else RoundedCornerShape(14.dp),
        color = if (monogram) MaterialTheme.colorScheme.surfaceVariant else mark.background
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            when {
                mark.logo != null && mark.fillsTile -> Image(
                    painter = painterResource(mark.logo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                mark.logo != null -> Image(
                    painter = painterResource(mark.logo),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    contentScale = ContentScale.Fit
                )
                kind == ServiceIconKind.GenericGaming -> GameControllerMark(mark.ink)
                kind == ServiceIconKind.GenericWebsite -> WebsiteMark(ink)
                mark.brandInitials -> Text(
                    text = mark.initials,
                    color = mark.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = if (mark.initials.length == 1) 22.sp else 16.sp,
                    letterSpacing = (-0.5).sp
                )
                else -> Text(
                    text = mark.initials,
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (mark.initials.length == 1) 20.sp else 13.sp
                )
            }
        }
    }
}

@Composable
private fun GameControllerMark(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        drawRoundRect(color, topLeft = androidx.compose.ui.geometry.Offset(size.width * .08f, size.height * .25f), size = androidx.compose.ui.geometry.Size(size.width * .84f, size.height * .60f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height * .22f), style = Stroke(width = size.minDimension * .09f))
        drawLine(color, androidx.compose.ui.geometry.Offset(size.width * .24f, size.height * .48f), androidx.compose.ui.geometry.Offset(size.width * .40f, size.height * .48f), strokeWidth = size.minDimension * .08f)
        drawLine(color, androidx.compose.ui.geometry.Offset(size.width * .32f, size.height * .40f), androidx.compose.ui.geometry.Offset(size.width * .32f, size.height * .56f), strokeWidth = size.minDimension * .08f)
        drawCircle(color, size.minDimension * .045f, androidx.compose.ui.geometry.Offset(size.width * .66f, size.height * .43f))
        drawCircle(color, size.minDimension * .045f, androidx.compose.ui.geometry.Offset(size.width * .76f, size.height * .55f))
    }
}

@Composable
private fun WebsiteMark(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val stroke = size.minDimension * .075f
        drawCircle(color, radius = size.minDimension * .44f, style = Stroke(stroke))
        drawLine(color, androidx.compose.ui.geometry.Offset(size.width * .06f, size.height * .5f), androidx.compose.ui.geometry.Offset(size.width * .94f, size.height * .5f), strokeWidth = stroke)
        drawLine(color, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .06f), androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .94f), strokeWidth = stroke)
    }
}
