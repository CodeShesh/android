package net.shesh.android.ui.components

import androidx.annotation.DrawableRes
import net.shesh.android.R

object BrandLogos {
    private val drawables: Map<String, Int> = mapOf(
        "apple" to R.drawable.brand_apple,
        "cloudflare" to R.drawable.brand_cloudflare,
        "discord" to R.drawable.brand_discord,
        "dropbox" to R.drawable.brand_dropbox,
        "facebook" to R.drawable.brand_facebook,
        "github" to R.drawable.brand_github,
        "gitlab" to R.drawable.brand_gitlab,
        "google" to R.drawable.brand_google,
        "instagram" to R.drawable.brand_instagram,
        "paypal" to R.drawable.brand_paypal,
        "reddit" to R.drawable.brand_reddit,
        "steam" to R.drawable.brand_steam,
        "twitch" to R.drawable.brand_twitch,
        "x" to R.drawable.brand_x,
    )

    val slugs: Set<String> get() = drawables.keys

    @DrawableRes
    fun drawableFor(slug: String?): Int? = slug?.trim()?.lowercase()?.let(drawables::get)
}
