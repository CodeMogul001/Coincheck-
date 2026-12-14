package com.example.model

enum class SafetyVerdict(val displayLabel: String) {
    SAFE("Safe"),
    CAUTION("Caution"),
    AVOID("Avoid")
}

enum class ReasonSeverity {
    POSITIVE,
    NEUTRAL,
    WARNING,
    DANGER
}

enum class Indicator {
    HONEYPOT, MINT, FREEZE, LIQUIDITY, HOLDERS, DEVELOPER, GT_SCORE, POOL_AGE, PRESSURE
}

data class SafetyReason(
    val indicator: Indicator,
    val label: String,
    val value: String,
    val detail: String,
    val severity: ReasonSeverity,
    val pointsDelta: Int = 0
)

data class TokenMetrics(
    val address: String,
    val name: String,
    val symbol: String,
    val imageUrl: String?,
    val priceUsd: Double?,
    val mintAuthorityActive: Boolean?,
    val freezeAuthorityActive: Boolean?,
    val gtScore: Double?,
    val top10HoldersPct: Double?,
    val holderCount: Int?,
    val liquidityUsd: Double?,
    val isHoneypot: Boolean?,
    val devHoldingPct: Double?,
    val poolAgeDays: Double?,
    val buys24h: Int?,
    val sells24h: Int?
)

data class SafetyReport(
    val metrics: TokenMetrics,
    val score: Int,
    val verdict: SafetyVerdict,
    val verdictExplanation: String,
    val reasons: List<SafetyReason>,
    val summaryText: String
)
