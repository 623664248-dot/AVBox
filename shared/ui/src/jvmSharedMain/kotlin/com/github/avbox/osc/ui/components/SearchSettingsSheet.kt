package com.github.avbox.osc.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// 原版「首页和搜索」弹窗配色（浅色）：浅灰蓝底、白卡片、深蓝选中。
private val SheetBgLight = Color(0xFFEEF1F6)
private val CardLight = Color(0xFFFFFFFF)
private val AccentBlue = Color(0xFF2F62E8)
private val AccentBlueDark = Color(0xFF7FA8FF)
private val SwitchTrackOffLight = Color(0xFFD9DEE7)
private val MarkerRingOffLight = Color(0xFFC4CAD6)

private val CapsuleShape = RoundedCornerShape(percent = 50)
private val ExactCardShape = RoundedCornerShape(24.dp)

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
        maxHeightFraction = 0.92f,
        modifier = modifier.fillMaxHeight(0.92f),
        headerContent = {
            // 标题行固定不滚：左取消/右确定为蓝字无底，中标题粗体居中。
            val dismissAnimated = LocalSheetDismiss.current
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.common_cancel),
                    fontSize = 16.sp,
                    color = accent,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { dismissAnimated() }
                        .padding(vertical = 6.dp),
                )
                Text(
                    text = stringResource(Res.string.search_home_and_search),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
                Text(
                    text = stringResource(Res.string.common_confirm),
                    fontSize = 16.sp,
                    color = accent,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onApplySelection(draftSelected)
                            onExactMatchChange(draftExactMatch)
                            if (showPosterStyle) onHomeLayoutChange(draftHomeLayout)
                            dismissAnimated()
                        }
                        .padding(vertical = 6.dp),
                )
            }
        },
    ) {
        // 标题行以下全部可滚动（sheet 内容区自带 verticalScroll）。
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (showPosterStyle) {
                SectionTitle(stringResource(Res.string.search_home_poster), topPadding = 10)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PosterCapsule(
                        label = stringResource(Res.string.search_layout_horizontal),
                        iconRes = Res.drawable.ic_layout_horizontal,
                        selected = draftHomeLayout == HomeLayout.Horizontal,
                        cardColor = cardColor,
                        modifier = Modifier.weight(1f),
                    ) { draftHomeLayout = HomeLayout.Horizontal }
                    PosterCapsule(
                        label = stringResource(Res.string.search_layout_vertical),
                        iconRes = Res.drawable.ic_layout_vertical,
                        selected = draftHomeLayout == HomeLayout.Vertical,
                        cardColor = cardColor,
                        modifier = Modifier.weight(1f),
                    ) { draftHomeLayout = HomeLayout.Vertical }
                }
            }

            // 精准搜索：白卡片行 + 原版样式开关。
            Surface(
                onClick = { draftExactMatch = !draftExactMatch },
                shape = ExactCardShape,
                color = cardColor,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.search_exact),
                        fontSize = 16.sp,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    OriginalSwitch(checked = draftExactMatch, dark = dark)
                }
            }

            SectionTitle(stringResource(Res.string.search_sites), topPadding = 22)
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

            if (sources.isEmpty()) {
                Text(
                    text = stringResource(Res.string.search_sites_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                // 两列胶囊 chips：左列勾选标记在左侧，右列在右侧。
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    sources.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEachIndexed { index, bean ->
                                val key = bean.key.orEmpty()
                                SourceChip(
                                    name = bean.name?.takeIf { it.isNotEmpty() } ?: key,
                                    selected = key in draftSelected,
                                    markerOnLeft = index == 0,
                                    cardColor = cardColor,
                                    dark = dark,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    draftSelected =
                                        if (key in draftSelected) draftSelected - key else draftSelected + key
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, topPadding: Int) {
    Text(
        text = text,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = topPadding.dp),
    )
}

/** 海报样式大胶囊：选中深蓝底白字带图标，未选中白底深字。 */
@Composable
private fun PosterCapsule(
    label: String,
    iconRes: DrawableResource,
    selected: Boolean,
    cardColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = CapsuleShape,
        color = if (selected) AccentBlue else cardColor,
        modifier = modifier.height(56.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/** 原版开关：开启蓝底白钮带 ✓，关闭灰底白钮带 ×。 */
@Composable
private fun OriginalSwitch(checked: Boolean, dark: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val trackColor = when {
        checked -> AccentBlue
        dark -> scheme.surfaceContainerHighest
        else -> SwitchTrackOffLight
    }
    val glyphColor = if (checked) AccentBlue else scheme.onSurfaceVariant
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        label = "originalSwitchThumb",
    )
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CapsuleShape)
            .background(trackColor)
            .semantics { role = Role.Switch },
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .align(Alignment.CenterStart)
                .size(26.dp)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val stroke = 2.dp.toPx()
                if (checked) {
                    // ✓
                    drawLine(
                        color = glyphColor,
                        start = Offset(size.width * 0.16f, size.height * 0.54f),
                        end = Offset(size.width * 0.42f, size.height * 0.78f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = glyphColor,
                        start = Offset(size.width * 0.42f, size.height * 0.78f),
                        end = Offset(size.width * 0.86f, size.height * 0.24f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                } else {
                    // ×
                    drawLine(
                        color = glyphColor,
                        start = Offset(size.width * 0.28f, size.height * 0.28f),
                        end = Offset(size.width * 0.72f, size.height * 0.72f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = glyphColor,
                        start = Offset(size.width * 0.72f, size.height * 0.28f),
                        end = Offset(size.width * 0.28f, size.height * 0.72f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/** 站点胶囊 chip：站名居中截断，◎ 标记左列在左、右列在右，未选中空心灰圈。 */
@Composable
private fun SourceChip(
    name: String,
    selected: Boolean,
    markerOnLeft: Boolean,
    cardColor: Color,
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CapsuleShape,
        color = cardColor,
        modifier = modifier.height(48.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 38.dp),
            )
            Box(
                modifier = Modifier
                    .align(if (markerOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 14.dp)
                    .size(18.dp)
                    .border(
                        width = if (selected) 2.dp else 1.5.dp,
                        color = when {
                            selected -> AccentBlue
                            dark -> scheme.outline
                            else -> MarkerRingOffLight
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(AccentBlue, CircleShape),
                    )
                }
            }
        }
    }
}
