package com.example.domain

import com.example.model.Indicator
import com.example.model.ReasonSeverity
import com.example.model.SafetyReason
import com.example.model.SafetyReport
import com.example.model.SafetyVerdict
import com.example.model.TokenMetrics
import java.util.Locale
import kotlin.math.roundToInt

object SafetyAnalyzer {

    fun analyze(metrics: TokenMetrics): SafetyReport {
        var score = 100
        val reasons = mutableListOf<SafetyReason>()

        fun unknown(indicator: Indicator, name: String) {
            reasons += SafetyReason(
                indicator, name, "Unknown",
                "Data unavailable. This has not been confirmed safe.",
                ReasonSeverity.NEUTRAL
            )
        }

        when (metrics.isHoneypot) {
            true -> {
                score -= 50
                reasons += SafetyReason(Indicator.HONEYPOT, "Honeypot Status", "Detected", "Selling this token may be blocked (-50 pts).", ReasonSeverity.DANGER, pointsDelta = -50)
            }
            false -> reasons += SafetyReason(Indicator.HONEYPOT, "Honeypot Status", "Not Detected", "No selling restrictions were detected.", ReasonSeverity.POSITIVE)
            null -> unknown(Indicator.HONEYPOT, "Honeypot Status")
        }

        when (metrics.mintAuthorityActive) {
            true -> {
                score -= 40
                reasons += SafetyReason(Indicator.MINT, "Mint Authority", "Active", "The token creator can mint more tokens at any time (-40 pts).", ReasonSeverity.DANGER, pointsDelta = -40)
            }
            false -> reasons += SafetyReason(Indicator.MINT, "Mint Authority", "Revoked", "The token creator can no longer mint additional tokens.", ReasonSeverity.POSITIVE)
            null -> unknown(Indicator.MINT, "Mint Authority")
        }

        when (metrics.freezeAuthorityActive) {
            true -> {
                score -= 30
                reasons += SafetyReason(Indicator.FREEZE, "Freeze Authority", "Active", "A controlling wallet can freeze your tokens (-30 pts).", ReasonSeverity.DANGER, pointsDelta = -30)
            }
            false -> reasons += SafetyReason(Indicator.FREEZE, "Freeze Authority", "Revoked", "The creator cannot freeze wallet transfers.", ReasonSeverity.POSITIVE)
            null -> unknown(Indicator.FREEZE, "Freeze Authority")
        }

        val liquidity = metrics.liquidityUsd
        if (liquidity == null) {
            unknown(Indicator.LIQUIDITY, "Liquidity")
        } else {
            val value = formatUsd(liquidity)
            when {
                liquidity < 10_000.0 -> {
                    score -= 20
                    reasons += SafetyReason(Indicator.LIQUIDITY, "Liquidity", value, "Under \$10K. It may be hard to sell without a big price drop (-20 pts).", ReasonSeverity.DANGER, pointsDelta = -20)
                }
                liquidity < 50_000.0 -> {
                    score -= 8
                    reasons += SafetyReason(Indicator.LIQUIDITY, "Liquidity", value, "Under \$50K. Expect noticeable price movement when trading (-8 pts).", ReasonSeverity.WARNING, pointsDelta = -8)
                }
                else -> reasons += SafetyReason(Indicator.LIQUIDITY, "Liquidity", value, "At least \$50K is available across top pools.", ReasonSeverity.POSITIVE)
            }
        }

        val top10 = metrics.top10HoldersPct
        if (top10 == null) {
            unknown(Indicator.HOLDERS, "Holder Concentration")
        } else {
            val value = String.format(Locale.US, "%.1f%%", top10)
            val holders = metrics.holderCount?.let { " Total holders: ${formatCount(it)}." } ?: ""
            when {
                top10 > 50.0 -> {
                    score -= 25
                    reasons += SafetyReason(Indicator.HOLDERS, "Holder Concentration", value, "A large portion of the supply is held by the top 10 wallets (-25 pts).$holders", ReasonSeverity.DANGER, pointsDelta = -25)
                }
                top10 > 30.0 -> {
                    score -= 10
                    reasons += SafetyReason(Indicator.HOLDERS, "Holder Concentration", value, "The top 10 wallets hold a sizeable share of the supply (-10 pts).$holders", ReasonSeverity.WARNING, pointsDelta = -10)
                }
                else -> reasons += SafetyReason(Indicator.HOLDERS, "Holder Concentration", value, "The top 10 wallets hold 30% or less of the supply.$holders", ReasonSeverity.POSITIVE)
            }
        }

        val devPct = metrics.devHoldingPct
        if (devPct == null) {
            unknown(Indicator.DEVELOPER, "Developer Holdings")
        } else {
            val value = String.format(Locale.US, "%.1f%%", devPct)
            if (devPct > 15.0) {
                score -= 15
                reasons += SafetyReason(Indicator.DEVELOPER, "Developer Holdings", value, "The developer holds over 15% of the supply (-15 pts).", ReasonSeverity.DANGER, pointsDelta = -15)
            } else {
                reasons += SafetyReason(Indicator.DEVELOPER, "Developer Holdings", value, "The developer holds 15% or less of the supply.", ReasonSeverity.POSITIVE)
            }
        }

        val gtScore = metrics.gtScore
        if (gtScore == null) {
            unknown(Indicator.GT_SCORE, "GT Score")
        } else {
            val value = "${gtScore.roundToInt()} / 100"
            when {
                gtScore < 40.0 -> {
                    score -= 30
                    reasons += SafetyReason(Indicator.GT_SCORE, "GT Score", value, "GeckoTerminal quality score is below 40 (-30 pts).", ReasonSeverity.DANGER, pointsDelta = -30)
                }
                gtScore < 70.0 -> {
                    score -= 15
                    reasons += SafetyReason(Indicator.GT_SCORE, "GT Score", value, "GeckoTerminal quality score is under 70 (-15 pts).", ReasonSeverity.WARNING, pointsDelta = -15)
                }
                else -> reasons += SafetyReason(Indicator.GT_SCORE, "GT Score", value, "GeckoTerminal quality score is 70 or higher.", ReasonSeverity.POSITIVE)
            }
        }

        val poolAgeDays = metrics.poolAgeDays
        if (poolAgeDays == null) {
            unknown(Indicator.POOL_AGE, "Pool Age")
        } else {
            val value = formatPoolAge(poolAgeDays)
            when {
                poolAgeDays < 2.0 -> {
                    score -= 15
                    reasons += SafetyReason(Indicator.POOL_AGE, "Pool Age", value, "The main trading pool is under 2 days old (-15 pts).", ReasonSeverity.DANGER, pointsDelta = -15)
                }
                poolAgeDays < 7.0 -> {
                    score -= 5
                    reasons += SafetyReason(Indicator.POOL_AGE, "Pool Age", value, "The main trading pool is under 7 days old (-5 pts).", ReasonSeverity.WARNING, pointsDelta = -5)
                }
                else -> reasons += SafetyReason(Indicator.POOL_AGE, "Pool Age", value, "The main trading pool is at least 7 days old.", ReasonSeverity.POSITIVE)
            }
        }

        val buys = metrics.buys24h
        val sells = metrics.sells24h
        if (buys == null || sells == null) {
            unknown(Indicator.PRESSURE, "Buy/Sell Pressure (24h)")
        } else {
            val value = "$buys buys / $sells sells"
            val heavySelling =
                (buys + sells >= 10 && sells > buys * 1.5) || (buys == 0 && sells >= 5)
            if (heavySelling) {
                score -= 10
                reasons += SafetyReason(Indicator.PRESSURE, "Buy/Sell Pressure (24h)", value, "Far more people are selling than buying (-10 pts).", ReasonSeverity.WARNING, pointsDelta = -10)
            } else {
                reasons += SafetyReason(
                    Indicator.PRESSURE, "Buy/Sell Pressure (24h)", value,
                    "No heavy selling pressure detected.",
                    if (buys >= sells) ReasonSeverity.POSITIVE else ReasonSeverity.NEUTRAL
                )
            }
        }

        val finalScore = score.coerceIn(0, 100)
        // Missing key data must never produce a "Safe" verdict.
        val missingKeyData = metrics.isHoneypot == null ||
            metrics.mintAuthorityActive == null ||
            metrics.freezeAuthorityActive == null ||
            metrics.liquidityUsd == null
        val verdict = when {
            finalScore < 40 -> SafetyVerdict.AVOID
            finalScore < 70 || missingKeyData -> SafetyVerdict.CAUTION
            else -> SafetyVerdict.SAFE
        }
        val explanation = when {
            verdict == SafetyVerdict.AVOID -> "Serious warning signs were found."
            missingKeyData -> "Some key checks are unavailable, so this token cannot be rated Safe."
            verdict == SafetyVerdict.CAUTION -> "Some warning signs were found. Read the details below."
            else -> "No major warning signs were found in the available data. This is not a guarantee."
        }

        val summary = buildSummaryText(metrics, finalScore, verdict, reasons)
        return SafetyReport(
            metrics = metrics,
            score = finalScore,
            verdict = verdict,
            verdictExplanation = explanation,
            reasons = reasons,
            summaryText = summary
        )
    }

