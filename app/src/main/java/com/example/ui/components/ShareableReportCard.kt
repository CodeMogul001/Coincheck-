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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.graphics.Color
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
    graphicsLayer: GraphicsLayer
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
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier.testTag("verdict_badge"),
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = report.verdict.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceSubtle,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "Safety Score",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${report.score}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = InkPrimary,
                                    modifier = Modifier.testTag("safety_score_text")
                                )
                                Text(
                                    text = "/ 100",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkMuted,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SurfaceMuted)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = (report.score / 100f).coerceIn(0f, 1f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(badgeBg)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Safety Breakdown",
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
    val (icon, tint) = when (reason.severity) {
        ReasonSeverity.POSITIVE -> Icons.Rounded.CheckCircle to GeckoSuccess
        ReasonSeverity.WARNING -> Icons.Rounded.Warning to Color(0xFFD49B00)
        ReasonSeverity.DANGER -> Icons.Rounded.Cancel to GeckoDanger
        ReasonSeverity.NEUTRAL -> Icons.Outlined.Info to InkMuted
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = reason.label,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Text(
                text = reason.detail,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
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
