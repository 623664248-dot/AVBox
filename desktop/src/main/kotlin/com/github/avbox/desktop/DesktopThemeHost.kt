package com.github.avbox.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.github.avbox.osc.data.settings.GlassSettingsSnapshot
import com.github.avbox.osc.data.settings.GlassSettingsStore
import com.github.avbox.osc.data.settings.ThemeSettingsSnapshot
import com.github.avbox.osc.data.settings.ThemeSettingsStore
import com.github.avbox.osc.ui.page.ThemeSettingsScreen
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.theme.AVBoxTheme
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.ui.theme.paletteStyleByName

@Composable
internal fun DesktopThemeHost(content: @Composable () -> Unit) {
    val theme by ThemeSettingsStore.state.collectAsState()
    val glass by GlassSettingsStore.state.collectAsState()
    AVBoxTheme(
        config = theme.toThemeConfig(),
        glassConfig = glass.toLiquidGlassConfig(),
        content = content,
    )
}

@Composable
internal fun DesktopThemeSettingsPage(onNavigateBack: () -> Unit) {
    val theme by ThemeSettingsStore.state.collectAsState()
    val themeActions = remember { desktopThemeSettingsActions() }
    ThemeSettingsScreen(
        theme = theme.toThemeConfig(),
        themeActions = themeActions,
        onNavigateBack = onNavigateBack,
    )
}

internal fun ThemeSettingsSnapshot.toThemeConfig(): ThemeConfig = ThemeConfig(
    source = source,
    mode = mode,
    seedArgb = seedArgb,
    style = paletteStyleByName(styleName),
    pureBlack = pureBlack,
)

internal fun GlassSettingsSnapshot.toLiquidGlassConfig(): LiquidGlassConfig = LiquidGlassConfig(
    navbarEnabled = navbarEnabled,
    controlsEnabled = controlsEnabled,
    blurDp = blurDp,
    distortionDp = distortionDp,
    translucency = translucency,
    dispersion = dispersion,
)

private fun desktopThemeSettingsActions(): ThemeSettingsActions = ThemeSettingsActions(
    setSource = ThemeSettingsStore::setSource,
    setMode = ThemeSettingsStore::setMode,
    setSeed = ThemeSettingsStore::setSeed,
    setStyle = { ThemeSettingsStore.setStyle(it.name) },
    setPureBlack = ThemeSettingsStore::setPureBlack,
)
