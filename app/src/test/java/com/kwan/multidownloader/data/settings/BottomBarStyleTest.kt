package com.kwan.multidownloader.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarStyleTest {
    @Test fun a_saved_style_wins_over_the_old_switch() {
        assertEquals(BottomBarStyle.FLOATING, BottomBarStyle.from("FLOATING", legacyCompact = true))
        assertEquals(BottomBarStyle.COMPACT, BottomBarStyle.from("COMPACT", legacyCompact = false))
    }

    @Test fun the_old_switch_carries_over() {
        assertEquals(BottomBarStyle.COMPACT, BottomBarStyle.from(null, legacyCompact = true))
        assertEquals(BottomBarStyle.FULL, BottomBarStyle.from(null, legacyCompact = false))
    }

    @Test fun nothing_saved_is_floating() {
        assertEquals(BottomBarStyle.FLOATING, BottomBarStyle.from(null, legacyCompact = null))
        assertEquals(Settings().bottomBarStyle, BottomBarStyle.from(null, legacyCompact = null))
    }

    @Test fun an_unknown_name_falls_back_to_the_old_switch() {
        assertEquals(BottomBarStyle.FULL, BottomBarStyle.from("ROUND", legacyCompact = false))
        assertEquals(BottomBarStyle.FLOATING, BottomBarStyle.from("ROUND", legacyCompact = null))
    }
}
