package com.vivek.pulsetrade.features.portfolio.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.pulsetrade.R
import com.vivek.pulsetrade.core.security.PrivacyWindowGuard
import com.vivek.pulsetrade.core.utils.components.AppCard
import com.vivek.pulsetrade.core.utils.components.AppSecondaryButton
import com.vivek.pulsetrade.core.utils.components.MetricColumn
import com.vivek.pulsetrade.core.utils.components.PriceDeltaBadge
import com.vivek.pulsetrade.core.utils.components.PrivacyMaskedAmount
import com.vivek.pulsetrade.core.utils.components.SectionHeader
import com.vivek.pulsetrade.core.utils.formatter.AppFormatters
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens
import com.vivek.pulsetrade.core.utils.components.SelectableChipStrip
import com.vivek.pulsetrade.domain.model.OrderHistoryFilter
import com.vivek.pulsetrade.domain.model.OrderSide

@Composable
fun PortfolioRoute(
    viewModel: PortfolioViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PortfolioContract.Effect.CopyOrderIdSensitive -> {
                    PrivacyWindowGuard.copySensitiveValue(
                        context = context,
                        label = context.getString(R.string.clipboard_order_label),
                        value = effect.orderId,
                    )
                    snackbarHostState.showSnackbar(context.getString(R.string.order_ref_copied))
                }
                PortfolioContract.Effect.AccountResetCompleted -> {
                    snackbarHostState.showSnackbar(context.getString(R.string.reset_account_done))
                }
            }
        }
    }

    PortfolioScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
fun PortfolioScreen(
    state: PortfolioContract.State,
    onIntent: (PortfolioContract.Intent) -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    val summary = state.summary
    val maskPlaceholder = stringResource(R.string.privacy_mask_placeholder)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spaceLg),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceMd),
    ) {
        item(key = "equity_header") {
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.portfolio_equity_label),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        PrivacyMaskedAmount(
                            amountUsd = summary?.totalEquityUsd ?: 0.0,
                            isMasked = state.isPrivacyMasked,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onIntent(PortfolioContract.Intent.TogglePrivacyMask) }) {
                            Icon(
                                imageVector = if (state.isPrivacyMasked) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.privacy_toggle_desc),
                                tint = colors.accentPrimary,
                            )
                        }
                        AppSecondaryButton(
                            text = stringResource(R.string.reset_account_cta),
                            onClick = { onIntent(PortfolioContract.Intent.ResetPaperAccount) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(dimens.spaceMd))

                val pnl = summary?.totalUnrealizedPnlUsd ?: 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricColumn(
                        label = stringResource(R.string.cash_available_label),
                        value = if (state.isPrivacyMasked) maskPlaceholder else AppFormatters.formatUsd(summary?.cashBalanceUsd ?: 0.0),
                    )
                    MetricColumn(
                        label = stringResource(R.string.holdings_value_label),
                        value = if (state.isPrivacyMasked) maskPlaceholder else AppFormatters.formatUsd(summary?.holdingsValueUsd ?: 0.0),
                    )
                    MetricColumn(
                        label = stringResource(R.string.unrealized_pnl_label),
                        value = if (state.isPrivacyMasked) maskPlaceholder else AppFormatters.formatUsd(pnl),
                        alignment = Alignment.End,
                        valueColor = if (pnl >= 0.0) colors.bullGreen else colors.bearRed,
                    )
                }
                state.analytics?.let { analytics ->
                    Spacer(modifier = Modifier.height(dimens.spaceSm))
                    Text(
                        text = stringResource(
                            R.string.allocation_summary_format,
                            analytics.cashAllocationPercent,
                            analytics.investedAllocationPercent,
                            analytics.largestPositionSymbol,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        item(key = "security_controls") {
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.biometric_gate_title), style = MaterialTheme.typography.titleMedium)
                        Text(text = stringResource(R.string.screen_shield_on), style = MaterialTheme.typography.labelSmall, color = colors.bullGreen)
                    }
                    Switch(
                        checked = state.biometricOrdersEnabled,
                        onCheckedChange = { onIntent(PortfolioContract.Intent.SetBiometricOrders(it)) },
                    )
                }
            }
        }

        item(key = "holdings_heading") {
            SectionHeader(title = stringResource(R.string.holdings_title))
        }

        val holdings = summary?.holdings.orEmpty()
        if (holdings.isEmpty()) {
            item(key = "holdings_empty") {
                Text(text = stringResource(R.string.empty_holdings), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        } else {
            items(holdings, key = { "hold_${it.symbol}" }) { holding ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = holding.symbol, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(
                                    R.string.holding_qty_avg_format,
                                    AppFormatters.formatQuantity(holding.quantity),
                                    AppFormatters.formatUsd(holding.avgEntryPriceUsd),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (state.isPrivacyMasked) maskPlaceholder else AppFormatters.formatUsd(holding.marketValueUsd),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                            PriceDeltaBadge(changePercent24h = holding.unrealizedPnlPercent)
                        }
                    }
                }
            }
        }

        item(key = "orders_heading") {
            SectionHeader(
                title = stringResource(R.string.recent_orders_title),
                subtitle = stringResource(R.string.orders_tap_copy_hint),
            )
            Spacer(modifier = Modifier.height(dimens.spaceSm))
            SelectableChipStrip(
                items = OrderHistoryFilter.entries,
                selectedItem = state.orderFilter,
                itemKey = { it.name },
                itemLabel = { filter ->
                    stringResource(
                        when (filter) {
                            OrderHistoryFilter.ALL -> R.string.order_filter_all
                            OrderHistoryFilter.BUY_ONLY -> R.string.order_filter_buy
                            OrderHistoryFilter.SELL_ONLY -> R.string.order_filter_sell
                        },
                    )
                },
                onSelect = { onIntent(PortfolioContract.Intent.SetOrderFilter(it)) },
            )
        }

        val orders = state.filteredOrders
        if (orders.isEmpty()) {
            item(key = "orders_empty") {
                Text(text = stringResource(R.string.empty_orders), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        } else {
            items(orders, key = { it.id }) { order ->
                AppCard(
                    modifier = Modifier.clickable { onIntent(PortfolioContract.Intent.CopyOrderReference(order.id)) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${order.side.name} ${order.symbol}",
                            color = if (order.side == OrderSide.BUY) colors.bullGreen else colors.bearRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (state.isPrivacyMasked) maskPlaceholder else AppFormatters.formatUsd(order.totalUsd),
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.holding_qty_avg_format,
                            AppFormatters.formatQuantity(order.quantity),
                            AppFormatters.formatUsd(order.executionPriceUsd),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
