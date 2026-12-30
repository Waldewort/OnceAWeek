package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object AppIconSwitcher {
    /**
     * Switches the active launcher activity-alias so the home screen icon matches the chosen theme.
     * Themes without a dedicated launcher alias safely keep the default Polaroid icon enabled.
     */
    fun applyIconForTheme(context: Context, themeId: AppThemeId) {
        val pm = context.packageManager
        val packageName = context.packageName
        val targetAlias = if (themeId.hasLauncherIcon) themeId.aliasClassName else AppThemeId.POLAROID.aliasClassName
        val uniqueAliases = AppThemeId.entries.map { it.aliasClassName }.distinct()

        uniqueAliases.forEach { alias ->
            val component = ComponentName(packageName, alias)
            val targetState = if (alias == targetAlias) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != targetState) {
                pm.setComponentEnabledSetting(
                    component,
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    fun currentActiveTheme(context: Context): AppThemeId {
        val pm = context.packageManager
        val packageName = context.packageName
        return AppThemeId.entries.firstOrNull { candidate ->
            candidate.hasLauncherIcon &&
                pm.getComponentEnabledSetting(ComponentName(packageName, candidate.aliasClassName)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: AppThemeId.POLAROID
    }
}
