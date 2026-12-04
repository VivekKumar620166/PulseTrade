package com.vivek.pulsetrade.core.utils.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.vivek.pulsetrade.R
import com.vivek.pulsetrade.core.utils.formatter.AppFormatters
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AppThemeTokens.colors.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimens.radiusCard),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(dimens.borderStroke, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(dimens.spaceLg),
            content = content,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (subtitle != null) {
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun LabeledValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppThemeTokens.colors.textPrimary,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

@Composable
fun MetricColumn(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start,
    valueColor: Color = AppThemeTokens.colors.textPrimary,
) {
    Column(horizontalAlignment = alignment) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    labelText: String? = null,
    placeholderText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = labelText?.let { { Text(it) } },
        placeholder = placeholderText?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(dimens.radiusCard),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accentPrimary,
            unfocusedBorderColor = colors.border,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AppThemeTokens.colors.accentPrimary,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = colors.textOnAccent,
        ),
        shape = RoundedCornerShape(dimens.radiusChip),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = AppThemeTokens.dimens
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(dimens.radiusChip),
        modifier = modifier,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun <T> SelectableChipStrip(
    items: List<T>,
    selectedItem: T,
    itemKey: (T) -> Any,
    itemLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = AppThemeTokens.dimens
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
    ) {
        items(items, key = itemKey) { item ->
            FilterChip(
                selected = item == selectedItem,
                onClick = { onSelect(item) },
                label = { Text(text = itemLabel(item)) },
            )
        }
    }
}

@Composable
fun PriceDeltaBadge(
    changePercent24h: Double,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    val isPositive = changePercent24h >= 0.0
    val bg = if (isPositive) colors.bullGreenBg else colors.bearRedBg
    val fg = if (isPositive) colors.bullGreen else colors.bearRed

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(dimens.radiusChip))
            .background(bg)
            .padding(horizontal = dimens.spaceSm, vertical = dimens.spaceXs),
    ) {
        Text(
            text = AppFormatters.formatSignedPercent(changePercent24h),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun PrivacyMaskedAmount(
    amountUsd: Double,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
    color: Color = AppThemeTokens.colors.textPrimary,
) {
    val display = if (isMasked) {
        "$ ${stringResource(R.string.privacy_mask_placeholder)}"
    } else {
        AppFormatters.formatUsd(amountUsd)
    }
    Text(
        text = display,
        modifier = modifier,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
fun SecurityStatusStrip(
    isRootSuspected: Boolean,
    isLiveStream: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    val statusColor = if (isRootSuspected) colors.warningAmber else colors.bullGreen
    val statusLabel = stringResource(
        if (isRootSuspected) R.string.security_warning_root else R.string.security_badge_protected,
    )
    val streamTag = stringResource(if (isLiveStream) R.string.status_live_ws else R.string.status_sim_stream)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.radiusChip))
            .background(colors.surfaceElevated)
            .padding(horizontal = dimens.spaceMd, vertical = dimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = if (isRootSuspected) Icons.Filled.Warning else Icons.Filled.Shield,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(dimens.iconXs),
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
            )
        }
        Text(
            text = streamTag,
            style = MaterialTheme.typography.labelSmall,
            color = if (isLiveStream) colors.bullGreen else colors.accentPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}
