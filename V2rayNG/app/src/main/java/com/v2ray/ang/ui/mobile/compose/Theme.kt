package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ParhamNG: one palette only — blood red on near black, both schemes dark.
private val BloodRed = Color(0xFFEE3A3A)
private val NearBlack = Color(0xFF0B0B0F)

private val ParhamNGColors = darkColorScheme(
    primary = BloodRed,
    onPrimary = NearBlack,
    primaryContainer = Color(0xFF3B1113),
    onPrimaryContainer = Color(0xFFFFDADA),
    secondary = Color(0xFFFF6B6B),
    onSecondary = NearBlack,
    secondaryContainer = Color(0xFF2A1416),
    onSecondaryContainer = Color(0xFFFFD3D3),
    tertiary = Color(0xFFB9B9C4),
    onTertiary = NearBlack,
    tertiaryContainer = Color(0xFF232329),
    onTertiaryContainer = Color(0xFFE8E8EE),
    error = Color(0xFFFF5252),
    onError = NearBlack,
    errorContainer = Color(0xFF4A0F12),
    onErrorContainer = Color(0xFFFFD6D6),
    background = NearBlack,
    onBackground = Color(0xFFF2F2F5),
    surface = NearBlack,
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF1B1B22),
    onSurfaceVariant = Color(0xFFB4B4C0),
    outline = Color(0xFF2E2E36),
    outlineVariant = Color(0xFF1F1F26),
    inverseSurface = Color(0xFFF2F2F5),
    inverseOnSurface = NearBlack,
    inversePrimary = BloodRed,
    scrim = Color(0xFF000000),
    surfaceTint = BloodRed,
    surfaceContainerLowest = Color(0xFF07070A),
    surfaceContainerLow = Color(0xFF101015),
    surfaceContainer = Color(0xFF14141A),
    surfaceContainerHigh = Color(0xFF1B1B22),
    surfaceContainerHighest = Color(0xFF232329),
)

private val LightColor = ParhamNGColors
private val DarkColor = ParhamNGColors

// Semantic Colors
val colorPing = Color(0xFFB4B4C0) // Gray
val colorPingGood = Color(0xFF3DDC84) // Green: under 300 ms
val colorPingWarn = Color(0xFFF2C744) // Yellow: 300-500 ms
val colorPingSlow = Color(0xFFFF8A3D) // Orange: over 500 ms
val colorPingRed = Color(0xFFEE3A3A) // Blood Red
val colorConfigType = Color(0xFFEE3A3A) // Blood Red
val colorFabActive = Color(0xFFEE3A3A) // Blood Red
val colorFabInactiveLight = Color(0xFF6B6B76) // Gray
val colorFabInactiveDark = Color(0xFF3A3A44) // Dark Gray
val dividerColorLight = Color(0xFF2E2E36) // Dark Gray
val dividerColorDark = Color(0xFF1F1F26) // Darker Gray

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val context = LocalContext.current
    // ParhamNG: the palette is the app's own; wallpaper colours never override it.
    val colorScheme = ParhamNGColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
