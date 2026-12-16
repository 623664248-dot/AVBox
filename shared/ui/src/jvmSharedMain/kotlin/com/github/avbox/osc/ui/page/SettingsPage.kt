package com.github.avbox.osc.ui.page

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.AVBoxBottomSheet
import com.github.avbox.osc.ui.components.AVBoxOptionMenu
import com.github.avbox.osc.ui.components.AppTopBarScaffold
import com.github.avbox.osc.ui.components.HoistedBasicTextField
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Stable
data class SettingsPageUi(
    val versionName: String = "",
    val cacheSizeText: String = "",
    val defaultLoadLive: Boolean = false,
    val historyLimitLabel: String = "",
    val historyLimitOptions: List<String> = emptyList(),
    val historyNumIndex: Int = 0,
    val dohOptions: List<String> = emptyList(),
    val dohIndex: Int = 0,
    /** User-picked top-card image, already decoded by the host; null = default app icon. */
    val customImage: ImageBitmap? = null,
    /** False on hosts without an image picker (desktop): top card is display-only. */
    val customImageEditable: Boolean = false,
)

@Immutable
data class SettingsPageActions(
    val openConfig: (ConfigMode) -> Unit,
    val openTheme: () -> Unit,
    val openPlaySettings: () -> Unit,
    val openPreference: () -> Unit,
    val openLogs: (() -> Unit)? = null,
    val openGithub: () -> Unit,
    val setDefaultLoadLive: (Boolean) -> Unit,
    val setHistoryLimit: (Int) -> Unit,
    val setDohIndex: (Int) -> Unit,
    val clearCache: (onCleared: () -> Unit) -> Unit,
    /**
     * Opens the platform image picker. The host keeps the picked bytes as
     * pending and reports a decoded preview (null = cancelled / failed);
     * nothing is persisted until [applyCustomImage] confirms it.
     */
    val pickCustomImage: (onPicked: (ImageBitmap?) -> Unit) -> Unit = {},
    /**
     * Confirm of the custom-image dialog: [reset] deletes the saved image,
     * [picked] persists the pending pick; both false keeps the current one.
     */
    val applyCustomImage: (picked: Boolean, reset: Boolean) -> Unit = { _, _ -> },
)

private enum class SettingTrailing { Arrow, UpDown, None }

