package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyModeContractsTest {

    @Test
    fun extractHostNormalizesUrlsAndRejectsSearchQueries() {
        assertEquals("khanacademy.org", WebsitePolicyEvaluator.extractHost("https://www.khanacademy.org/math/algebra"))
        assertEquals("m.youtube.com", WebsitePolicyEvaluator.extractHost("m.youtube.com/watch?v=123"))
        assertNull(WebsitePolicyEvaluator.extractHost("linear algebra lecture"))
        assertNull(WebsitePolicyEvaluator.extractHost("chrome://settings"))
    }

    @Test
    fun subdomainMatchingDoesNotFalseMatchPrefix() {
        assertTrue(WebsitePolicyEvaluator.matchesDomain("old.reddit.com", "reddit.com"))
        assertTrue(WebsitePolicyEvaluator.matchesDomain("reddit.com", "reddit.com"))
        assertFalse(WebsitePolicyEvaluator.matchesDomain("notreddit.com", "reddit.com"))
    }

    @Test
    fun adultAndBlockedDomainsBlockWhileStudyAllowlistPermitsAllowedOnly() {
        val cfg = WebsitePolicyConfig(
            blockAdultSites = true,
            blockedDomains = listOf("reddit.com"),
            browserStudyModeEnabled = true,
            allowedStudyDomains = listOf("wikipedia.org", "khanacademy.org"),
        )
        assertEquals(
            WebsiteDecision.Block("pornhub.com", "ADULT_SITE_BLOCKED"),
            WebsitePolicyEvaluator.evaluate(cfg, "https://www.pornhub.com/"),
        )
        assertEquals(
            WebsiteDecision.Block("old.reddit.com", "WEBSITE_BLOCKED"),
            WebsitePolicyEvaluator.evaluate(cfg, "https://old.reddit.com/r/all"),
        )
        assertEquals(
            WebsiteDecision.Block("news.ycombinator.com", "STUDY_ALLOWLIST_ONLY"),
            WebsitePolicyEvaluator.evaluate(cfg, "https://news.ycombinator.com"),
        )
        assertEquals(
            WebsiteDecision.Permit,
            WebsitePolicyEvaluator.evaluate(cfg, "https://en.wikipedia.org/wiki/Linear_algebra"),
        )
    }

    @Test
    fun youtubeStudyEvaluatorMatchesAllowedChannels() {
        val cfg = YouTubeStudyConfig(
            enabled = true,
            allowedChannels = listOf("3Blue1Brown", "Khan Academy"),
        )
        assertTrue(YouTubeStudyEvaluator.isChannelAllowed(cfg, "3Blue1Brown"))
        assertTrue(YouTubeStudyEvaluator.isChannelAllowed(cfg, "Khan Academy India"))
        assertFalse(YouTubeStudyEvaluator.isChannelAllowed(cfg, "Random Gaming Channel"))
        assertFalse(YouTubeStudyEvaluator.isChannelAllowed(cfg, null))
    }
}

