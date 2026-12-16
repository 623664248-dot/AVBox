package com.github.avbox.osc.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_back
import com.github.avbox.shared.ui.resources.ic_arrow_left
import org.jetbrains.compose.resources.stringResource

// Official-style collapsing large title, shared by every settings
// sub-page: no scaffold top bar; the round glass back button and the
// 32sp bold title float above the scrolling content. Scrolling up
// shrinks the title (32sp -> 20sp) and lifts it next to the back
// button over 64dp; scrolling back to the top restores it. Optional
// actions float at the top right and coexist with the title.

/** 0 = expanded at rest, 1 = fully collapsed after 64dp scroll. */
@Composable
fun rememberCollapseFraction(scrollState: ScrollState): Float {
    val density = LocalDensity.current
    val collapse by remember(scrollState, density) {
        derivedStateOf {
            val rangePx = with(density) { 64.dp.toPx() }
            (scrollState.value / rangePx).coerceIn(0f, 1f)
        }
    }
    return collapse
}

/** LazyColumn variant of [rememberCollapseFraction]. */
@Composable
fun rememberCollapseFraction(listState: LazyListState): Float {
    val density = LocalDensity.current
    val collapse by remember(listState, density) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                val rangePx = with(density) { 64.dp.toPx() }
                (listState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
            }
        }
    }
    return collapse
}

/** Top spacer height clearing the floating back row + large title. */
@Composable
fun collapsingHeaderSpacerHeight(): Dp {
    val density = LocalDensity.current
    val statusTop = with(density) {
        statusBarInsetsIgnoringVisibility().getTop(density).toDp()
    }
    return statusTop + 120.dp
}

/**
 * Floating header layer; place last inside the page's root Box (the
 * AppTopBarScaffold content lambda provides one) so it draws above
 * the scrolling content.
 */
@Composable
fun BoxScope.CollapsingTitleOverlay(
    title: String,
    onNavigateBack: () -> Unit,
    collapse: Float,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val statusTop = with(density) {
        statusBarInsetsIgnoringVisibility().getTop(density).toDp()
    }
    // Gradient scrim (not a hard dock band) so content sliding under
    // the back button / title stays readable in both themes.
    val scrimColor = MaterialTheme.colorScheme.surfaceContainer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(statusTop + 64.dp + (56 * (1f - collapse)).dp)
            .background(
                Brush.verticalGradient(
                    0f to scrimColor.copy(alpha = 0.95f),
                    0.6f to scrimColor.copy(alpha = 0.75f),
                    1f to scrimColor.copy(alpha = 0f),
                )
            ),
    )
    Box(
        modifier = Modifier.offset {
            IntOffset(
                x = with(density) { 12.dp.roundToPx() },
                y = with(density) { (statusTop + 12.dp).roundToPx() },
            )
        },
    ) {
        TopBarActionBox(Res.drawable.ic_arrow_left, stringResource(Res.string.common_back), onClick = onNavigateBack)
    }
    Text(
        text = title,
        fontSize = (32f - 12f * collapse).sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.offset {
            IntOffset(
                // expanded: 16dp left aligned; collapsed: right of back button
                x = with(density) { (16f + 48f * collapse).dp.roundToPx() },
                // expanded below back row; collapsed lifted beside it
                y = with(density) { (statusTop + (64f - 46f * collapse).dp).roundToPx() },
            )
        },
    )
    Row(
        modifier = Modifier
            .align(androidx.compose.ui.Alignment.TopEnd)
            .padding(top = statusTop + 12.dp, end = 12.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        content = actions,
    )
}
