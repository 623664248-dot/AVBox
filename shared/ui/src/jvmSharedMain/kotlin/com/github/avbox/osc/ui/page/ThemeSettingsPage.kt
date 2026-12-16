package com.github.avbox.osc.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.AppTopBarScaffold
import com.github.avbox.osc.ui.components.CollapsingTitleOverlay
import com.github.avbox.osc.ui.components.PhoneMockupPreview
import com.github.avbox.osc.ui.components.SettingsCard
import com.github.avbox.osc.ui.components.SettingsCardPosition
import com.github.avbox.osc.ui.components.SettingsGroup
import com.github.avbox.osc.ui.components.SettingsSwitch
import com.github.avbox.osc.ui.components.ThemeColorPickerSheet
import com.github.avbox.osc.ui.components.collapsingHeaderSpacerHeight
import com.github.avbox.osc.ui.components.rememberCollapseFraction
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.theme.BlueSeedArgb
import com.github.avbox.osc.ui.theme.PaletteStyles
import com.github.avbox.osc.ui.theme.PresetSeeds
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

private const val DisabledAlpha = 0.45f

private const val StyleExtraTexture = "texture"

private val ColorSpecs = listOf("SPEC_2026", "SPEC_2021")

@Composable
fun ThemeSettingsScreen(
    theme: ThemeConfig,
    themeActions: ThemeSettingsActions,
    onNavigateBack: () -> Unit,
) {
    val isCustom = theme.source == ThemeSource.CUSTOM
    var seedPickerOpen by remember { mutableStateOf(false) }
    // 色彩规范 / 质感风格：引擎暂不支持，仅保存选择（见阶段记录）
    var colorSpec by remember { mutableStateOf(KV.get(KVKeys.THEME_COLOR_SPEC, "SPEC_2026")) }
    var styleExtra by remember { mutableStateOf(KV.get(KVKeys.THEME_STYLE_EXTRA, "")) }

    val listState = rememberScrollState()
    val collapse = rememberCollapseFraction(listState)
    AppTopBarScaffold(
        collapseEnabled = false,
        showTopBar = false,
        topScrimEnabled = false,
        titleContent = {},
    ) { _, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(listState)
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(collapsingHeaderSpacerHeight() - 16.dp))

            SettingsCard(SettingsCardPosition.SINGLE, shape = RoundedCornerShape(28.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PhoneMockupPreview()
                }
            }

            SettingsGroup(title = stringResource(Res.string.theme_dynamic_group)) {
                SettingsCard(SettingsCardPosition.SINGLE, shape = RoundedCornerShape(28.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.theme_monet),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.theme_monet_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        SettingsSwitch(
                            checked = !isCustom,
                            onCheckedChange = { checked ->
                                themeActions.setSource(
                                    if (checked) ThemeSource.SYSTEM else ThemeSource.CUSTOM
                                )
                            },
                        )
                    }
                }
            }

            SettingsGroup(title = stringResource(Res.string.theme_mode)) {
                SettingsCard(SettingsCardPosition.SINGLE, shape = RoundedCornerShape(28.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val modes = listOf(
                            ThemeMode.FOLLOW_SYSTEM to Res.string.theme_mode_auto,
                            ThemeMode.LIGHT to Res.string.theme_mode_light,
                            ThemeMode.DARK to Res.string.theme_mode_dark,
                        )
                        modes.forEachIndexed { index, (mode, labelRes) ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 20.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                            val selected = theme.mode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { themeActions.setMode(mode) }
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                RadioButton(
                                    selected = selected,
                                    onClick = { themeActions.setMode(mode) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary,
                                        unselectedColor = MaterialTheme.colorScheme.outline,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            SettingsGroup(title = stringResource(Res.string.theme_color)) {
                SettingsCard(SettingsCardPosition.SINGLE, shape = RoundedCornerShape(28.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val circles: List<@Composable () -> Unit> = buildList {
                            add {
                                RainbowCircle(
                                    selected = !isCustom,
                                    onClick = { themeActions.setSource(ThemeSource.SYSTEM) },
                                )
                            }
                            PresetSeeds.forEach { (_, argb) ->
                                add {
                                    SeedCircle(
                                        argb = argb,
                                        selected = isCustom && theme.seedArgb == argb,
                                        onClick = {
                                            themeActions.setSeed(argb)
                                            themeActions.setSource(ThemeSource.CUSTOM)
                                        },
                                    )
                                }
                            }
                            add {
                                ActionCircle(
                                    selected = isCustom &&
                                        PresetSeeds.none { it.second == theme.seedArgb },
                                    onClick = { seedPickerOpen = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            add {
                                ActionCircle(
                                    selected = false,
                                    onClick = {
                                        themeActions.setSeed(BlueSeedArgb)
                                        themeActions.setSource(ThemeSource.CUSTOM)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        circles.chunked(6).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                rowItems.forEach { it() }
                                repeat(6 - rowItems.size) {
                                    Spacer(Modifier.size(44.dp))
                                }
                            }
                        }
                    }
                }
            }

            SettingsGroup(title = null) {
                SettingsCard(SettingsCardPosition.FIRST, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 6.dp, bottomStart = 6.dp)) {
                    val styleLabels = PaletteStyles.map { stringResource(it.second) } +
                        stringResource(Res.string.theme_style_texture)
                    val styleIndex = if (styleExtra == StyleExtraTexture) {
                        styleLabels.lastIndex
                    } else {
                        PaletteStyles.indexOfFirst { it.first == theme.style }.coerceAtLeast(0)
                    }
                    ValueMenuRow(
                        title = stringResource(Res.string.theme_palette_style),
                        subtitle = stringResource(Res.string.theme_custom_only_hint),
                        value = styleLabels[styleIndex],
                        options = styleLabels,
                        selectedIndex = styleIndex,
                        enabled = isCustom,
                        onSelect = { index ->
                            if (index == styleLabels.lastIndex) {
                                styleExtra = StyleExtraTexture
                                KV.put(KVKeys.THEME_STYLE_EXTRA, StyleExtraTexture)
                            } else {
                                styleExtra = ""
                                KV.put(KVKeys.THEME_STYLE_EXTRA, "")
                                themeActions.setStyle(PaletteStyles[index].first)
                            }
                        },
                    )
                }
                SettingsCard(SettingsCardPosition.LAST, shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomEnd = 28.dp, bottomStart = 28.dp)) {
                    ValueMenuRow(
                        title = stringResource(Res.string.theme_color_spec),
                        subtitle = stringResource(Res.string.theme_custom_only_hint),
                        value = colorSpec,
                        options = ColorSpecs,
                        selectedIndex = ColorSpecs.indexOf(colorSpec).coerceAtLeast(0),
                        enabled = isCustom,
                        onSelect = { index ->
                            colorSpec = ColorSpecs[index]
                            KV.put(KVKeys.THEME_COLOR_SPEC, colorSpec)
                        },
                    )
                }
            }

            Spacer(Modifier.height(36.dp))
        }
        CollapsingTitleOverlay(
            title = stringResource(Res.string.settings_appearance),
            onNavigateBack = onNavigateBack,
            collapse = collapse,
        )
    }

    if (seedPickerOpen) {
        ThemeColorPickerSheet(
            title = stringResource(Res.string.theme_custom_color),
            initialColor = theme.seedArgb,
            onConfirm = { argb ->
                themeActions.setSeed(argb)
                themeActions.setSource(ThemeSource.CUSTOM)
            },
            onDismiss = { seedPickerOpen = false },
        )
    }
}

@Composable
private fun CircleRing(selected: Boolean, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier
                }
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SeedCircle(argb: Int, selected: Boolean, onClick: () -> Unit) {
    CircleRing(selected) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color(argb))
                .clickable(onClick = onClick),
        )
    }
}

@Composable
private fun RainbowCircle(selected: Boolean, onClick: () -> Unit) {
    CircleRing(selected) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFD02020), Color(0xFFE07A00), Color(0xFFB08000),
                            Color(0xFF208040), Color(0xFF008080), Color(0xFF1B6EF3),
                            Color(0xFF6750A4), Color(0xFFB04080), Color(0xFFD02020),
                        )
                    )
                )
                .clickable(onClick = onClick),
        )
    }
}

@Composable
private fun ActionCircle(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    CircleRing(selected) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

@Composable
private fun ValueMenuRow(
    title: String,
    subtitle: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.then(if (enabled) Modifier else Modifier.alpha(DisabledAlpha))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.Filled.UnfoldMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
            ) {
                options.forEachIndexed { index, option ->
                    val selected = index == selectedIndex
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(index)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                }
                            ),
                    )
                }
            }
        }
    }
}
