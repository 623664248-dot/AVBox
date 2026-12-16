package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.boot.AppBootstrap
import android.app.Activity
import android.content.Intent
import android.os.Build
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.ui.LivePlayActivity
import com.github.avbox.osc.ui.PageRoute
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.LocalTopBarGlassPauseRecording
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.LocalSheetHost
import com.github.avbox.osc.ui.components.LocalOverlayBlurSuppression
import com.github.avbox.osc.ui.components.OverlayBlurBox
import com.github.avbox.osc.ui.components.OverlayBlurSuppressionState
import com.github.avbox.osc.ui.components.SheetHost
import com.github.avbox.osc.ui.components.SheetHostState
import com.github.avbox.osc.ui.currentWindowWidthClass
import com.github.avbox.osc.ui.navbar.FloatingNavBar
import com.github.avbox.osc.ui.navbar.GlassTabItem
import com.github.avbox.osc.ui.navbar.NavAxis
import com.github.avbox.osc.ui.navbar.NavMetrics
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.github.avbox.osc.ui.theme.LocalGlassConfig
import com.github.avbox.osc.ui.theme.isSystemDarkTheme
import com.github.avbox.osc.util.ActivityStack
import com.github.avbox.osc.util.BootGuard
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class AppTab(val labelRes: StringResource, val icon: DrawableResource) {
    HOME(Res.string.tab_home, Res.drawable.ic_tab_home),
    RECORDS(Res.string.tab_records, Res.drawable.ic_tab_records),
    FOLLOWING(Res.string.tab_following, Res.drawable.ic_tab_following),
    MUSIC(Res.string.tab_music, Res.drawable.ic_tab_music),
    SETTINGS(Res.string.tab_settings, Res.drawable.ic_tab_mine),
}


/**
 * 官方 1.4.3 dock 右侧独立圆形搜索按钮：与左侧胶囊同一种玻璃材质
 * （drawBackdrop 参数与 FloatingNavBar 一致，仅形状换 CircleShape），打开现有搜索页。
 */
@Composable
private fun DockSearchButton(
    backdrop: Backdrop,
    config: LiquidGlassConfig,
    onClick: () -> Unit,
) {
    val isBlurEnabled = config.navbarEnabled
    val isLightTheme = !isSystemDarkTheme()
    // 与 FloatingNavBar 的 containerColor 同公式：玻璃开时 surfaceContainer 半透明
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (isBlurEnabled) 0.4f * config.containerAlphaScale else 1f
    )
    Box(
        modifier = Modifier
            .size(NavMetrics.SEARCH_BUTTON_DP.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    if (isBlurEnabled) {
                        colorControls(
                            brightness = config.contentBrightness,
                            contrast = config.contentContrast,
                            saturation = config.contentSaturation,
                        )
                        blur(config.blurDp.dp.toPx())
                        lens(
                            config.distortionDp.dp.toPx(),
                            config.distortionDp.dp.toPx(),
                            chromaticAberration = config.dispersion,
                        )
                    }
                },
                highlight = {
                    Highlight.Default.copy(alpha = if (isBlurEnabled) 1f else 0f)
                },
                shadow = {
                    Shadow.Default.copy(
                        color = Color.Black.copy(if (isLightTheme) 0.1f else 0.2f)
                    )
                },
                onDrawSurface = { drawRect(containerColor) }
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = stringResource(Res.string.common_search),
            // 与胶囊未选中图标同色
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            // 放大镜约占圆钮直径 40%，与官方比例接近
            modifier = Modifier.size((NavMetrics.SEARCH_BUTTON_DP * 0.4f).dp),
        )
    }
}

@Composable
fun MainScreen() {
    LaunchedEffect(Unit) { AppBootstrap.start() }
    val boot by AppBootstrap.state.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        MainContent()
        if (boot is AppBootstrap.Boot.Error) {
            BootErrorDialog((boot as AppBootstrap.Boot.Error).msg)
        }
    }
}

