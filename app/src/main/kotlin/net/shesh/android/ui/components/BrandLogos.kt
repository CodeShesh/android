package net.shesh.android.ui.components

import androidx.compose.ui.graphics.Color
import java.io.Reader

class BrandLayer(val pathData: String, val colour: Color?)

class BrandLogo(
    val layers: List<BrandLayer>,
    val inkOnLight: Boolean = false,
    val inkOnDark: Boolean = false,
) {
    fun colourOf(layer: BrandLayer, dark: Boolean, ink: Color): Color {
        val drawnInInk = if (dark) inkOnDark else inkOnLight
        return if (drawnInInk) ink else layer.colour ?: ink
    }
}

class BrandCatalog(private val logos: Map<String, BrandLogo>) {
    val slugs: List<String> = logos.keys.toList()

    val size: Int get() = logos.size

    operator fun contains(slug: String): Boolean = slug in logos

    fun logo(slug: String): BrandLogo? = logos[slug]

    fun logoFor(logo: String?, label: String?): String? =
        BrandLogos.resolve(logo, label)?.takeIf { it in logos }

    fun pickerSlugs(query: String, selected: String?): List<String> {
        val wanted = query.trim().lowercase()
        if (wanted.isNotEmpty()) return slugs.filter { wanted in it }
        val picks = BrandLogos.PICKER_SLUGS.filter { it in logos }
        val chosen = selected?.let { BrandLogos.resolve(it, null) }?.takeIf { it in logos && it !in picks }
        return listOfNotNull(chosen) + picks
    }
}

object BrandLogos {
    const val ICONS_PATH = "brands/simple-icons.txt"
    const val COLOURS_PATH = "brands/colours.txt"
    const val FULL_COLOUR_PATH = "brands/full-colour.txt"
    const val VIEWBOX_SIZE = 24f
    private const val GENERIC = "generic"
    private const val FIELD_SEPARATOR = '\t'
    private const val INK_ON_LIGHT = 'L'
    private const val INK_ON_DARK = 'D'
    private const val COLOUR_FIELDS = 3
    private const val HEX = 16
    private const val OPAQUE = 0xFF000000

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

    fun load(open: (String) -> Reader): BrandCatalog =
        open(ICONS_PATH).use { icons ->
            open(COLOURS_PATH).use { colours ->
                open(FULL_COLOUR_PATH).use { fullColour -> parse(icons, colours, fullColour) }
            }
        }

    fun parse(icons: Reader, colours: Reader, fullColour: Reader): BrandCatalog {
        val painted = HashMap<String, List<String>>()
        colours.forEachRecord { fields ->
            require(fields.size == COLOUR_FIELDS) { fields.first() }
            painted[fields[0]] = fields
        }
        val logos = HashMap<String, BrandLogo>()
        icons.forEachRecord { fields ->
            require(fields.size == 2) { fields.first() }
            val paint = painted[fields[0]]
            logos[fields[0]] = BrandLogo(
                layers = listOf(BrandLayer(fields[1], paint?.let { colourOf(it[1]) })),
                inkOnLight = paint != null && INK_ON_LIGHT in paint[2],
                inkOnDark = paint != null && INK_ON_DARK in paint[2],
            )
        }
        fullColour.forEachRecord { fields ->
            require(fields.size > 1 && fields.size % 2 == 1) { fields.first() }
            logos[fields[0]] = BrandLogo(fields.drop(1).chunked(2).map { (fill, path) -> BrandLayer(path, colourOf(fill)) })
        }
        return BrandCatalog(logos.entries.sortedBy { it.key }.associate { it.key to it.value })
    }

    private fun Reader.forEachRecord(read: (List<String>) -> Unit) =
        buffered().forEachLine { line -> if (line.isNotEmpty()) read(line.split(FIELD_SEPARATOR)) }

    private fun colourOf(hex: String): Color = Color(OPAQUE or hex.toLong(HEX))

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
