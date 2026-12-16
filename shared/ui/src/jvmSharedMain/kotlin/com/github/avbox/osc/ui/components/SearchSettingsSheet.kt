package com.github.avbox.osc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

// 原版「首页和搜索」弹窗配色（浅色）：浅灰蓝底、白卡片、蓝色勾选/链接。
private val SheetBgLight = Color(0xFFEEF1F6)
private val CardLight = Color(0xFFFFFFFF)
private val AccentBlue = Color(0xFF2F62E8)
private val AccentBlueDark = Color(0xFF7FA8FF)
private val SegmentBarLight = Color(0xFFE3E7EF)

private val CapsuleShape = RoundedCornerShape(percent = 50)
private val CardShape = RoundedCornerShape(24.dp)

@Composable
fun SearchSettingsSheet(
    sources: List<SourceBean>,
    selected: Set<String>,
    onApplySelection: (Set<String>) -> Unit,
    exactMatch: Boolean,
    onExactMatchChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    showPosterStyle: Boolean = true,
    homeLayout: HomeLayout = HomeLayout.Horizontal,
    onHomeLayoutChange: (HomeLayout) -> Unit = {},
) {
    val allKeys = remember(sources) { sources.map { it.key.orEmpty() }.toSet() }

    // 草稿态：弹窗内只改 draft，点「确定」才落盘；
    // 点「取消」、点遮罩、下滑关闭都不保存（可回滚）。
    var draftSelected by remember { mutableStateOf(selected) }
    var draftExactMatch by remember { mutableStateOf(exactMatch) }
    var draftHomeLayout by remember { mutableStateOf(homeLayout) }

    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val sheetBg = if (dark) scheme.surfaceContainer else SheetBgLight
    val cardColor = if (dark) scheme.surfaceBright else CardLight
    val accent = if (dark) AccentBlueDark else AccentBlue

    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        title = null,
        containerColor = sheetBg,
        // 原版结构：上半固定，只有站点圆角卡片内部滚动，关掉弹窗整体滚动。
        isScrollable = false,
        maxHeightFraction = 0.85f,
        modifier = modifier.fillMaxHeight(0.85f),
        headerContent = {
            // 标题行固定不滚：左取消/右确定为白底胶囊黑字，中标题粗体居中。
            val dismissAnimated = LocalSheetDismiss.current
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                HeaderCapsule(
                    text = stringResource(Res.string.common_cancel),
                    cardColor = cardColor,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) { dismissAnimated() }
                Text(
                    text = stringResource(Res.string.search_home_and_search),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
                HeaderCapsule(
                    text = stringResource(Res.string.common_confirm),
                    cardColor = cardColor,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    onApplySelection(draftSelected)
                    onExactMatchChange(draftExactMatch)
                    if (showPosterStyle) onHomeLayoutChange(draftHomeLayout)
                    dismissAnimated()
                }
            }
        },
    ) {
        // 固定分区：海报样式/精准搜索/搜索站点标题行固定不动，
        // 只有下方圆角白卡片窗口内部的站点列表上下滚动（原版结构）。
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 16.dp)) {
            if (showPosterStyle) {
                // 「海报样式」灰字小标题 + 灰底分段条，选中白底胶囊。
                Text(
                    text = stringResource(Res.string.search_home_poster),
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
                // 与精准搜索卡片同宽、同高（40dp）、同全圆角胶囊形。
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(40.dp)
                        .background(
                            color = if (dark) scheme.surfaceContainerHighest else SegmentBarLight,
                            shape = CapsuleShape,
                        )
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PosterSegment(
                        label = stringResource(Res.string.search_layout_horizontal),
                        selected = draftHomeLayout == HomeLayout.Horizontal,
                        cardColor = cardColor,
                        modifier = Modifier.weight(1f),
                    ) { draftHomeLayout = HomeLayout.Horizontal }
                    PosterSegment(
                        label = stringResource(Res.string.search_layout_vertical),
                        selected = draftHomeLayout == HomeLayout.Vertical,
                        cardColor = cardColor,
                        modifier = Modifier.weight(1f),
                    ) { draftHomeLayout = HomeLayout.Vertical }
                }
            }

            // 精准搜索：白胶囊行 + 标准开关（关闭灰），与分段条同宽同高同圆角。
            Surface(
                onClick = { draftExactMatch = !draftExactMatch },
                shape = CapsuleShape,
                color = cardColor,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.search_exact),
                        fontSize = 16.sp,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = draftExactMatch,
                        onCheckedChange = { draftExactMatch = it },
                        modifier = Modifier.scale(0.85f),
                    )
                }
            }

            Text(
                text = stringResource(Res.string.search_sites),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.padding(top = 22.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        Res.string.search_sites_selected_hint,
                        draftSelected.size,
                        allKeys.size,
                    ),
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.common_select_all),
                    fontSize = 14.sp,
                    color = accent,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { draftSelected = allKeys }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Text(
                    text = stringResource(Res.string.common_invert_selection),
                    fontSize = 14.sp,
                    color = accent,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { draftSelected = allKeys - draftSelected }
                        .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                )
            }

            // 站点圆角白卡片窗口：占满剩余高度（与原版一致，站点少时卡片内留白），
            // 列表在卡片内部独立滚动，圆角裁切滚动内容。
            Surface(
                shape = CardShape,
                color = cardColor,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp, bottom = 16.dp),
            ) {
                if (sources.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.search_sites_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                    ) {
                        items(sources) { bean ->
                            val key = bean.key.orEmpty()
                            val checked = key in draftSelected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clickable {
                                        draftSelected =
                                            if (checked) draftSelected - key else draftSelected + key
                                    }
                                    .padding(start = 20.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = bean.name?.takeIf { it.isNotEmpty() } ?: key,
                                    fontSize = 15.sp,
                                    color = scheme.onSurface,
                                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                                )
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        draftSelected =
                                            if (checked) draftSelected - key else draftSelected + key
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AccentBlue,
                                        checkmarkColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 标题行白底胶囊按钮（取消/确定，黑字）。 */
@Composable
private fun HeaderCapsule(
    text: String,
    cardColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CapsuleShape,
        color = cardColor,
        modifier = modifier,
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

/** 海报样式分段项：选中白底胶囊深字，未选中透明（透灰底）深字。 */
@Composable
private fun PosterSegment(
    label: String,
    selected: Boolean,
    cardColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CapsuleShape,
        color = if (selected) cardColor else Color.Transparent,
        // 填满分段条高度（48dp 减上下各 4dp 内边距 = 40dp），文字居中。
        modifier = modifier.fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
