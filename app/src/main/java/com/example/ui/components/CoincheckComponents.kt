package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Toll
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AvoidContainer
import com.example.ui.theme.AvoidContent
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.GeckoBrightGreen
import com.example.ui.theme.GeckoDanger
import com.example.ui.theme.GeckoGreen
import com.example.ui.theme.GeckoSuccess
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeutralContainer
import com.example.ui.theme.NeutralContent
import com.example.ui.theme.SafeContainer
import com.example.ui.theme.SafeContent
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.White

@Composable
fun CoincheckTopHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GeckoGreen)
                        .border(2.dp, GeckoBrightGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "G",
                        color = White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SafeContainer,
                border = BorderStroke(1.dp, GeckoBrightGreen)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(GeckoSuccess)
                    )
                    Text(
                        text = stringResource(R.string.solana_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = SafeContent
                    )
                }
            }
        }
        HorizontalDivider(color = BorderLight, thickness = 1.dp)
    }
}

@Composable
fun AddressSearchBar(
    address: String,
    isLoading: Boolean,
    onAddressChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 520.dp

        val inputField: @Composable (Modifier) -> Unit = { modifier ->
            OutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                modifier = modifier.testTag("address_input"),
                singleLine = true,
                enabled = !isLoading,
                leadingIcon = {
                    Icon(Icons.Outlined.Toll, contentDescription = null, tint = GeckoSuccess)
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.address_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    if (address.isNotEmpty()) {
                        IconButton(
                            onClick = onClearClick,
                            modifier = Modifier.testTag("clear_address_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.clear_button_cd),
                                tint = InkMuted
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onPasteClick,
                            modifier = Modifier.testTag("paste_address_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = stringResource(R.string.paste_button_cd),
                                tint = InkSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = SurfaceSubtle,
                    focusedBorderColor = GeckoGreen,
                    unfocusedBorderColor = BorderStrong,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    cursorColor = GeckoGreen
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onCheckClick() })
            )
        }

        val checkButton: @Composable (Modifier) -> Unit = { modifier ->
            Button(
                onClick = onCheckClick,
                enabled = !isLoading && address.isNotBlank(),
                modifier = modifier
                    .height(54.dp)
                    .testTag("check_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeckoGreen,
                    contentColor = White,
                    disabledContainerColor = GeckoBrightGreen,
                    disabledContentColor = White
                ),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.check_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                inputField(Modifier.weight(1f))
                checkButton(Modifier)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                inputField(Modifier.fillMaxWidth())
                checkButton(Modifier.fillMaxWidth())
            }
        }
        Text(
            text = stringResource(R.string.address_helper),
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
        }
    }
}

@Composable
fun ActionButtonsRow(
    isSavingCard: Boolean,
    onCopyReport: () -> Unit,
    onDownloadCard: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onCopyReport,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("copy_report_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GeckoGreen),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = White,
                contentColor = InkPrimary
            )
        ) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.copy_report_button), style = MaterialTheme.typography.labelLarge)
        }

        Button(
            onClick = onDownloadCard,
            enabled = !isSavingCard,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("download_card_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GeckoGreen,
                contentColor = White,
                disabledContainerColor = GeckoBrightGreen,
                disabledContentColor = White
            )
        ) {
            if (isSavingCard) {
                CircularProgressIndicator(Modifier.size(18.dp), color = White, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.download_card_button), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun HowItWorks() {
    val steps = listOf(
        Triple(Icons.Outlined.ContentPaste, R.string.step1_title, R.string.step1_desc),
        Triple(Icons.Outlined.Search, R.string.step2_title, R.string.step2_desc),
        Triple(Icons.Rounded.Shield, R.string.step3_title, R.string.step3_desc)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.how_it_works_title),
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary
        )
        steps.forEach { (icon, title, description) ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = White,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = GeckoSuccess, modifier = Modifier.size(24.dp))
                    Column {
                        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun LoadingCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceSubtle),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = GeckoGreen,
                strokeWidth = 3.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.loading_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Text(
                    text = stringResource(R.string.loading_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
fun ErrorCard(
    message: String,
    isMissingApiKey: Boolean,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AvoidContainer),
        border = BorderStroke(1.dp, GeckoDanger.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AvoidContent,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.error_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = AvoidContent
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary
                )
                if (!isMissingApiKey) {
                    Text(
                        text = stringResource(R.string.error_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                OutlinedButton(onClick = onRetry, modifier = Modifier.testTag("try_again_button")) {
                    Text(stringResource(R.string.try_again_button), color = InkPrimary)
                }
            }
        }
    }
}

@Composable
fun DisclaimerBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = NeutralContainer,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = NeutralContent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = stringResource(R.string.disclaimer_text),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}
