package org.fossify.gallery.compose.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.roundToInt

internal const val TABLET_WIDE_BREAKPOINT_DP = 600f
internal const val TABLET_NAV_RAIL_WIDTH_DP = 80f
internal const val PHONE_REFERENCE_WIDTH_DP = 360f
internal const val DEFAULT_MEDIA_MAX_COLUMNS = 8
internal const val DEFAULT_MEDIA_MIN_TILE_DP = 108f
internal const val DEFAULT_ALBUM_MAX_COLUMNS = 6
internal const val DEFAULT_ALBUM_MIN_TILE_DP = 152f

internal fun effectiveContentWidthDp(
    windowWidthDp: Float,
    railWidthDp: Float = TABLET_NAV_RAIL_WIDTH_DP,
    wideBreakpointDp: Float = TABLET_WIDE_BREAKPOINT_DP,
): Float = if (windowWidthDp >= wideBreakpointDp) {
    (windowWidthDp - railWidthDp).coerceAtLeast(1f)
} else {
    windowWidthDp.coerceAtLeast(1f)
}

internal fun computeEffectiveColumnCount(
    base: Int,
    windowWidthDp: Float,
    maxColumns: Int = DEFAULT_MEDIA_MAX_COLUMNS,
    minTileWidthDp: Float = DEFAULT_MEDIA_MIN_TILE_DP,
    railWidthDp: Float = TABLET_NAV_RAIL_WIDTH_DP,
    wideBreakpointDp: Float = TABLET_WIDE_BREAKPOINT_DP,
): Int {
    if (windowWidthDp <= 0f) return base
    val contentWidthDp = effectiveContentWidthDp(windowWidthDp, railWidthDp, wideBreakpointDp)
    val scaled = (base * contentWidthDp / PHONE_REFERENCE_WIDTH_DP).roundToInt()
    val widthCapped = (contentWidthDp / minTileWidthDp).toInt().coerceAtLeast(base)
    val upperBound = minOf(maxColumns, widthCapped).coerceAtLeast(base)
    return scaled.coerceIn(base, upperBound)
}

/**
 * Scales the user's phone-portrait column preference to larger viewports (tablets in portrait and
 * landscape), accounting for the navigation rail and bounding tile density so cards remain
 * comfortably readable on 8-13" displays.
 */
@Composable
fun rememberEffectiveColumnCount(
    base: Int,
    maxColumns: Int = DEFAULT_MEDIA_MAX_COLUMNS,
    minTileWidthDp: Float = DEFAULT_MEDIA_MIN_TILE_DP,
): Int {
    val density = LocalDensity.current
    val container = LocalWindowInfo.current.containerSize
    val widthDp = with(density) { container.width.toDp().value }
    return computeEffectiveColumnCount(
        base = base,
        windowWidthDp = widthDp,
        maxColumns = maxColumns,
        minTileWidthDp = minTileWidthDp,
    )
}
