# PulseTrade

Native Android (Kotlin, Jetpack Compose, MVI) paper-trading desk with live Binance WebSocket streams, CoinGecko REST baseline, Room offline SSOT, and AndroidKeyStore AES-256-GCM balance protection.

## Architecture

- **Pattern:** Feature-First Clean Architecture (`presentation -> domain <- data`) with unidirectional MVI (`StateFlow` state + `SharedFlow` effects).
- **UI & Shared System (`core/utils/`):** Theme tokens, dimensions, strings, formatters, Flow helpers, and shared Compose components backed by XML resources (`colors.xml`, `dimens.xml`, `strings.xml`).
- **Stream Strategy (`core/network/`):** Primary Binance `@miniTicker` WSS feed with CoinGecko REST hydration and automatic exponential-backoff fallback to `SimulatedMarketStream`.
- **Persistence & Security (`core/database/`, `core/security/`):** Room indexed DAOs (`@Transaction` atomic order settlement), `AndroidKeyStore` AES-GCM encrypted paper cash balance in DataStore, `BiometricPrompt` trade confirmation, `FLAG_SECURE`, `allowBackup="false"`, and lifecycle inactivity auto-lock.

## Complexity Notes

- **Ticker Merging:** `ConcurrentHashMap<String, TickerQuote>` gives `O(1)` symbol updates without `O(n^2)` list scans.
- **Chart Series:** Bounded `RingBuffer<CandlePoint>` guarantees `O(1)` append and `O(k)` memory; timeframe aggregation (`1M / 5M / 15M / 1H`) runs in a single `O(k)` pass.
- **Portfolio Valuation:** `ObservePortfolioSummaryUseCase` builds a symbol-to-price map for `O(n + m)` mark-to-market calculation.

## Verification

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```
