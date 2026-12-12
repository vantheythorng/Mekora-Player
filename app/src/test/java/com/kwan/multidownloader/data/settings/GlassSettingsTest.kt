package com.kwan.multidownloader.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassSettingsTest {
    @Test fun the_default_look_is_dark_full_size_and_no_glass() {
        val settings = Settings()
        assertFalse(settings.glass.enabled)
        assertEquals(GlassLook.CLEAR, settings.glass.look)
        assertEquals(BottomBarStyle.FULL, settings.bottomBarStyle)
        assertEquals(ThemeMode.DARK, settings.theme)
    }

    @Test fun glass_increases_contrast_by_default() {
        val glass = GlassSettings()
        assertFalse(glass.reduceTransparency)
        assertTrue(glass.increaseContrast)
    }

    @Test fun turning_glass_on_picks_the_floating_bar() {
        val compact = Settings(bottomBarStyle = BottomBarStyle.COMPACT).withGlass(false)
        val on = compact.withGlass(true)
        assertTrue(on.glass.enabled)
        assertEquals(BottomBarStyle.FLOATING, on.bottomBarStyle)
    }

    @Test fun turning_glass_off_keeps_the_bar() {
        val off = Settings(bottomBarStyle = BottomBarStyle.FLOATING).withGlass(false)
        assertFalse(off.glass.enabled)
        assertEquals(BottomBarStyle.FLOATING, off.bottomBarStyle)
    }

    @Test fun glass_always_shows_the_floating_bar() {
        // Saved before the setting was locked: Compact with glass on.
        val old = Settings(bottomBarStyle = BottomBarStyle.COMPACT, glass = GlassSettings(enabled = true))
        assertEquals(BottomBarStyle.FLOATING, old.shownBottomBar)
        assertEquals(BottomBarStyle.COMPACT, old.withGlass(false).copy(bottomBarStyle = BottomBarStyle.COMPACT).shownBottomBar)
    }

    @Test fun out_of_range_values_are_clamped() {
        val glass = GlassSettings(tint = 5f, blur = -1f, refraction = 9f, strength = 0f).clamped()
        assertEquals(GlassSettings.TINT_RANGE.endInclusive, glass.tint)
        assertEquals(0f, glass.blur)
        assertEquals(GlassSettings.SCALE_RANGE.endInclusive, glass.refraction)
        assertEquals(GlassSettings.STRENGTH_RANGE.start, glass.strength)
    }
}
