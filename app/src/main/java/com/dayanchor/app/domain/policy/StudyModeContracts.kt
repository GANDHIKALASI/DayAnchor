package com.dayanchor.app.domain.policy

import kotlinx.serialization.Serializable

/**
 * B09: YouTube Study Mode configuration.
 */
@Serializable
data class YouTubeStudyConfig(
    val enabled: Boolean = false,
    val blockHomeFeed: Boolean = true,
    val allowedChannels: List<String> = DEFAULT_STUDY_CHANNELS,
) {
    companion object {
        val DEFAULT_STUDY_CHANNELS = listOf(
            "Khan Academy",
            "3Blue1Brown",
            "MIT OpenCourseWare",
            "freeCodeCamp.org",
        )
    }
}

/**
 * B10 & B11: Website blocking & Browser Study Mode configuration.
 */
@Serializable
data class WebsitePolicyConfig(
    val blockAdultSites: Boolean = false,
    val blockedDomains: List<String> = DEFAULT_BLOCKED_DOMAINS,
    val browserStudyModeEnabled: Boolean = false,
    val allowedStudyDomains: List<String> = DEFAULT_STUDY_DOMAINS,
) {
    companion object {
        val DEFAULT_BLOCKED_DOMAINS = listOf(
            "instagram.com",
            "tiktok.com",
            "reddit.com",
            "x.com",
        )

        val DEFAULT_STUDY_DOMAINS = listOf(
            "wikipedia.org",
            "khanacademy.org",
            "coursera.org",
            "scholar.google.com",
            "github.com",
        )
    }
}

sealed interface WebsiteDecision {
    data object Permit : WebsiteDecision
    data class Block(
        val domain: String,
        val reasonCode: String,
    ) : WebsiteDecision
}

/**
 * Pure main-frame URL host matcher for B10 & B11.
 * Operates strictly on extracted URL-bar hostnames without any traffic decryption.
 */
object WebsitePolicyEvaluator {

    private val ADULT_DOMAIN_KEYWORDS = setOf(
        "pornhub.com",
        "xvideos.com",
        "xnxx.com",
        "xhamster.com",
        "redtube.com",
        "onlyfans.com",
        "chaturbate.com",
    )

    private val INTERNAL_BROWSER_HOSTS = setOf(
        "newtab",
        "about:blank",
        "chrome",
        "settings",
        "bookmarks",
        "history",
    )

    fun extractHost(rawUrlOrDomain: String): String? {
        val trimmed = rawUrlOrDomain.trim().lowercase()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return null
        if (trimmed.startsWith("about:") || trimmed.startsWith("chrome://")) return null

        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
        val hostAndPort = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = hostAndPort.substringBefore(':').removePrefix("www.")
        if (host.isEmpty() || !host.contains('.') || host in INTERNAL_BROWSER_HOSTS) return null
        return host
    }

    fun matchesDomain(host: String, ruleDomain: String): Boolean {
        val cleanRule = ruleDomain.trim().lowercase().removePrefix("www.")
        if (cleanRule.isEmpty()) return false
        return host == cleanRule || host.endsWith(".$cleanRule")
    }

    fun evaluate(config: WebsitePolicyConfig, rawUrlBarText: String): WebsiteDecision {
        val host = extractHost(rawUrlBarText) ?: return WebsiteDecision.Permit

        if (config.blockAdultSites && ADULT_DOMAIN_KEYWORDS.any { matchesDomain(host, it) }) {
            return WebsiteDecision.Block(domain = host, reasonCode = "ADULT_SITE_BLOCKED")
        }

        if (config.blockedDomains.any { matchesDomain(host, it) }) {
            return WebsiteDecision.Block(domain = host, reasonCode = "WEBSITE_BLOCKED")
        }

        if (config.browserStudyModeEnabled) {
            val isAllowed = config.allowedStudyDomains.any { matchesDomain(host, it) }
            if (!isAllowed) {
                return WebsiteDecision.Block(domain = host, reasonCode = "STUDY_ALLOWLIST_ONLY")
            }
        }

        return WebsiteDecision.Permit
    }
}

/**
 * Pure evaluator for YouTube Study Mode channel allowlisting (B09).
 */
object YouTubeStudyEvaluator {
    fun isChannelAllowed(config: YouTubeStudyConfig, channelTitle: String?): Boolean {
        if (!config.enabled) return true
        val normalizedTitle = channelTitle?.trim()?.lowercase().orEmpty()
        if (normalizedTitle.isEmpty()) return false
        return config.allowedChannels.any { allowed ->
            val clean = allowed.trim().lowercase()
            clean.isNotEmpty() && (normalizedTitle == clean || normalizedTitle.contains(clean))
        }
    }
}

