package com.vivek.pulsetrade.core.utils.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.vivek.pulsetrade.R

@Immutable
data class AppPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val accentPrimary: Color,
    val bullGreen: Color,
    val bullGreenBg: Color,
    val bearRed: Color,
    val bearRedBg: Color,
    val warningAmber: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnAccent: Color,
)

@Immutable
data class AppDimens(
    val spaceXxs: Dp,
    val spaceXs: Dp,
    val spaceSm: Dp,
    val spaceMd: Dp,
    val spaceLg: Dp,
    val spaceXl: Dp,
    val radiusSmall: Dp,
    val radiusChip: Dp,
    val radiusCard: Dp,
    val borderStroke: Dp,
    val chartHeight: Dp,
    val chartStrokeWidth: Dp,
    val chartDotRadius: Dp,
    val depthRowHeight: Dp,
    val iconXs: Dp,
    val iconLg: Dp,
)

private val LocalAppPalette = staticCompositionLocalOf<AppPalette> {
    error("AppPalette not provided")
}

private val LocalAppDimens = staticCompositionLocalOf<AppDimens> {
    error("AppDimens not provided")
}

object AppThemeTokens {
    val colors: AppPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAppPalette.current

    val dimens: AppDimens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppDimens.current
}

@Composable
fun PulseTradeTheme(content: @Composable () -> Unit) {
    val palette = AppPalette(
        background = colorResource(R.color.bg_primary),
        surface = colorResource(R.color.surface_card),
        surfaceElevated = colorResource(R.color.surface_elevated),
        border = colorResource(R.color.border_subtle),
        accentPrimary = colorResource(R.color.accent_primary),
        bullGreen = colorResource(R.color.bull_green),
        bullGreenBg = colorResource(R.color.bull_green_bg),
        bearRed = colorResource(R.color.bear_red),
        bearRedBg = colorResource(R.color.bear_red_bg),
        warningAmber = colorResource(R.color.warning_amber),
        textPrimary = colorResource(R.color.text_primary),
        textSecondary = colorResource(R.color.text_secondary),
        textOnAccent = colorResource(R.color.text_on_accent),
    )

    val dimens = AppDimens(
        spaceXxs = dimensionResource(R.dimen.space_xxs),
        spaceXs = dimensionResource(R.dimen.space_xs),
        spaceSm = dimensionResource(R.dimen.space_sm),
        spaceMd = dimensionResource(R.dimen.space_md),
        spaceLg = dimensionResource(R.dimen.space_lg),
        spaceXl = dimensionResource(R.dimen.space_xl),
        radiusSmall = dimensionResource(R.dimen.radius_small),
        radiusChip = dimensionResource(R.dimen.radius_chip),
        radiusCard = dimensionResource(R.dimen.radius_card),
        borderStroke = dimensionResource(R.dimen.border_stroke),
        chartHeight = dimensionResource(R.dimen.chart_height),
        chartStrokeWidth = dimensionResource(R.dimen.chart_stroke_width),
        chartDotRadius = dimensionResource(R.dimen.chart_dot_radius),
        depthRowHeight = dimensionResource(R.dimen.depth_row_height),
        iconXs = dimensionResource(R.dimen.icon_xs),
        iconLg = dimensionResource(R.dimen.icon_lg),
    )

    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        secondary = palette.bullGreen,
        tertiary = palette.warningAmber,
        background = palette.background,
        surface = palette.surface,
        surfaceVariant = palette.surfaceElevated,
        onPrimary = palette.textOnAccent,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        onSurfaceVariant = palette.textSecondary,
        error = palette.bearRed,
        outline = palette.border,
    )

    val typography = Typography(
        titleLarge = TextStyle(
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            color = palette.textPrimary,
        ),
        titleMedium = TextStyle(
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = palette.textPrimary,
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
        ),
        labelSmall = TextStyle(
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary,
        ),
    )

    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalAppDimens provides dimens,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
