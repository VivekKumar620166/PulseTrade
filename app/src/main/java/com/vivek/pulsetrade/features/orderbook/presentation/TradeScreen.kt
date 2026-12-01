package com.vivek.pulsetrade.features.orderbook.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.pulsetrade.R
import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.config.InstrumentCatalog
import com.vivek.pulsetrade.core.security.BiometricAuthHelper
import com.vivek.pulsetrade.core.utils.components.AppCard
import com.vivek.pulsetrade.core.utils.components.AppPrimaryButton
import com.vivek.pulsetrade.core.utils.components.AppSecondaryButton
import com.vivek.pulsetrade.core.utils.components.AppTextField
import com.vivek.pulsetrade.core.utils.components.LabeledValueRow
import com.vivek.pulsetrade.core.utils.components.PriceDeltaBadge
import com.vivek.pulsetrade.core.utils.components.SectionHeader
import com.vivek.pulsetrade.core.utils.components.SelectableChipStrip
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.core.utils.formatter.AppFormatters
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens
import com.vivek.pulsetrade.domain.model.ChartTimeframe
import com.vivek.pulsetrade.domain.model.OrderBookLevel
import com.vivek.pulsetrade.domain.model.OrderBookSnapshot
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.features.chart.presentation.PulsePriceChartCanvas

@Composable
fun TradeRoute(
    viewModel: TradeViewModel,
    biometricAuthHelper: BiometricAuthHelper,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bioTitle = stringResource(R.string.biometric_gate_title)
    val bioSubtitle = stringResource(R.string.biometric_gate_subtitle)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TradeContract.Effect.RequestBiometricConfirmation -> {
                    val activity = context as? FragmentActivity
                    if (activity != null) {
                        biometricAuthHelper.authenticate(
                            activity = activity,
                            title = bioTitle,
                            subtitle = "$bioSubtitle (${effect.side.name} ${AppFormatters.formatQuantity(effect.quantity)} ${effect.symbol})",
                            fallbackErrorMessage = context.getString(R.string.err_biometric_failed),
                            onAuthorized = { viewModel.onIntent(TradeContract.Intent.OnBiometricAuthorized) },
                            onDenied = { reason -> viewModel.onIntent(TradeContract.Intent.OnBiometricDenied(reason)) },
                        )
                    } else {
                        viewModel.onIntent(TradeContract.Intent.OnBiometricAuthorized)
                    }
                }
                is TradeContract.Effect.OrderExecuted -> {
                    val order = effect.order
                    val msg = context.getString(
                        R.string.order_filled_format,
                        order.side.name,
                        AppFormatters.formatQuantity(order.quantity),
                        order.symbol,
                        AppFormatters.formatUsd(order.executionPriceUsd),
                    )
                    snackbarHostState.showSnackbar(msg)
                }
                is TradeContract.Effect.OrderFailed -> {
                    val msg = when (val err = effect.error) {
                        AppError.InsufficientBalance -> context.getString(R.string.err_insufficient_cash)
                        AppError.InsufficientHoldings -> context.getString(R.string.err_insufficient_holding)
                        AppError.InvalidOrderQuantity -> context.getString(R.string.err_invalid_qty)
                        is AppError.SecurityBlocked -> err.reason
                        is AppError.Storage -> err.detail
                        is AppError.Network -> err.detail
                        is AppError.Unknown -> err.detail
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            }
        }
    }

    TradeScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
fun TradeScreen(
    state: TradeContract.State,
    onIntent: (TradeContract.Intent) -> Unit,
) {
    val dimens = AppThemeTokens.dimens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimens.spaceLg),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceMd),
    ) {
        SelectableChipStrip(
            items = InstrumentCatalog.supported,
            selectedItem = InstrumentCatalog.bySymbol[state.selectedSymbol] ?: InstrumentCatalog.supported.first(),
            itemKey = { it.symbol },
            itemLabel = { it.baseAsset },
            onSelect = { onIntent(TradeContract.Intent.SelectSymbol(it.symbol)) },
        )

        val quote = state.quote
        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = state.selectedSymbol, style = MaterialTheme.typography.titleLarge)
                    Text(text = quote?.displayName.orEmpty(), style = MaterialTheme.typography.labelMedium)
                }
                if (quote != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = AppFormatters.formatUsd(quote.priceUsd),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        PriceDeltaBadge(changePercent24h = quote.changePercent24h)
                    }
                }
            }

            if (quote != null) {
                Spacer(modifier = Modifier.height(dimens.spaceXs))
                Text(
                    text = stringResource(
                        R.string.pair_range_vol_format,
                        AppFormatters.formatUsd(quote.high24h),
                        AppFormatters.formatUsd(quote.low24h),
                        AppFormatters.formatCompactUsd(quote.volume24hUsd),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Spacer(modifier = Modifier.height(dimens.spaceSm))

            SelectableChipStrip(
                items = ChartTimeframe.entries,
                selectedItem = state.timeframe,
                itemKey = { it.name },
                itemLabel = { tf ->
                    stringResource(
                        when (tf) {
                            ChartTimeframe.M1 -> R.string.tf_1m
                            ChartTimeframe.M5 -> R.string.tf_5m
                            ChartTimeframe.M15 -> R.string.tf_15m
                            ChartTimeframe.H1 -> R.string.tf_1h
                        },
                    )
                },
                onSelect = { onIntent(TradeContract.Intent.SelectTimeframe(it)) },
            )

            Spacer(modifier = Modifier.height(dimens.spaceSm))

            PulsePriceChartCanvas(
                points = state.chartPoints,
                isPositiveTrend = (quote?.changePercent24h ?: 0.0) >= 0.0,
            )
        }

        OrderTicketCard(state = state, onIntent = onIntent)

        state.orderBook?.let { snapshot ->
            OrderBookDepthCard(
                snapshot = snapshot,
                onTapLevel = { qty, targetSide ->
                    onIntent(TradeContract.Intent.FillFromOrderBook(qty, targetSide))
                },
            )
        }
    }
}