private class SettingItem(
    val title: String,
    val iconRes: DrawableResource,
    val iconTint: Color,
    val keywords: String = "",
    val valueText: String? = null,
    val trailing: SettingTrailing = SettingTrailing.Arrow,
    val options: List<String>? = null,
    val selectedIndex: Int = 0,
    val onSelect: ((Int) -> Unit)? = null,
    val onClick: () -> Unit,
) {
    fun matches(query: String): Boolean =
        query.isEmpty() ||
            title.contains(query, ignoreCase = true) ||
            keywords.contains(query, ignoreCase = true)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsPage(
    ui: SettingsPageUi,
    actions: SettingsPageActions,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showLive: Boolean = true,
) {
    val navStart = contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val navBottom = contentPadding.calculateBottomPadding()
    val openLogs = actions.openLogs
    var aboutSheet by remember { mutableStateOf(false) }
    var customImageSheet by remember { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val cacheClearedText = stringResource(Res.string.toast_cache_cleared)

    val groups: List<List<SettingItem>> = listOf(
        buildList {
            add(
                SettingItem(
                    title = stringResource(Res.string.common_vod),
                    iconRes = Res.drawable.ic_config_vod,
                    iconTint = Color(0xFF2F7CF6),
                    onClick = { actions.openConfig(ConfigMode.Vod) },
                ),
            )
            if (showLive) {
                add(
                    SettingItem(
                        title = stringResource(Res.string.common_live),
                        iconRes = Res.drawable.ic_config_live,
                        iconTint = Color(0xFF35B558),
                        onClick = { actions.openConfig(ConfigMode.Live) },
                    ),
                )
            }
            add(
                SettingItem(
                    title = stringResource(Res.string.common_tmdb),
                    iconRes = Res.drawable.ic_config_tmdb,
                    iconTint = Color(0xFFF08A24),
                    keywords = "海报",
                    onClick = { actions.openConfig(ConfigMode.Tmdb) },
                ),
            )
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_appearance),
                    iconRes = Res.drawable.ic_settings_theme,
                    iconTint = Color(0xFFF5B921),
                    keywords = stringResource(Res.string.settings_theme),
                    onClick = actions.openTheme,
                ),
            )
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_play),
                    iconRes = Res.drawable.ic_settings_play,
                    iconTint = Color(0xFF4A90E2),
                    onClick = actions.openPlaySettings,
                ),
            )
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_preference_title),
                    iconRes = Res.drawable.ic_settings_preference,
                    iconTint = Color(0xFF2F7CF6),
                    onClick = actions.openPreference,
                ),
            )
            if (openLogs != null) {
                add(
                    SettingItem(
                        title = stringResource(Res.string.settings_logs_title),
                        iconRes = Res.drawable.ic_tab_log,
                        iconTint = Color(0xFF8A94A6),
                        onClick = openLogs,
                    ),
                )
            }
        },
        buildList {
            if (showLive) {
                add(
                    SettingItem(
                        title = stringResource(Res.string.settings_default_page),
                        iconRes = Res.drawable.ic_settings_start,
                        iconTint = Color(0xFF2F7CF6),
                        valueText = stringResource(
                            if (ui.defaultLoadLive) Res.string.common_live else Res.string.common_vod,
                        ),
                        trailing = SettingTrailing.UpDown,
                        options = listOf(
                            stringResource(Res.string.common_vod),
                            stringResource(Res.string.common_live),
                        ),
                        selectedIndex = if (ui.defaultLoadLive) 1 else 0,
                        onSelect = { idx -> actions.setDefaultLoadLive(idx == 1) },
                        onClick = {},
                    ),
                )
            }
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_history_limit),
                    iconRes = Res.drawable.ic_settings_history,
                    iconTint = Color(0xFFF08A24),
                    valueText = ui.historyLimitLabel,
                    options = ui.historyLimitOptions,
                    selectedIndex = ui.historyNumIndex,
                    onSelect = actions.setHistoryLimit,
                    onClick = {},
                ),
            )
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_clear_cache),
                    iconRes = Res.drawable.ic_delete,
                    iconTint = Color(0xFFE5484D),
                    valueText = ui.cacheSizeText,
                    trailing = SettingTrailing.None,
                    onClick = { showClearCacheDialog = true },
                ),
            )
            add(
                SettingItem(
                    title = stringResource(Res.string.settings_doh_subtitle),
                    iconRes = Res.drawable.ic_settings_doh,
                    iconTint = Color(0xFF1FA8A0),
                    keywords = "DOH DNS",
                    valueText = ui.dohOptions.getOrNull(ui.dohIndex)
                        ?: stringResource(Res.string.common_off),
                    options = ui.dohOptions,
                    selectedIndex = ui.dohIndex,
                    onSelect = actions.setDohIndex,
                    onClick = {},
                ),
            )
        },
        listOf(
            SettingItem(
                title = stringResource(Res.string.settings_about),
                iconRes = Res.drawable.ic_settings_about,
                iconTint = Color(0xFF8A94A6),
                keywords = stringResource(Res.string.settings_about_version, ui.versionName),
                onClick = { aboutSheet = true },
            ),
            SettingItem(
                title = stringResource(Res.string.settings_github),
                iconRes = Res.drawable.ic_settings_github,
                iconTint = Color(0xFF5B6B82),
                keywords = "GitHub",
                onClick = actions.openGithub,
            ),
        ),
    )
    val trimmedQuery = query.trim()

    // No scaffold top bar: the big title lives inside the list so it
    // scrolls under the sticky search capsule (like the official page)
    // instead of overlaying it from the TopAppBar layer.
    AppTopBarScaffold(
        topBarStartInset = navStart,
        collapseEnabled = false,
        showTopBar = false,
        topScrimEnabled = false,
        titleContent = {},
    ) { _, _ ->
        val density = LocalDensity.current
        val statusTop = with(density) {
            statusBarInsetsIgnoringVisibility().getTop(density).toDp()
        }
        val listState = rememberLazyListState()
        val searchStuck by remember {
            derivedStateOf { listState.canScrollBackward }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp + navBottom),
        ) {
            item(key = "title") {
                // Fixed 56dp slot overlapping the sticky band's top
                // inset: at rest the glyphs sit at statusTop + 12dp and
                // the capsule (sticky top padding statusTop + 8dp) lands
                // 12dp below them. The title is positioned with offset,
                // NOT padding: padding inside the 56dp slot would leave
                // only 56dp - (statusTop + 12dp) of measured height and
                // clip the 32sp glyphs to a sliver (music.29 bug).
                // Offset does not shrink the measured height, so the
                // glyphs draw past the slot over the sticky band, which
                // is transparent at rest and turns opaque once scrolling
                // starts, covering the title as it passes under.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(start = 16.dp + navStart, end = 16.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.tab_settings),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.offset(y = statusTop + 12.dp),
                    )
                }
            }
            stickyHeader(key = "search") {
                // Stuck band ends flush at the capsule's bottom edge
                // (no shadow, no bottom padding band): cards slide
                // directly under the capsule like the official page,
                // with no shadow line or hard-cut gap. Background is
                // the opaque page color once scrolling so the title
                // and content underneath never show through; at rest
                // it stays transparent for the title glyphs. Capsule
                // side margins (16dp + navStart) match the group cards.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (searchStuck) {
                                MaterialTheme.colorScheme.surfaceContainer
                            } else {
                                Color.Transparent
                            },
                        )
                        .padding(start = 16.dp + navStart, end = 16.dp)
                        .padding(top = statusTop + 8.dp),
                ) {
                    SettingsSearchCapsule(query = query, onQueryChange = { query = it })
                }
            }
            item(key = "search-gap") {
                // Rest spacing capsule -> top card (was 8dp band bottom
                // padding + 8dp gap; now all in the scrolling gap so
                // the stuck band leaves no empty strip under it).
                Spacer(Modifier.height(16.dp))
            }
            item(key = "top-card") {
                Box(modifier = Modifier.padding(start = 16.dp + navStart, end = 16.dp)) {
                    SettingsTopCard(
                        ui = ui,
                        onClick = if (ui.customImageEditable) {
                            { customImageSheet = true }
                        } else {
                            null
                        },
                    )
                }
            }
            groups.forEachIndexed { index, group ->
                val visible = group.filter { it.matches(trimmedQuery) }
                if (visible.isNotEmpty()) {
                    item(key = "group-gap-$index") {
                        Spacer(Modifier.height(16.dp))
                    }
                    item(key = "group-$index") {
                        Box(
                            modifier = Modifier.padding(start = 16.dp + navStart, end = 16.dp),
                        ) {
                            SettingsGroupCard(items = visible)
                        }
                    }
                }
            }
        }
    }

    if (showClearCacheDialog) {
        val dismissThen = LocalSheetDismissThen.current
        AVBoxAlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(stringResource(Res.string.settings_clear_cache)) },
            text = { Text(stringResource(Res.string.settings_clear_cache_confirm_text)) },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearCacheDialog = false
                    dismissThen {
                        actions.clearCache {
                            PlatformToast.show(cacheClearedText, true)
                        }
                    }
                }) {
                    Text(stringResource(Res.string.common_confirm))
                }
            },
        )
    }

    if (aboutSheet) {
        AboutSheet(versionName = ui.versionName, onDismiss = { aboutSheet = false })
    }

    if (customImageSheet) {
        CustomImageSheet(
            current = ui.customImage,
            actions = actions,
            onDismiss = { customImageSheet = false },
        )
    }
}