@Composable
private fun BootErrorDialog(msg: String) {
    AVBoxAlertDialog(
        onDismissRequest = {},
        dismissible = false,
        title = { Text(stringResource(Res.string.config_load_failed)) },
        text = { Text(msg) },
        confirmButton = {
            val dismissThen = LocalSheetDismissThen.current
            TextButton(onClick = { dismissThen { AppBootstrap.retry() } }) {
                Text(stringResource(Res.string.common_retry))
            }
        },
        dismissButton = {
            val dismissThen = LocalSheetDismissThen.current
            TextButton(onClick = { dismissThen { AppBootstrap.continueOffline() } }) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@Composable
private fun MainContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { AppTab.entries.size })
    val homeViewModel: HomeViewModel = viewModel()

    LaunchedEffect(Unit) {
        if (homeViewModel.defaultLiveLaunched) return@LaunchedEffect
        AppBootstrap.state.collect { boot ->
            if (boot is AppBootstrap.Boot.Ready && !homeViewModel.defaultLiveLaunched) {
                homeViewModel.markDefaultLiveLaunched()
                val disabled = BootGuard.takeSafeDisabledNotice()
                if (disabled.isNotEmpty()) {
                    PlatformToast.show(context.getString(R.string.toast_source_auto_disabled), true)
                }
                if (homeViewModel.uiSettings.value.defaultLoadLive) {
                    context.startActivity(Intent(context, LivePlayActivity::class.java))
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        withFrameNanos { }
        withFrameNanos { }
        pagerState.scrollBy(1f)
        pagerState.scrollBy(-1f)
    }

    PlatformBackHandler {
        if (homeViewModel.onBackPressedOnce()) {
            ActivityStack.getInstance().finishAllActivity()
            ControlManager.get().stopServer()
            (context as? Activity)?.finishAffinity()
        } else {
            PlatformToast.show(context.getString(R.string.toast_press_again_to_exit))
        }
    }

    val sheetHost = remember { SheetHostState() }
    val overlayBlurSuppression = remember { OverlayBlurSuppressionState() }
    val uiSettings by homeViewModel.uiSettings.collectAsStateWithLifecycle()
    val navAnimationEnabled = !uiSettings.navAnimationDisabled
    val navLiveHidden = uiSettings.navLiveHidden
    val homeLayout by homeViewModel.homeLayout.collectAsStateWithLifecycle()

    val selectTab: (Int) -> Unit = { index ->
        scope.launch {
            if (navAnimationEnabled) {
                pagerState.animateScrollToPage(index)
            } else {
                pagerState.scrollToPage(index)
            }
        }
    }
    val liquidGlassConfig = LocalGlassConfig.current
    val liquidGlassEnabled = liquidGlassConfig.navbarEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val liquidBackdropBgColor = MaterialTheme.colorScheme.surfaceContainer
    val liquidBackdropOnDraw: ContentDrawScope.() -> Unit =
        remember(liquidBackdropBgColor) {
            { drawRect(liquidBackdropBgColor); drawContent() }
        }
    val liquidBackdrop = rememberLayerBackdrop(onDraw = liquidBackdropOnDraw)
    val pauseGlassRecording: () -> Boolean = remember(pagerState, sheetHost) {
        { pagerState.isScrollInProgress || sheetHost.request != null }
    }
    val pauseTopBarRecording: () -> Boolean = remember(pagerState) {
        { pagerState.isScrollInProgress }
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val navAxis = NavMetrics.axisFor(currentWindowWidthClass())
    val railMode = navAxis == NavAxis.Vertical
    val surfaceNavVisible = !liquidGlassEnabled
    val navBarsPadding = WindowInsets.navigationBars.asPaddingValues()
    val navBandExtent = NavMetrics.BAND_EXTENT_DP.dp
    val liquidBackdropBounds: (Size) -> Rect? = remember(density, navBandExtent, navAxis) {
        { size ->
            val extentPx = with(density) { navBandExtent.toPx() }
            if (navAxis == NavAxis.Horizontal) {
                Rect(0f, size.height - extentPx, size.width, size.height)
            } else {
                Rect(0f, 0f, extentPx, size.height)
            }
        }
    }
    val navReserve = NavMetrics.reserveDp(liquidGlassEnabled, navAxis).dp
    val pageContentPadding: PaddingValues = when {
        railMode -> PaddingValues(
            start = navReserve + navBarsPadding.calculateStartPadding(layoutDirection),
            bottom = navBarsPadding.calculateBottomPadding(),
        )

        liquidGlassEnabled -> PaddingValues(
            bottom = navBarsPadding.calculateBottomPadding() + navReserve,
        )

        else -> PaddingValues(0.dp)
    }
    val tabLabels = AppTab.entries.map { stringResource(it.labelRes) }
    val glassTabs = remember(tabLabels) {
        AppTab.entries.mapIndexed { index, tab -> GlassTabItem(tab.icon, tabLabels[index]) }
    }
    val liveActionLabel = stringResource(Res.string.common_live)
    val liveActionItem = remember(liveActionLabel) { GlassTabItem(Res.drawable.ic_live_fab, liveActionLabel) }
    val openLive: () -> Unit = remember(context) {
        { context.startActivity(Intent(context, LivePlayActivity::class.java)) }
    }
    CompositionLocalProvider(
        LocalSheetHost provides sheetHost,
        LocalOverlayBlurSuppression provides overlayBlurSuppression,
        LocalTopBarGlassPauseRecording provides pauseTopBarRecording,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            OverlayBlurBox(panelCollapse = sheetHost.panelCollapse) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (surfaceNavVisible && !railMode) {
                            ShortNavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                AppTab.entries.forEachIndexed { index, tab ->
                                    if (!navLiveHidden && index == NavMetrics.actionSlotFor(AppTab.entries.size)) {
                                        ShortNavigationBarItem(
                                            selected = false,
                                            onClick = openLive,
                                            icon = {
                                                Icon(
                                                    painterResource(liveActionItem.iconRes),
                                                    contentDescription = null,
                                                )
                                            },
                                            label = { Text(liveActionItem.label, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        )
                                    }
                                    val selected = pagerState.targetPage == index
                                    ShortNavigationBarItem(
                                        selected = selected,
                                        onClick = { selectTab(index) },
                                        icon = {
                                            Icon(
                                                painterResource(tab.icon),
                                                contentDescription = stringResource(tab.labelRes),
                                                tint = if (selected) Color(0xFF4A90E2) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        label = {
                                            Text(
                                                stringResource(tab.labelRes),
                                                color = if (selected) Color(0xFF4A90E2) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (liquidGlassEnabled) {
                                    Modifier.layerBackdrop(liquidBackdrop, liquidBackdropBounds, pauseGlassRecording)
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = navAnimationEnabled,
                            beyondViewportPageCount = 3,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (liquidGlassEnabled) Modifier else Modifier.padding(innerPadding)),
                        ) { page ->
                            val pageLifecycleOwner = rememberLifecycleOwner(
                                maxLifecycle = if (page == pagerState.targetPage) {
                                    Lifecycle.State.RESUMED
                                } else {
                                    Lifecycle.State.STARTED
                                }
                            )
                            CompositionLocalProvider(LocalLifecycleOwner provides pageLifecycleOwner) {
                                when (AppTab.entries[page]) {
                                    AppTab.HOME -> HomePage(homeViewModel, pageContentPadding)
                                    AppTab.RECORDS -> RecordsPageHost(contentPadding = pageContentPadding)
                                    AppTab.FOLLOWING -> FollowingPageHost(contentPadding = pageContentPadding)
                                    AppTab.MUSIC -> MusicPage(contentPadding = pageContentPadding)
                                    AppTab.SETTINGS -> SettingsPageHost(contentPadding = pageContentPadding)
                                }
                            }
                        }
                    }
                }
                if (liquidGlassEnabled) {
                    val homeHorizontal = homeLayout == HomeLayout.Horizontal
                    if (navAxis == NavAxis.Horizontal && !homeHorizontal) {
                        val scrimColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(navBandExtent)
                                .align(Alignment.BottomCenter)
                                .background(Brush.verticalGradient(0f to Color.Transparent, 1f to scrimColor)),
                        )
                    }
                    if (navAxis == NavAxis.Horizontal) {
                        // 官方 1.4.3 dock：左侧胶囊按槽位自适应靠左，右侧独立搜索圆钮靠右
                        val slotCount = glassTabs.size + if (navLiveHidden) 0 else 1
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 12.dp)
                                .padding(bottom = NavMetrics.MARGIN_DP.dp),
                        ) {
                            // 胶囊宽按可用宽封顶：固定 284dp + 搜索钮 + 边距在窄屏（≤364dp）溢出重叠，
                            // 故取 min(理想宽, 可用宽 - 搜索钮 - 间距)，槽宽随之自适应、标签不截断
                            val capsuleWidth = minOf(
                                (NavMetrics.SLOT_MAIN_DP * slotCount + 8).dp,
                                maxWidth - NavMetrics.SEARCH_BUTTON_DP.dp - NavMetrics.SEARCH_GAP_DP.dp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                            FloatingNavBar(
                                modifier = Modifier.width(capsuleWidth),
                                backdrop = liquidBackdrop,
                                axis = navAxis,
                                selectedTabIndex = { pagerState.targetPage },
                                onTabSelected = selectTab,
                                tabs = glassTabs,
                                config = liquidGlassConfig,
                                interactive = { true },
                                actionItem = if (navLiveHidden) null else liveActionItem,
                                onActionClick = openLive,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            DockSearchButton(
                                backdrop = liquidBackdrop,
                                config = liquidGlassConfig,
                                onClick = { PageRoute.SEARCH.start(context) },
                            )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .windowInsetsPadding(WindowInsets.systemBars)
                                .padding(vertical = 16.dp)
                                .padding(start = NavMetrics.MARGIN_DP.dp),
                        ) {
                            FloatingNavBar(
                                backdrop = liquidBackdrop,
                                axis = navAxis,
                                selectedTabIndex = { pagerState.targetPage },
                                onTabSelected = selectTab,
                                tabs = glassTabs,
                                config = liquidGlassConfig,
                                interactive = { true },
                                actionItem = if (navLiveHidden) null else liveActionItem,
                                onActionClick = openLive,
                            )
                        }
                    }
                }
                if (surfaceNavVisible && railMode) {
                    NavigationRail(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.systemBars),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        AppTab.entries.forEachIndexed { index, tab ->
                            if (!navLiveHidden && index == NavMetrics.actionSlotFor(AppTab.entries.size)) {
                                NavigationRailItem(
                                    selected = false,
                                    onClick = openLive,
                                    icon = {
                                        Icon(
                                            painterResource(liveActionItem.iconRes),
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(liveActionItem.label) },
                                )
                            }
                            NavigationRailItem(
                                selected = pagerState.currentPage == index,
                                onClick = { selectTab(index) },
                                icon = {
                                    Icon(
                                        painterResource(tab.icon),
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                            )
                        }
                    }
                }
            }
            SheetHost(sheetHost)
        }
    }
}