@Composable
private fun OrderTicketCard(
    state: TradeContract.State,
    onIntent: (TradeContract.Intent) -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${stringResource(R.string.cash_available_label)}: ${AppFormatters.formatUsd(state.cashBalanceUsd)}",
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = stringResource(R.string.held_qty_format, AppFormatters.formatQuantity(state.holdingQuantity)),
                style = MaterialTheme.typography.labelMedium,
            )
        }

        Spacer(modifier = Modifier.height(dimens.spaceMd))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            OrderSide.entries.forEachIndexed { idx, orderSide ->
                SegmentedButton(
                    selected = state.side == orderSide,
                    onClick = { onIntent(TradeContract.Intent.SetOrderSide(orderSide)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, OrderSide.entries.size),
                    label = {
                        Text(
                            text = stringResource(
                                if (orderSide == OrderSide.BUY) R.string.order_side_buy else R.string.order_side_sell,
                            ),
                        )
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(dimens.spaceMd))

        AppTextField(
            value = state.quantityInput,
            onValueChange = { onIntent(TradeContract.Intent.UpdateQuantity(it)) },
            labelText = stringResource(R.string.order_qty_label),
            keyboardType = KeyboardType.Decimal,
        )

        Spacer(modifier = Modifier.height(dimens.spaceSm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
        ) {
            AllocationPreset.entries.forEach { preset ->
                AppSecondaryButton(
                    text = stringResource(
                        when (preset) {
                            AllocationPreset.Q25 -> R.string.pct_25
                            AllocationPreset.H50 -> R.string.pct_50
                            AllocationPreset.T75 -> R.string.pct_75
                            AllocationPreset.MAX100 -> R.string.pct_100
                        },
                    ),
                    onClick = { onIntent(TradeContract.Intent.ApplyAllocationPercent(preset.percent)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        state.preview?.let { preview ->
            Spacer(modifier = Modifier.height(dimens.spaceMd))
            LabeledValueRow(
                label = stringResource(R.string.order_est_price_label),
                value = AppFormatters.formatUsd(preview.estimatedFillPriceUsd),
            )
            Spacer(modifier = Modifier.height(dimens.spaceXs))
            LabeledValueRow(
                label = stringResource(R.string.order_est_total_label),
                value = AppFormatters.formatUsd(preview.estimatedNotionalUsd),
                valueColor = if (preview.canExecute) colors.textPrimary else colors.bearRed,
            )
        }

        Spacer(modifier = Modifier.height(dimens.spaceMd))

        val isBuy = state.side == OrderSide.BUY
        AppPrimaryButton(
            text = stringResource(if (isBuy) R.string.order_submit_buy else R.string.order_submit_sell),
            onClick = { onIntent(TradeContract.Intent.SubmitOrder) },
            enabled = !state.isSubmitting && state.quote != null,
            containerColor = if (isBuy) colors.bullGreen else colors.bearRed,
        )
    }
}

@Composable
private fun OrderBookDepthCard(
    snapshot: OrderBookSnapshot,
    onTapLevel: (Double, OrderSide) -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens

    AppCard {
        SectionHeader(
            title = stringResource(R.string.order_book_title),
            subtitle = stringResource(R.string.spread_bps_format, AppFormatters.formatSpreadBps(snapshot.spreadBps)),
        )
        Text(text = stringResource(R.string.order_book_tap_hint), style = MaterialTheme.typography.labelSmall)

        Spacer(modifier = Modifier.height(dimens.spaceSm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceMd),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            ) {
                Text(
                    text = stringResource(R.string.order_book_bid),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.bullGreen,
                )
                snapshot.bids.forEach { level ->
                    DepthRow(
                        level = level,
                        isBid = true,
                        onClick = { onTapLevel(level.quantity, OrderSide.SELL) },
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            ) {
                Text(
                    text = stringResource(R.string.order_book_ask),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.bearRed,
                )
                snapshot.asks.forEach { level ->
                    DepthRow(
                        level = level,
                        isBid = false,
                        onClick = { onTapLevel(level.quantity, OrderSide.BUY) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DepthRow(
    level: OrderBookLevel,
    isBid: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    val barColor = if (isBid) colors.bullGreenBg else colors.bearRedBg
    val priceColor = if (isBid) colors.bullGreen else colors.bearRed

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.radiusSmall))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(
                    level.depthFraction.coerceIn(
                        AppConstants.Trading.MIN_DEPTH_BAR_FRACTION,
                        AppConstants.Trading.MAX_DEPTH_BAR_FRACTION,
                    ),
                )
                .height(dimens.depthRowHeight)
                .align(if (isBid) Alignment.CenterEnd else Alignment.CenterStart)
                .background(barColor),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spaceXs, vertical = dimens.spaceXxs),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = AppFormatters.formatUsd(level.price),
                style = MaterialTheme.typography.labelSmall,
                color = priceColor,
            )
            Text(
                text = AppFormatters.formatDepthSize(level.quantity),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
