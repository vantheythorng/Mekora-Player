package com.kwan.multidownloader.ui.settings

import android.content.pm.PackageManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconTest {
    @Test fun never_switched_means_the_default_icon() {
        assertTrue(AppIcon.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, AppIcon.DEFAULT))
        assertFalse(AppIcon.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, AppIcon.MONOCHROME))
    }

    @Test fun a_switched_entry_follows_its_state() {
        assertTrue(AppIcon.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, AppIcon.MONOCHROME))
        assertFalse(AppIcon.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, AppIcon.DEFAULT))
    }
}
