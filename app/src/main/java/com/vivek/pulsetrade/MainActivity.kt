package com.vivek.pulsetrade

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vivek.pulsetrade.core.security.BiometricAuthHelper
import com.vivek.pulsetrade.core.security.PrivacyWindowGuard
import com.vivek.pulsetrade.core.security.SessionLockManager
import com.vivek.pulsetrade.core.utils.components.AppPrimaryButton
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens
import com.vivek.pulsetrade.core.utils.theme.PulseTradeTheme
import com.vivek.pulsetrade.features.orderbook.presentation.TradeContract
import com.vivek.pulsetrade.features.orderbook.presentation.TradeRoute
import com.vivek.pulsetrade.features.orderbook.presentation.TradeViewModel
import com.vivek.pulsetrade.features.portfolio.presentation.PortfolioRoute
import com.vivek.pulsetrade.features.portfolio.presentation.PortfolioViewModel
import com.vivek.pulsetrade.features.watchlist.presentation.WatchlistRoute
import com.vivek.pulsetrade.features.watchlist.presentation.WatchlistViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private enum class PulseTab {
    MARKETS,
    TRADE,
    PORTFOLIO,
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var biometricAuthHelper: BiometricAuthHelper

    @Inject
    lateinit var sessionLockManager: SessionLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PrivacyWindowGuard.setScreenShield(this, enabled = true)
        enableEdgeToEdge()

        setContent {
            PulseTradeTheme {
                val isLocked by sessionLockManager.isLocked.collectAsStateWithLifecycle()
                if (isLocked) {
                    SessionLockOverlay(
                        onUnlock = {
                            biometricAuthHelper.authenticate(
                                activity = this,
                                title = getString(R.string.biometric_unlock_title),
                                subtitle = getString(R.string.biometric_unlock_subtitle),
                                fallbackErrorMessage = getString(R.string.err_biometric_failed),
                                onAuthorized = { sessionLockManager.unlock() },
                                onDenied = {},
                            )
                        },
                    )
                } else {
                    PulseTradeRootScaffold(biometricAuthHelper = biometricAuthHelper)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseTradeRootScaffold(biometricAuthHelper: BiometricAuthHelper) {
    val colors = AppThemeTokens.colors
    var activeTab by rememberSaveable { mutableStateOf(PulseTab.MARKETS) }
    val snackbarHostState = remember { SnackbarHostState() }

    val watchlistViewModel: WatchlistViewModel = hiltViewModel()
    val tradeViewModel: TradeViewModel = hiltViewModel()
    val portfolioViewModel: PortfolioViewModel = hiltViewModel()

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(text = stringResource(R.string.tagline_paper_desk), style = MaterialTheme.typography.labelSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                NavigationBarItem(
                    selected = activeTab == PulseTab.MARKETS,
                    onClick = { activeTab = PulseTab.MARKETS },
                    icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_markets)) },
                )
                NavigationBarItem(
                    selected = activeTab == PulseTab.TRADE,
                    onClick = { activeTab = PulseTab.TRADE },
                    icon = { Icon(Icons.Filled.CandlestickChart, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_trade)) },
                )
                NavigationBarItem(
                    selected = activeTab == PulseTab.PORTFOLIO,
                    onClick = { activeTab = PulseTab.PORTFOLIO },
                    icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_portfolio)) },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (activeTab) {
                PulseTab.MARKETS -> WatchlistRoute(
                    viewModel = watchlistViewModel,
                    onOpenPair = { symbol ->
                        tradeViewModel.onIntent(TradeContract.Intent.SelectSymbol(symbol))
                        activeTab = PulseTab.TRADE
                    },
                )
                PulseTab.TRADE -> TradeRoute(
                    viewModel = tradeViewModel,
                    biometricAuthHelper = biometricAuthHelper,
                    snackbarHostState = snackbarHostState,
                )
                PulseTab.PORTFOLIO -> PortfolioRoute(
                    viewModel = portfolioViewModel,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }
}

@Composable
private fun SessionLockOverlay(onUnlock: () -> Unit) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(dimens.spaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = colors.accentPrimary,
            modifier = Modifier.size(dimens.iconLg),
        )
        Spacer(modifier = Modifier.height(dimens.spaceMd))
        Text(
            text = stringResource(R.string.biometric_unlock_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(dimens.spaceSm))
        Text(
            text = stringResource(R.string.biometric_unlock_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.height(dimens.spaceLg))
        AppPrimaryButton(
            text = stringResource(R.string.biometric_unlock_cta),
            onClick = onUnlock,
        )
    }
}
