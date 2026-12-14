package com.example

import com.example.data.CoinGeckoRepository
import com.example.domain.SafetyAnalyzer
import com.example.model.SafetyVerdict
import com.example.model.TokenMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyAnalyzerTest {

    @Test
    fun `healthy token scores 100 and returns Safe`() {
        val metrics = TokenMetrics(
            address = "So11111111111111111111111111111111111111112",
            name = "Wrapped SOL",
            symbol = "SOL",
            imageUrl = null,
            priceUsd = 180.0,
            mintAuthorityActive = false,
            freezeAuthorityActive = false,
            gtScore = 92.0,
            top10HoldersPct = 18.5,
            holderCount = 250000,
            liquidityUsd = 12_500_000.0,
            isHoneypot = false,
            devHoldingPct = 0.0,
            poolAgeDays = 365.0,
            buys24h = 5200,
            sells24h = 4100
        )

        val report = SafetyAnalyzer.analyze(metrics)
        assertEquals(100, report.score)
        assertEquals(SafetyVerdict.SAFE, report.verdict)
        assertTrue(report.summaryText.contains("Data by CoinGecko API • Long Tail Hackathon"))
    }

    @Test
    fun `caution thresholds deduct exact points`() {
        val metrics = TokenMetrics(
            address = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            name = "Sample Token",
            symbol = "SMPL",
            imageUrl = null,
            priceUsd = 0.01,
            mintAuthorityActive = false,
            freezeAuthorityActive = false,
            gtScore = 62.0,
            top10HoldersPct = 36.0,
            holderCount = 420,
            liquidityUsd = 28_000.0,
            isHoneypot = false,
            devHoldingPct = 4.0,
            poolAgeDays = 4.0,
            buys24h = 40,
            sells24h = 85
        )

        val report = SafetyAnalyzer.analyze(metrics)
        assertEquals(52, report.score)
        assertEquals(SafetyVerdict.CAUTION, report.verdict)
    }

    @Test
    fun `honeypot mint and freeze clamp to zero and return Avoid`() {
        val metrics = TokenMetrics(
            address = "8J69rbLTzWWgUJziFY8jeu5tDwEPBwUz4pKBMr5rpump",
            name = "Risky Coin",
            symbol = "RISK",
            imageUrl = null,
            priceUsd = 0.0001,
            mintAuthorityActive = true,
            freezeAuthorityActive = true,
            gtScore = 25.0,
            top10HoldersPct = 65.0,
            holderCount = 50,
            liquidityUsd = 4_000.0,
            isHoneypot = true,
            devHoldingPct = 22.0,
            poolAgeDays = 0.5,
            buys24h = 10,
            sells24h = 30
        )

        val report = SafetyAnalyzer.analyze(metrics)
        assertEquals(0, report.score)
        assertEquals(SafetyVerdict.AVOID, report.verdict)
    }

    @Test
    fun `parseAuthorityValue handles all CoinGecko and Solana formats`() {
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue("no"))
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue("revoked"))
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue("disabled"))
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue("renounced"))
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue(false))
        assertEquals(false, CoinGeckoRepository.parseAuthorityValue(0))

        assertEquals(true, CoinGeckoRepository.parseAuthorityValue("yes"))
        assertEquals(true, CoinGeckoRepository.parseAuthorityValue("active"))
        assertEquals(true, CoinGeckoRepository.parseAuthorityValue("enabled"))
        assertEquals(true, CoinGeckoRepository.parseAuthorityValue(true))
        assertEquals(true, CoinGeckoRepository.parseAuthorityValue(1))
        assertEquals(
            true,
            CoinGeckoRepository.parseAuthorityValue("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v")
        )

        assertNull(CoinGeckoRepository.parseAuthorityValue("unknown"))
        assertNull(CoinGeckoRepository.parseAuthorityValue(""))
        assertNull(CoinGeckoRepository.parseAuthorityValue(null))
    }

    @Test
    fun `parseHoneypotValue handles CoinGecko strings booleans and unknowns`() {
        assertEquals(true, CoinGeckoRepository.parseHoneypotValue("true"))
        assertEquals(true, CoinGeckoRepository.parseHoneypotValue("yes"))
        assertEquals(true, CoinGeckoRepository.parseHoneypotValue("detected"))
        assertEquals(true, CoinGeckoRepository.parseHoneypotValue(true))
        assertEquals(true, CoinGeckoRepository.parseHoneypotValue(1))

        assertEquals(false, CoinGeckoRepository.parseHoneypotValue("false"))
        assertEquals(false, CoinGeckoRepository.parseHoneypotValue("no"))
        assertEquals(false, CoinGeckoRepository.parseHoneypotValue("safe"))
        assertEquals(false, CoinGeckoRepository.parseHoneypotValue(false))
        assertEquals(false, CoinGeckoRepository.parseHoneypotValue(0))

        assertNull(CoinGeckoRepository.parseHoneypotValue("unknown"))
        assertNull(CoinGeckoRepository.parseHoneypotValue("null"))
        assertNull(CoinGeckoRepository.parseHoneypotValue(""))
        assertNull(CoinGeckoRepository.parseHoneypotValue(null))
    }

    @Test
    fun `token with no data is never rated Safe`() {
        val metrics = TokenMetrics(
            address = "So11111111111111111111111111111111111111112",
            name = "Unknown Token",
            symbol = "TOKEN",
            imageUrl = null,
            priceUsd = null,
            mintAuthorityActive = null,
            freezeAuthorityActive = null,
            gtScore = null,
            top10HoldersPct = null,
            holderCount = null,
            liquidityUsd = null,
            isHoneypot = null,
            devHoldingPct = null,
            poolAgeDays = null,
            buys24h = null,
            sells24h = null
        )

        val report = SafetyAnalyzer.analyze(metrics)
        assertEquals(SafetyVerdict.CAUTION, report.verdict)
        assertEquals(9, report.reasons.count { it.value == "Unknown" })
    }
}
