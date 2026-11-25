package com.vivek.pulsetrade.core.utils.constants

object AppConstants {

    object Network {
        const val MEDIA_TYPE_JSON = "application/json"
        const val CONNECT_TIMEOUT_SEC = 12L
        const val READ_TIMEOUT_SEC = 15L
        const val PING_INTERVAL_SEC = 20L
        const val MAX_RECONNECT_EXPONENT = 4
        const val QUERY_PARAM_STREAMS = "streams"
        const val MINI_TICKER_SUFFIX = "@miniTicker"
        const val SIMULATOR_TICK_DELAY_MS = 900L
        const val SIMULATOR_FALLBACK_WINDOW_TICKS = 8
        const val SIMULATOR_SEED = 42
        const val REDACT_HEADER_AUTH = "Authorization"
        const val REDACT_HEADER_API_KEY = "X-API-KEY"
        const val REDACT_HEADER_COOKIE = "Cookie"
    }

    object Database {
        const val NAME = "pulsetrade_ssot.db"
        const val QUANTITY_EPSILON = 1e-8
    }

    object Chart {
        const val MIN_RENDER_POINTS = 2
        const val GRID_LINE_DIVISIONS = 4
        const val DASH_ON_PX = 8f
        const val DASH_OFF_PX = 8f
        const val FILL_TOP_ALPHA = 0.28f
        const val GRID_ALPHA = 0.45f
    }

    object Trading {
        const val BPS_DIVISOR = 10_000.0
        const val PERCENT_MULTIPLIER = 100.0
        const val ORDER_BOOK_STEP_FRACTION = 0.0006
        const val DEFAULT_ORDER_QTY_TEXT = "0.05"
        const val MIN_DEPTH_BAR_FRACTION = 0.08f
        const val MAX_DEPTH_BAR_FRACTION = 1.0f
    }
}
