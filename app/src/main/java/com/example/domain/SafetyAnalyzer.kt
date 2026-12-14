package com.example.domain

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

        // 1. Honeypot check
        when (metrics.isHoneypot) {
            true -> {
                score -= 50
                reasons += SafetyReason(
                    label = "Honeypot detected",
                    detail = "Token exhibits honeypot behavior — selling may be blocked (-50 pts).",
                    severity = ReasonSeverity.DANGER,
                    pointsDelta = -50
                )
            }
            false -> {
                reasons += SafetyReason(
                    label = "Honeypot check passed",
                    detail = "No honeypot transfer restrictions detected.",
                    severity = ReasonSeverity.POSITIVE
                )
            }
            null -> {
                reasons += SafetyReason(
                    label = "Honeypot status",
                    detail = "Honeypot status unavailable for this token.",
                    severity = ReasonSeverity.NEUTRAL
                )
            }
        }

        // 2. Mint authority check
        when (metrics.mintAuthorityActive) {
            true -> {
                score -= 40
                reasons += SafetyReason(
                    label = "Mint authority active",
                    detail = "Creator can mint unlimited new tokens at any time (-40 pts).",
                    severity = ReasonSeverity.DANGER,
                    pointsDelta = -40
                )
            }
            false -> {
                reasons += SafetyReason(
                    label = "Mint authority revoked",
                    detail = "Supply is fixed; new tokens cannot be minted.",
                    severity = ReasonSeverity.POSITIVE
                )
            }
            null -> {
                reasons += SafetyReason(
                    label = "Mint authority",
                    detail = "Mint authority status unavailable.",
                    severity = ReasonSeverity.NEUTRAL
                )
            }
        }

        // 3. Freeze authority check
        when (metrics.freezeAuthorityActive) {
            true -> {
                score -= 30
                reasons += SafetyReason(
                    label = "Freeze authority active",
                    detail = "Authority wallet can freeze holder token accounts (-30 pts).",
                    severity = ReasonSeverity.DANGER,
                    pointsDelta = -30
                )
            }
            false -> {
                reasons += SafetyReason(
                    label = "Freeze authority revoked",
                    detail = "Creator cannot freeze wallet transfers.",
                    severity = ReasonSeverity.POSITIVE
                )
            }
            null -> {
                reasons += SafetyReason(
                    label = "Freeze authority",
                    detail = "Freeze authority status unavailable.",
                    severity = ReasonSeverity.NEUTRAL
                )
            }
        }

        // 4. Liquidity check
        val liquidity = metrics.liquidityUsd
        if (liquidity != null) {
            val formattedLiq = formatUsd(liquidity)
            when {
                liquidity < 10_000.0 -> {
                    score -= 20
                    reasons += SafetyReason(
                        label = "Very low liquidity ($formattedLiq)",
                        detail = "Liquidity is under $10K — high slippage and exit risk (-20 pts).",
                        severity = ReasonSeverity.DANGER,
                        pointsDelta = -20
                    )
                }
                liquidity < 50_000.0 -> {
                    score -= 8
                    reasons += SafetyReason(
                        label = "Moderate-low liquidity ($formattedLiq)",
                        detail = "Liquidity is under $50K — expect noticeable price impact (-8 pts).",
                        severity = ReasonSeverity.WARNING,
                        pointsDelta = -8
                    )
                }
                else -> {
                    reasons += SafetyReason(
                        label = "Healthy liquidity ($formattedLiq)",
                        detail = "Pool liquidity is above $50K across top Solana pools.",
                        severity = ReasonSeverity.POSITIVE
                    )
                }
            }
        } else {
            reasons += SafetyReason(
                label = "Liquidity amount",
                detail = "Pool liquidity data unavailable.",
                severity = ReasonSeverity.NEUTRAL
            )
        }

        // 5. Top 10 holders concentration check
        val top10 = metrics.top10HoldersPct
        if (top10 != null) {
            val pctStr = String.format(Locale.US, "%.1f%%", top10)
            val holderNote = metrics.holderCount?.let { " across ${formatCount(it)} holders" } ?: ""
            when {
                top10 > 50.0 -> {
                    score -= 25
                    reasons += SafetyReason(
                        label = "High holder concentration ($pctStr in top 10)",
                        detail = "Top 10 wallets hold over 50% of supply$holderNote (-25 pts).",
                        severity = ReasonSeverity.DANGER,
                        pointsDelta = -25
                    )
                }
                top10 > 30.0 -> {
                    score -= 10
                    reasons += SafetyReason(
                        label = "Elevated holder concentration ($pctStr in top 10)",
                        detail = "Top 10 wallets hold 30%–50% of supply$holderNote (-10 pts).",
                        severity = ReasonSeverity.WARNING,
                        pointsDelta = -10
                    )
                }
                else -> {
                    reasons += SafetyReason(
                        label = "Well-distributed holders ($pctStr in top 10)",
                        detail = "Top 10 wallets hold 30% or less of supply$holderNote.",
                        severity = ReasonSeverity.POSITIVE
                    )
                }
            }
        } else if (metrics.holderCount != null) {
            reasons += SafetyReason(
                label = "Holders (${formatCount(metrics.holderCount)})",
                detail = "Top 10 holder concentration percentage unavailable.",
                severity = ReasonSeverity.NEUTRAL
            )
        }

        // 6. Developer holding check
        val devPct = metrics.devHoldingPct
        if (devPct != null) {
            val pctStr = String.format(Locale.US, "%.1f%%", devPct)
            if (devPct > 15.0) {
                score -= 15
                reasons += SafetyReason(
                    label = "High developer holding ($pctStr)",
                    detail = "Developer wallet holds over 15% of token supply (-15 pts).",
                    severity = ReasonSeverity.DANGER,
                    pointsDelta = -15
                )
            } else {
                reasons += SafetyReason(
                    label = "Developer holding ($pctStr)",
                    detail = "Developer supply share is at or below 15%.",
                    severity = ReasonSeverity.POSITIVE
                )
            }
        }

        // 7. GT Score check
        val gtScore = metrics.gtScore
        if (gtScore != null) {
            val roundedGt = gtScore.roundToInt()
            when {
                gtScore < 40.0 -> {
                    score -= 30
                    reasons += SafetyReason(
                        label = "Low GT Score ($roundedGt / 100)",
                        detail = "GeckoTerminal quality score is below 40 (-30 pts).",
                        severity = ReasonSeverity.DANGER,
                        pointsDelta = -30
                    )
                }
                gtScore < 70.0 -> {
                    score -= 15
                    reasons += SafetyReason(
                        label = "Moderate GT Score ($roundedGt / 100)",
                        detail = "GeckoTerminal quality score is under 70 (-15 pts).",
                        severity = ReasonSeverity.WARNING,
                        pointsDelta = -15
                    )
                }
                else -> {
                    reasons += SafetyReason(
                        label = "Strong GT Score ($roundedGt / 100)",
                        detail = "GeckoTerminal composite quality score is 70 or higher.",
                        severity = ReasonSeverity.POSITIVE
                    )
                }
            }
        }

        // 8. Pool age check
        val poolAgeDays = metrics.poolAgeDays
        if (poolAgeDays != null) {
            val ageText = formatPoolAge(poolAgeDays)
            when {
                poolAgeDays < 2.0 -> {
                    score -= 15
                    reasons += SafetyReason(
                        label = "Brand-new pool ($ageText)",
                        detail = "Primary liquidity pool is under 2 days old (-15 pts).",
                        severity = ReasonSeverity.DANGER,
                        pointsDelta = -15
                    )
                }
                poolAgeDays < 7.0 -> {
                    score -= 5
                    reasons += SafetyReason(
                        label = "Young pool ($ageText)",
                        detail = "Primary liquidity pool is under 7 days old (-5 pts).",
                        severity = ReasonSeverity.WARNING,
                        pointsDelta = -5
                    )
                }
                else -> {
                    reasons += SafetyReason(
                        label = "Established pool ($ageText)",
                        detail = "Primary liquidity pool has been active for over 7 days.",
                        severity = ReasonSeverity.POSITIVE
                    )
                }
            }
        }

        // 9. 24h sell pressure check
        val buys = metrics.buys24h
        val sells = metrics.sells24h
        if (buys != null && sells != null) {
            val totalTrades = buys + sells
            val significantlyHigherSells =
                (totalTrades >= 10 && sells > buys * 1.5) || (buys == 0 && sells >= 5)
            if (significantlyHigherSells) {
                score -= 10
                reasons += SafetyReason(
                    label = "Heavy 24h sell pressure",
                    detail = "$sells sells vs $buys buys in the last 24h (-10 pts).",
                    severity = ReasonSeverity.WARNING,
                    pointsDelta = -10
                )
            } else {
                reasons += SafetyReason(
                    label = "Balanced 24h trading",
                    detail = "$buys buys vs $sells sells in the last 24h.",
                    severity = if (buys >= sells) ReasonSeverity.POSITIVE else ReasonSeverity.NEUTRAL
                )
            }
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            finalScore < 40 -> SafetyVerdict.AVOID
            finalScore < 70 -> SafetyVerdict.CAUTION
            else -> SafetyVerdict.SAFE
        }

        val summary = buildSummaryText(metrics, finalScore, verdict, reasons)
        return SafetyReport(
            metrics = metrics,
            score = finalScore,
            verdict = verdict,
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
            sb.appendLine("• ${reason.label}: ${reason.detail}")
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