    private fun buildSummaryText(
        metrics: TokenMetrics,
        score: Int,
        verdict: SafetyVerdict,
        reasons: List<SafetyReason>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Coincheck Safety Report")
        sb.appendLine("Token: ${metrics.name} (${metrics.symbol})")
        sb.appendLine("Address: ${metrics.address}")
        sb.appendLine("Verdict: ${verdict.displayLabel} ($score/100)")
        sb.appendLine()
        sb.appendLine("Key Findings:")
        reasons.forEach { reason ->
            sb.appendLine("• ${reason.label}: ${reason.value}. ${reason.detail}")
        }
        sb.appendLine()
        sb.appendLine("Data by CoinGecko API • Long Tail Hackathon")
        sb.append("Disclaimer: Score and verdict are Coincheck's own logic, not CoinGecko fields. Always DYOR.")
        return sb.toString()
    }

    fun formatUsd(amount: Double): String {
        return when {
            amount >= 1_000_000_000 -> String.format(Locale.US, "$%.2fB", amount / 1_000_000_000)
            amount >= 1_000_000 -> String.format(Locale.US, "$%.2fM", amount / 1_000_000)
            amount >= 1_000 -> String.format(Locale.US, "$%.1fK", amount / 1_000)
            else -> String.format(Locale.US, "$%.0f", amount)
        }
    }

    private fun formatCount(count: Int): String {
        return when {
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    private fun formatPoolAge(days: Double): String {
        return when {
            days < (1.0 / 24.0) -> {
                val mins = (days * 24 * 60).roundToInt().coerceAtLeast(1)
                "$mins min${if (mins == 1) "" else "s"} old"
            }
            days < 2.0 -> {
                val hours = (days * 24).roundToInt().coerceAtLeast(1)
                "$hours hour${if (hours == 1) "" else "s"} old"
            }
            days < 60.0 -> {
                val roundedDays = days.roundToInt()
                "$roundedDays days old"
            }
            else -> {
                val months = (days / 30.0).roundToInt()
                "$months month${if (months == 1) "" else "s"} old"
            }
        }
    }
}
