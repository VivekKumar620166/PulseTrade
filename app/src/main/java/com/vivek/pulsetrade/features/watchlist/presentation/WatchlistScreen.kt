package com.vivek.pulsetrade.features.watchlist.presentation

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.pulsetrade.R
import com.vivek.pulsetrade.core.utils.components.AppCard
import com.vivek.pulsetrade.core.utils.components.AppSecondaryButton
import com.vivek.pulsetrade.core.utils.components.AppTextField
import com.vivek.pulsetrade.core.utils.components.PriceDeltaBadge
import com.vivek.pulsetrade.core.utils.components.SecurityStatusStrip
import com.vivek.pulsetrade.core.utils.components.SelectableChipStrip
import com.vivek.pulsetrade.core.utils.formatter.AppFormatters
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.model.WatchlistFilter

@Composable
fun WatchlistRoute(
    viewModel: WatchlistViewModel,
    onOpenPair: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is WatchlistContract.Effect.NavigateToTrade -> onOpenPair(effect.symbol)
            }
        }
    }

    WatchlistScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
fun WatchlistScreen(
    state: WatchlistContract.State,
    onIntent: (WatchlistContract.Intent) -> Unit,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spaceLg),
    ) {
        SecurityStatusStrip(
            isRootSuspected = state.isRootSuspected,
            isLiveStream = state.isLiveFeed,
        )

        state.breadth?.let { breadth ->
            Spacer(modifier = Modifier.height(dimens.spaceSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.market_breadth_format, breadth.gainersCount, breadth.losersCount),
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = stringResource(
                        R.string.top_mover_format,
                        breadth.topMoverSymbol,
                        AppFormatters.formatSignedPercent(breadth.topMoverChangePct),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.bullGreen,
                )
            }
        }

        Spacer(modifier = Modifier.height(dimens.spaceMd))

        AppTextField(
            value = state.searchQuery,
            onValueChange = { onIntent(WatchlistContract.Intent.UpdateSearchQuery(it)) },
            placeholderText = stringResource(R.string.search_pairs_hint),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        )

        Spacer(modifier = Modifier.height(dimens.spaceSm))

        SelectableChipStrip(
            items = WatchlistFilter.entries,
            selectedItem = state.activeFilter,
            itemKey = { it.name },
            itemLabel = { filter ->
                stringResource(
                    when (filter) {
                        WatchlistFilter.ALL -> R.string.filter_all
                        WatchlistFilter.GAINERS -> R.string.filter_gainers
                        WatchlistFilter.LOSERS -> R.string.filter_losers
                        WatchlistFilter.TOP_VOLUME -> R.string.filter_volume
                    },
                )
            },
            onSelect = { onIntent(WatchlistContract.Intent.SetFilter(it)) },
        )

        Spacer(modifier = Modifier.height(dimens.spaceSm))

        if (state.alerts.isNotEmpty()) {
            val topAlert = state.alerts.first()
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (topAlert.isTriggered) R.string.alert_triggered_format else R.string.alert_armed_format,
                            topAlert.symbol,
                            AppFormatters.formatUsd(topAlert.targetPriceUsd),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (topAlert.isTriggered) colors.bullGreen else colors.accentPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    AppSecondaryButton(
                        text = stringResource(R.string.alert_dismiss_cta),
                        onClick = { onIntent(WatchlistContract.Intent.DismissAlert(topAlert.id)) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(dimens.spaceSm))
        }

        if (state.quotes.isEmpty()) {
            Text(
                text = stringResource(R.string.empty_watchlist),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(dimens.spaceSm),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items = state.quotes, key = { it.symbol }) { quote ->
                    TickerRowCard(
                        quote = quote,
                        onClick = { onIntent(WatchlistContract.Intent.SelectPair(quote.symbol)) },
                        onArmAlert = {
                            onIntent(WatchlistContract.Intent.ArmTargetAlert(quote.symbol, quote.priceUsd))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TickerRowCard(
    quote: TickerQuote,
    onClick: () -> Unit,
    onArmAlert: () -> Unit,
) {
    val dimens = AppThemeTokens.dimens
    AppCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            ) {
                Text(text = quote.symbol, style = MaterialTheme.typography.titleMedium)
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
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            ) {
                Text(
                    text = AppFormatters.formatUsd(quote.priceUsd),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(dimens.spaceXs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PriceDeltaBadge(changePercent24h = quote.changePercent24h)
                    AppSecondaryButton(
                        text = stringResource(R.string.alert_set_cta),
                        onClick = onArmAlert,
                    )
                }
            }
        }
    }
}
