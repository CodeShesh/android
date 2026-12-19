package net.shesh.android.ui.components

import java.io.Reader

class BrandCatalog(private val paths: Map<String, String>) {
    val slugs: List<String> = paths.keys.toList()

    val size: Int get() = paths.size

    operator fun contains(slug: String): Boolean = slug in paths

    fun pathFor(slug: String): String? = paths[slug]

    fun logoFor(logo: String?, label: String?): String? =
        BrandLogos.resolve(logo, label)?.takeIf { it in paths }

    fun pickerSlugs(query: String, selected: String?): List<String> {
        val wanted = query.trim().lowercase()
        if (wanted.isNotEmpty()) return slugs.filter { wanted in it }
        val picks = BrandLogos.PICKER_SLUGS.filter { it in paths }
        val chosen = selected?.let { BrandLogos.resolve(it, null) }?.takeIf { it in paths && it !in picks }
        return listOfNotNull(chosen) + picks
    }
}

object BrandLogos {
    const val ASSET_PATH = "brands/simple-icons.txt"
    const val VIEWBOX_SIZE = 24f
    private const val GENERIC = "generic"
    private const val FIELD_SEPARATOR = '\t'

    val PICKER_SLUGS = listOf(
        "google", "microsoft", "github", "gitlab", "apple", "amazon", "facebook", "instagram",
        "whatsapp", "telegram", "discord", "slack", "cloudflare", "paypal", "stripe", "netflix",
        "spotify", "youtube", "twitch", "reddit", "linkedin", "twitter", "x", "tiktok",
        "dropbox", "notion", "figma", "docker", "npm", "vercel", "digitalocean", "steam",
        "playstation", "xbox", "nintendo", "epicgames", "shopify", "ebay", "adobe", "nvidia",
        "atlassian", "jira", "trello", "bitbucket", "wordpress", "zoom", "signal", "proton",
        "protonmail", "protonvpn", "bitwarden", "gmail", "yahoo", "icloud", "bitcoin", "ethereum",
        "binance", "coinbase", "kraken", "revolut", "wise",
    )

    fun parse(reader: Reader): BrandCatalog {
        val paths = LinkedHashMap<String, String>()
        reader.buffered().useLines { lines ->
            lines.filter { it.isNotEmpty() }.forEach { line ->
                val split = line.indexOf(FIELD_SEPARATOR)
                require(split > 0) { line.take(40) }
                paths[line.substring(0, split)] = line.substring(split + 1)
            }
        }
        return BrandCatalog(paths)
    }

    fun resolve(logo: String?, label: String?): String? =
        if (!logo.isNullOrEmpty() && logo != GENERIC) logo.lowercase().trim() else autoLogo(label)

    fun autoLogo(name: String?): String? {
        if (name.isNullOrEmpty()) return null
        val n = name.lowercase().trim()
        fun has(vararg needles: String): Boolean = needles.any { it in n }

        return when {
            has("google", "גוגל") -> "google"
            has("gmail", "ג'ימייל", "ג׳ימייל") -> "gmail"
            has("microsoft", "מיקרוסופט", "office", "אופיס", "outlook", "אאוטלוק", "azure") -> "microsoft"
            has("github", "גיטהאב") -> "github"
            has("gitlab", "גיטלאב") -> "gitlab"
            has("bitbucket") -> "bitbucket"
            has("facebook", "פייסבוק", " fb") -> "facebook"
            has("instagram", "אינסטגרם") -> "instagram"
            has("whatsapp", "וואטסאפ", "ווטסאפ") -> "whatsapp"
            has("telegram", "טלגרם") -> "telegram"
            has("signal") -> "signal"
            has("amazon", "אמזון", "aws") -> "amazon"
            has("apple", "אפל", "icloud", "אייקלאוד") -> if (has("icloud", "אייקלאוד")) "icloud" else "apple"
            has("discord", "דיסקורד") -> "discord"
            has("slack", "סלאק") -> "slack"
            has("cloudflare", "קלאודפלייר") -> "cloudflare"
            has("paypal", "פייפאל") -> "paypal"
            has("stripe", "סטרייפ") -> "stripe"
            has("netflix", "נטפליקס") -> "netflix"
            has("spotify", "ספוטיפיי") -> "spotify"
            has("youtube", "יוטיוב") -> "youtube"
            has("twitch", "טוויץ") -> "twitch"
            has("reddit", "רדיט") -> "reddit"
            has("linkedin", "לינקדין") -> "linkedin"
            has("tiktok", "טיקטוק") -> "tiktok"
            has("x.com", "twitter", "טוויטר", "אקס") -> "twitter"
            has("dropbox", "דרופבוקס") -> "dropbox"
            has("notion", "נושן") -> "notion"
            has("figma", "פיגמה") -> "figma"
            has("docker", "דוקר") -> "docker"
            has("vercel") -> "vercel"
            has("npm") -> "npm"
            has("digitalocean", "digital ocean") -> "digitalocean"
            has("steam", "סטים") -> "steam"
            has("playstation", "פלייסטיישן", " psn") -> "playstation"
            has("xbox", "אקסבוקס") -> "xbox"
            has("nintendo", "נינטנדו", "switch") -> "nintendo"
            has("epic", "אפיק") -> "epicgames"
            has("shopify", "שופיפיי") -> "shopify"
            has("ebay", "איביי") -> "ebay"
            has("adobe", "אדובי") -> "adobe"
            has("nvidia", "אנבידיה") -> "nvidia"
            has("atlassian") -> "atlassian"
            has("jira", "ג'ירה") -> "jira"
            has("trello", "טרלו") -> "trello"
            has("wordpress", "וורדפרס") -> "wordpress"
            has("zoom", "זום") -> "zoom"
            has("protonvpn") -> "protonvpn"
            has("protonmail") -> "protonmail"
            has("proton", "פרוטון") -> "proton"
            has("bitwarden", "ביטוורדן") -> "bitwarden"
            has("yahoo", "יאהו") -> "yahoo"
            has("bitcoin", "ביטקוין", " btc") -> "bitcoin"
            has("ethereum", "את'ריום", " eth") -> "ethereum"
            has("binance", "בינאנס") -> "binance"
            has("coinbase", "קוינבייס") -> "coinbase"
            has("kraken", "קראקן") -> "kraken"
            has("revolut", "רבולוט") -> "revolut"
            has("wise", "transferwise") -> "wise"
            else -> null
        }
    }
}
