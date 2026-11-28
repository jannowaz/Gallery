package org.fossify.gallery.compose.components
import androidx.compose.ui.res.stringResource
import org.fossify.gallery.R

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.gallery.compose.theme.AppMotion
import org.fossify.gallery.compose.theme.LocalSpacing
import org.fossify.gallery.compose.theme.Radius

/**
 * Editable, thumb-reachable search field shown at the bottom (above the nav bar / keyboard).
 * You type directly in it; results are rendered dynamically above by the caller. No extra sheet.
 *
 * The leading icon doubles as the app's only drawer entry point (a Maps-style pattern: hamburger
 * when idle, back-arrow while search is active) so the screen doesn't need a separate FAB just to
 * open the drawer.
 */
@Composable
fun BottomSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClear: () -> Unit,
    onMenuClick: () -> Unit = {},
    isActive: Boolean = false,
    onSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
    searching: Boolean = false,
    onOpenFilterAndView: () -> Unit = {},
    filtersAvailable: Boolean = true,
    hasActiveFilter: Boolean = false,
    placeholderRes: Int = R.string.search_hint_compact,
    showMenuIcon: Boolean = true,
) {
    val s = LocalSpacing.current
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = s.md, vertical = s.xs),
        shape = RoundedCornerShape(Radius.xl),
        // Keep the persistent chrome visually quiet. The search field is a dock above the
        // navigation bar, not a second content card; the outline supplies its edge after the
        // fill moved down one tonal step. This keeps the large pill from becoming the brightest
        // object on every screen.
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
        tonalElevation = 1.dp,
    ) {
        // Keep every action at Material's recommended 48dp touch target. The blur action already
        // establishes this row height, so the other controls gain usability without making the
        // bottom chrome any taller.
        Row(Modifier.padding(horizontal = s.xs, vertical = s.xs), verticalAlignment = Alignment.CenterVertically) {
            SearchLeadingButton(
                isActive = isActive,
                showMenuIcon = showMenuIcon,
                onClear = onClear,
                onMenuClick = onMenuClick,
                onRequestFocus = { runCatching { focusRequester.requestFocus() } },
            )
            val placeholderText = stringResource(placeholderRes)
            Box(
                Modifier
                    .weight(1f)
                    .padding(end = if (!filtersAvailable && !searching && value.isEmpty()) s.sm else 0.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholderText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 20.dp)
                        .semantics { contentDescription = placeholderText }
                        .focusRequester(focusRequester)
                        .onFocusChanged { onFocusChanged(it.isFocused) },
                )
            }
            SearchTrailingActions(
                searching = searching,
                hasQuery = value.isNotEmpty(),
                filtersAvailable = filtersAvailable,
                hasActiveFilter = hasActiveFilter,
                onClear = onClear,
                onOpenFilterAndView = onOpenFilterAndView,
            )
        }
    }
}

@Composable
private fun SearchLeadingButton(
    isActive: Boolean,
    showMenuIcon: Boolean,
    onClear: () -> Unit,
    onMenuClick: () -> Unit,
    onRequestFocus: () -> Unit,
) {
    IconButton(
        onClick = {
            when {
                isActive -> onClear()
                showMenuIcon -> onMenuClick()
                else -> onRequestFocus()
            }
        },
        modifier = Modifier.size(48.dp),
    ) {
        Crossfade(
            targetState = isActive,
            animationSpec = AppMotion.short,
            label = "searchLeadingIcon",
        ) { active ->
            val leadingIcon = when {
                active -> Icons.AutoMirrored.Filled.ArrowBack
                showMenuIcon -> Icons.Default.Menu
                else -> Icons.Default.Search
            }
            val leadingDescRes = when {
                active -> R.string.cd_close
                showMenuIcon -> R.string.nav_menu_open
                else -> R.string.cd_search
            }
            Icon(
                leadingIcon,
                contentDescription = stringResource(leadingDescRes),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchTrailingActions(
    searching: Boolean,
    hasQuery: Boolean,
    filtersAvailable: Boolean,
    hasActiveFilter: Boolean,
    onClear: () -> Unit,
    onOpenFilterAndView: () -> Unit,
) {
    AnimatedVisibility(
        visible = searching || hasQuery,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally(),
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (searching) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else if (hasQuery) {
                IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Close,
                        stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (filtersAvailable) {
        Box {
            IconButton(onClick = onOpenFilterAndView, modifier = Modifier.size(48.dp)) {
                val filterTint = if (hasActiveFilter) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = stringResource(R.string.filter_label),
                    tint = filterTint,
                )
            }
            if (hasActiveFilter) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 6.dp)
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
    }
}
