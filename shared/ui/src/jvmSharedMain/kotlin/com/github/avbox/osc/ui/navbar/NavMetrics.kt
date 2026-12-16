package com.github.avbox.osc.ui.navbar

import com.github.avbox.osc.ui.WindowWidthClass
import com.github.avbox.osc.ui.theme.GLASS_BACKDROP_BAND_MARGIN_DP

object NavMetrics {

    const val MARGIN_DP = 12

    const val BAR_CROSS_DP = 54

    // 6 槽位（5 页签 + 直播 action）理想胶囊宽 46*6+8=284dp；实际宽在 MainScreen 按
    // 可用宽封顶（可用宽 - 搜索圆钮 - 间距），窄屏槽宽自适应收缩、不与搜索钮重叠
    const val SLOT_MAIN_DP = 46

    // 搜索圆钮直径：胶囊视觉高度 BAR_CROSS_DP(54，music.13/14 中间值) 减 4dp 光学补偿。玻璃材质统一后
    // 仍保留内缩：圆钮直径 50dp 上下各内缩 2dp，
    // 加阴影后视觉边缘与胶囊齐平（官方 1.4.3 一套观感）
    const val SEARCH_BUTTON_DP = BAR_CROSS_DP - 4

    const val SEARCH_GAP_DP = 12

    const val FLOATING_OVERLAY_DP = BAR_CROSS_DP + MARGIN_DP

    const val SURFACE_RAIL_WIDTH_DP = 80

    const val BAND_EXTENT_DP = FLOATING_OVERLAY_DP + GLASS_BACKDROP_BAND_MARGIN_DP

    fun axisFor(widthClass: WindowWidthClass): NavAxis =
        if (widthClass == WindowWidthClass.Compact) NavAxis.Horizontal else NavAxis.Vertical

    fun actionSlotFor(tabCount: Int): Int = tabCount / 2

    fun slotIndexOfTab(tab: Int, actionSlot: Int?): Int =
        if (actionSlot != null && tab >= actionSlot) tab + 1 else tab

    fun tabIndexOfSlot(slot: Int, actionSlot: Int?): Int =
        if (actionSlot != null && slot > actionSlot) slot - 1 else slot

    fun reserveDp(glassEnabled: Boolean, axis: NavAxis): Int = when {
        axis == NavAxis.Vertical -> if (glassEnabled) FLOATING_OVERLAY_DP else SURFACE_RAIL_WIDTH_DP
        glassEnabled -> FLOATING_OVERLAY_DP
        else -> 0
    }
}
