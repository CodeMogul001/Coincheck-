package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.ReasonSeverity
import com.example.model.SafetyReason
import com.example.model.SafetyReport
import com.example.model.SafetyVerdict
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CautionContent
import com.example.ui.theme.GeckoBrightGreen
import com.example.ui.theme.GeckoDanger
import com.example.ui.theme.GeckoGreen
import com.example.ui.theme.GeckoSuccess
import com.example.ui.theme.GeckoWarning
import com.example.ui.theme.InkMuted
import com.example.ui.theme.AvoidContainer
import com.example.ui.theme.AvoidContent
import com.example.ui.theme.CautionAccent
import com.example.ui.theme.CautionContainer
import com.example.model.Indicator
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SafeContainer
import com.example.ui.theme.SafeContent
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.White

@Composable
fun ShareableReportCard(
    report: SafetyReport,
    graphicsLayer: GraphicsLayer,
    onCopyAddress: () -> Unit
) {
    val (badgeBg, badgeText) = when (report.verdict) {
        SafetyVerdict.SAFE -> GeckoSuccess to White
        SafetyVerdict.CAUTION -> GeckoWarning to CautionContent
        SafetyVerdict.AVOID -> GeckoDanger to White
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shareable_report_card")
            .drawWithContent {
                graphicsLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(graphicsLayer)
            },
        shape = RoundedCornerShape(20.dp),
        color = White,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TokenLogo(
                            imageUrl = report.metrics.imageUrl,
                            symbol = report.metrics.symbol
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = report.metrics.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SurfaceMuted
                                ) {
                                    Text(
                                        text = report.metrics.symbol.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = shortenAddress(report.metrics.address),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                                IconButton(
                                    onClick = onCopyAddress,
                                    modifier = Modifier.testTag("copy_address_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_address_cd),
                                        tint = InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                }

                val badgeContainer = when (report.verdict) {
                    SafetyVerdict.SAFE -> SafeContainer
                    SafetyVerdict.CAUTION -> CautionContainer
                    SafetyVerdict.AVOID -> AvoidContainer
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = badgeContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { report.score / 100f },
                                modifier = Modifier.size(136.dp),
                                color = badgeBg,
                                trackColor = White,
                                strokeWidth = 12.dp
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${report.score}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = InkPrimary,
                                    modifier = Modifier.testTag("safety_score_text")
                                )
                                Text("/ 100", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                            }
                        }
                        Text(
                            text = stringResource(R.string.safety_score_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = InkSecondary
                        )
                        Surface(
                            modifier = Modifier.testTag("verdict_badge"),
                            shape = RoundedCornerShape(999.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = report.verdict.displayLabel.uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        Text(
                            text = report.verdictExplanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.whats_behind_score),
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )

                    report.reasons.forEachIndexed { index, reason ->
                        ReasonRow(reason = reason)
                        if (index < report.reasons.lastIndex) {
                            HorizontalDivider(color = SurfaceMuted, thickness = 1.dp)
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceSubtle)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(GeckoGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }

                Text(
                    text = stringResource(R.string.card_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
private fun TokenLogo(
    imageUrl: String?,
    symbol: String
) {
    val fallbackAvatar: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SafeContainer)
                .border(1.dp, GeckoBrightGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol.take(2).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SafeContent
            )
        }
    }

    if (imageUrl.isNullOrBlank()) {
        fallbackAvatar()
    } else {
        val context = LocalContext.current
        // allowHardware(false) ensures GraphicsLayer.toImageBitmap() can safely capture the logo into PNG
        val request = remember(imageUrl) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false)
                .crossfade(true)
                .build()
        }

        SubcomposeAsyncImage(
            model = request,
            contentDescription = stringResource(R.string.token_logo_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(1.dp, BorderLight, CircleShape),
            loading = { fallbackAvatar() },
            error = { fallbackAvatar() }
        )
    }
}

@Composable
private fun ReasonRow(reason: SafetyReason) {
    val icon = when (reason.indicator) {
        Indicator.HONEYPOT -> Icons.Outlined.BugReport
        Indicator.MINT -> Icons.Outlined.AddCircleOutline
        Indicator.FREEZE -> Icons.Outlined.AcUnit
        Indicator.LIQUIDITY -> Icons.Outlined.WaterDrop
        Indicator.HOLDERS -> Icons.Outlined.Groups
        Indicator.DEVELOPER -> Icons.Outlined.Code
        Indicator.GT_SCORE -> Icons.Outlined.Speed
        Indicator.POOL_AGE -> Icons.Outlined.Schedule
        Indicator.PRESSURE -> Icons.Outlined.SwapVert
    }
    val tint = when (reason.severity) {
        ReasonSeverity.POSITIVE -> GeckoSuccess
        ReasonSeverity.WARNING -> CautionAccent
        ReasonSeverity.DANGER -> AvoidContent
        ReasonSeverity.NEUTRAL -> InkSecondary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(reason.label, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(reason.value, style = MaterialTheme.typography.titleSmall, color = tint)
            Text(reason.detail, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
    }
}

private fun shortenAddress(address: String): String {
    return if (address.length > 12) {
        "${address.take(5)}…${address.takeLast(5)}"
    } else {
        address
    }
}
