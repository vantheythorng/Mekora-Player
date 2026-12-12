package com.kwan.multidownloader.ui.setup

import com.kwan.multidownloader.data.settings.Settings
import org.junit.Assert.assertFalse
import org.junit.Test

class SetupStepsTest {
    @Test fun nothing_saved_means_setup_to_do() {
        // A new install, and an update from before setup existed: neither has the flag.
        assertFalse(Settings().setupDone)
    }
}
