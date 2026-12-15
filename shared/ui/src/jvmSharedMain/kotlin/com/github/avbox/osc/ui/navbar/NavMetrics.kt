package com.github.avbox.osc.ui.navbar

import com.github.avbox.osc.ui.WindowWidthClass
import com.github.avbox.osc.ui.theme.GLASS_BACKDROP_BAND_MARGIN_DP

object NavMetrics {

    const val MARGIN_DP = 12

    const val BAR_CROSS_DP = 64

    // 6 槽位（5 页签 + 直播 action）：46*6+8=284dp 胶囊 + 12dp 间距 + 56dp 搜索圆钮
    // + 容器左右各 12dp 边距 = 376dp，竖屏不溢出（官方 5 槽位，音乐保留故 6 槽位略窄）
    const val SLOT_MAIN_DP = 46

    const val SEARCH_BUTTON_DP = 56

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