@Composable
private fun SettingsSearchCapsule(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.cardContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            HoistedBasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorator = TextFieldDecorator { inner ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.settings_search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(Res.string.common_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onQueryChange("") }
                        .padding(6.dp)
                        .size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsTopCard(ui: SettingsPageUi, onClick: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.cardContainer,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val custom = ui.customImage
            if (custom != null) {
                Image(
                    bitmap = custom,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            } else {
                Image(
                    painter = painterResource(Res.drawable.app_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.settings_app_name),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (ui.versionName.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.settings_version_label, ui.versionName),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (onClick != null) {
                ChevronRightIcon()
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(items: List<SettingItem>) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.cardContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp)
                            .height(1.dp)
                            .background(
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            ),
                    )
                }
                SettingsGroupRow(item)
            }
        }
    }
}

@Composable
private fun SettingsGroupRow(item: SettingItem) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable {
                    if (item.options != null) expanded = true else item.onClick()
                }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                tint = item.iconTint,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = item.title,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (item.valueText != null) {
                Text(
                    text = item.valueText,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(6.dp))
            }
            when (item.trailing) {
                SettingTrailing.Arrow -> ChevronRightIcon()
                SettingTrailing.UpDown -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                SettingTrailing.None -> Unit
            }
        }
        val options = item.options
        if (options != null) {
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                AVBoxOptionMenu(
                    expanded = expanded,
                    options = options,
                    selectedIndex = item.selectedIndex,
                    onSelect = { index ->
                        expanded = false
                        item.onSelect?.invoke(index)
                    },
                    onDismissRequest = { expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ChevronRightIcon() {
    Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun CustomImageSheet(
    current: ImageBitmap?,
    actions: SettingsPageActions,
    onDismiss: () -> Unit,
) {
    var preview by remember { mutableStateOf(current) }
    var picked by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }

    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        isScrollable = false,
        maxHeightFraction = 0.6f,
        floating = true,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        val dismiss = LocalSheetDismiss.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.cardContainer,
                    modifier = Modifier.clickable { dismiss() },
                ) {
                    Text(
                        text = stringResource(Res.string.common_cancel),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                Text(
                    text = stringResource(Res.string.settings_custom_image),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.cardContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            actions.pickCustomImage { bitmap ->
                                if (bitmap != null) {
                                    preview = bitmap
                                    picked = true
                                    reset = false
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_file_choose),
                            contentDescription = stringResource(Res.string.settings_custom_image),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.cardContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
            ) {
                val image = preview
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_file_choose),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = stringResource(Res.string.settings_custom_image_hint),
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.cardContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable {
                            preview = null
                            picked = false
                            reset = true
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.settings_custom_image_reset),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF2F7CF6),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable {
                            actions.applyCustomImage(picked, reset)
                            dismiss()
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.common_confirm),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSheet(versionName: String, onDismiss: () -> Unit) {
    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.settings_about),
        modifier = Modifier.fillMaxHeight(AboutSheetHeightFraction),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            if (versionName.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.settings_about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(Res.string.settings_about_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private const val AboutSheetHeightFraction = 0.6f

@Composable
fun TextEditDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    AVBoxAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.dialog_api_url_hint)) },
            )
        },
        confirmButton = {
            val dismissThen = LocalSheetDismissThen.current
            TextButton(onClick = { dismissThen { onConfirm(text.trim()) } }) {
                Text(stringResource(Res.string.common_confirm))
            }
        },
    )
}
