package com.kwan.multidownloader.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.kwan.multidownloader.MainActivity
import com.kwan.multidownloader.R

/**
 * The app's launcher icon. Each is an `activity-alias` of [MainActivity] in the manifest with its own
 * icon; exactly one is enabled. [background] and [foreground] are its adaptive icon's layers, for
 * drawing it in the app.
 */
enum class AppIcon(
    private val alias: String,
    @StringRes val labelRes: Int,
    @StringRes val hintRes: Int,
    @DrawableRes val background: Int,
    @DrawableRes val foreground: Int,
) {
    DEFAULT("LauncherDefault", R.string.app_icon_default, R.string.app_icon_default_hint, R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground),
    MONOCHROME("LauncherMonochrome", R.string.app_icon_monochrome, R.string.app_icon_monochrome_hint, R.drawable.ic_launcher_mono_background, R.drawable.ic_launcher_mono_foreground),
    ;

    companion object {
        private const val PREFS = "app_icon"
        private const val KEY = "icon"

        /** The chosen icon: the saved choice, or the one on the home screen if none was made. */
        fun current(context: Context): AppIcon = saved(context) ?: applied(context)

        /**
         * Saves [icon] as the choice. The home screen changes in [applyChosen], when the app goes to
         * the background: switching the launcher entry of the task on screen can close it on some phones.
         */
        fun choose(context: Context, icon: AppIcon) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY, icon.name) }
        }

        /**
         * Switches the launcher entry to the chosen icon if it isn't on it already; true if it did.
         * Dynamic shortcuts belong to the old entry and go with it, so publish them again after.
         */
        fun applyChosen(context: Context): Boolean {
            val chosen = saved(context) ?: return false
            if (applied(context) == chosen) return false
            val packageManager = context.packageManager
            // The new entry first, so there's never a moment without one.
            packageManager.setComponentEnabledSetting(
                chosen.component(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            entries.filter { it != chosen }.forEach {
                packageManager.setComponentEnabledSetting(
                    it.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            return true
        }

        /** The icon whose entry is enabled. */
        private fun applied(context: Context): AppIcon =
            entries.firstOrNull { isEnabled(context.packageManager.getComponentEnabledSetting(it.component(context)), it) }
                ?: DEFAULT

        /** Whether [icon]'s entry is on, given its [state]; never changed means as in the manifest. */
        internal fun isEnabled(state: Int, icon: AppIcon): Boolean = when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == DEFAULT
            else -> false
        }

        private fun saved(context: Context): AppIcon? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { name -> entries.firstOrNull { it.name == name } }

        private fun AppIcon.component(context: Context) =
            ComponentName(context, MainActivity::class.java.name.substringBeforeLast('.') + "." + alias)
    }
}
