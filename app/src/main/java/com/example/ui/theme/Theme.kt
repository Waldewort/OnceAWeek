package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalBadgeUiStrings
import com.example.ui.i18n.LocalNotificationStrings
import com.example.ui.i18n.LocalSettingsStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.i18n.badgeUiStringsFor
import com.example.ui.i18n.notificationStringsFor
import com.example.ui.i18n.settingsStringsFor
import com.example.ui.i18n.uiStringsFor
import androidx.compose.runtime.remember

val OnceAWeekShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalAppThemeId = staticCompositionLocalOf { AppThemeId.POLAROID }

@Composable
fun OnceAWeekTheme(
    themeId: AppThemeId = AppThemeId.POLAROID,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeForTheme(themeId)
    val appStrings = remember(appLanguage) { appStringsFor(appLanguage) }
    val badgeStrings = remember(appLanguage) { badgeUiStringsFor(appLanguage) }
    val settingsStrings = remember(appLanguage) { settingsStringsFor(appLanguage) }
    val notifStrings = remember(appLanguage) { notificationStringsFor(appLanguage) }
    val uiStrings = remember(appLanguage) { uiStringsFor(appLanguage) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themeId.isDark
                controller.isAppearanceLightNavigationBars = !themeId.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppThemeId provides themeId,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides appStrings,
        LocalBadgeUiStrings provides badgeStrings,
        LocalSettingsStrings provides settingsStrings,
        LocalNotificationStrings provides notifStrings,
        LocalUiStrings provides uiStrings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OnceAWeekTypography,
            shapes = OnceAWeekShapes,
            content = content
        )
    }
}
