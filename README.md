# PulseTrade — Real-Time Fintech & Options Paper Trading (Kotlin / Jetpack Compose)

A production-structured Android trading terminal built with **Kotlin, Jetpack Compose, Hilt, Coroutines/Flow, and Clean Architecture**. Designed for sub-second tick streaming, deterministic order-book matching, price-alert triggers, and portfolio analytics.

## Engineering Highlights
- **Clean Architecture + Multi-Feature Split:** Separated into `core/` (`network`, `security`, `utils/theme`, `utils/components`) and `features/` (`market`, `trade`, `portfolio`, `alerts`).
- **Real-Time Tick Pipeline:** Reactive `StateFlow` tick stream with `EvaluatePriceAlertsUseCase` triggering live watchlist alert banners.
- **Portfolio Analytics:** `ComputePortfolioAnalyticsUseCase` calculates realized/unrealized P&L, cash vs invested allocation %, and order history filters (`ALL`, `FILLED`, `OPEN`, `CANCELLED`).
- **Client-Side Security:** Keystore/AES helpers, `FLAG_SECURE` support, and zero raw Material primitives outside `core/utils/components/`.

## Architecture

```mermaid
flowchart LR
    UI["Compose Screens (Market, Trade, Portfolio)"] --> VM["ViewModels (StateFlow)"]
    VM --> UC["Domain UseCases (Alerts, Order, Analytics)"]
    UC --> Repo["Repositories"]
    Repo --> Local["LocalDataSource (In-Memory / Cache)"]
    Repo --> Remote["MockTickEngine / Gateway"]
```

## Verification & CI
```bash
./gradlew testDebugUnitTest lintDebug
```
- **Test Suite:** `18` unit tests (`0` failures, `0` skipped) + `0` Android Lint errors.
