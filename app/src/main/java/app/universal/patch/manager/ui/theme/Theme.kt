package app.universal.patch.manager.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CornerBasedShape
import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import app.universal.patch.manager.R
import kotlinx.serialization.Serializable

internal val LocalExpressiveDesign = staticCompositionLocalOf { true }

@Composable
internal fun CornerBasedShape.withClassicCorner(radius: Dp): CornerBasedShape =
    if (LocalExpressiveDesign.current) this else RoundedCornerShape(radius)

/**
 * The floating patch-selection action tray and its settings previews. It is opaque so the chips
 * stay readable over the tabs beneath it; classic uses its elevated surface tone.
 */
@Composable
internal fun actionTrayColor(): Color = if (LocalExpressiveDesign.current) {
    MaterialTheme.colorScheme.surfaceContainerHighest
} else {
    MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
}

/** Resting cards are flat in the expressive design; floating surfaces keep their shadow. */
@Composable
internal fun Dp.restingShadow(): Dp = if (LocalExpressiveDesign.current) 0.dp else this

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
    extraLargeIncreased = RoundedCornerShape(40.dp),
    extraExtraLarge = RoundedCornerShape(48.dp)
)

private val ExpressiveTypography = Typography.copy(
    displayLarge = Typography.displayLargeEmphasized,
    displayMedium = Typography.displayMediumEmphasized,
    displaySmall = Typography.displaySmallEmphasized,
    headlineLarge = Typography.headlineLargeEmphasized,
    headlineMedium = Typography.headlineMediumEmphasized,
    headlineSmall = Typography.headlineSmallEmphasized,
    titleLarge = Typography.titleLargeEmphasized,
    titleMedium = Typography.titleMediumEmphasized,
    titleSmall = Typography.titleSmallEmphasized,
    labelSmall = Typography.labelSmallEmphasized,
    labelMedium = Typography.labelMediumEmphasized,
    labelLarge = Typography.labelLargeEmphasized
)

// One design: lime and its own greens, in light, dark and pure black. Material You swaps the colors only.
private val DarkColors = darkColorScheme(
    primary = Color(0xFFC9F26C),
    onPrimary = Color(0xFF1D3200),
    primaryContainer = Color(0xFF324C00),
    onPrimaryContainer = Color(0xFFDDFF95),
    secondary = Color(0xFFBFCDA0),
    onSecondary = Color(0xFF2A3416),
    secondaryContainer = Color(0xFF3A4628),
    onSecondaryContainer = Color(0xFFDBE9BA),
    tertiary = Color(0xFFB2D98A),
    onTertiary = Color(0xFF1F3700),
    tertiaryContainer = Color(0xFF33501B),
    onTertiaryContainer = Color(0xFFCEF6A4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F110D),
    onBackground = Color(0xFFE3E4DA),
    surface = Color(0xFF0F110D),
    onSurface = Color(0xFFE3E4DA),
    surfaceVariant = Color(0xFF43493A),
    onSurfaceVariant = Color(0xFFC4C9B6),
    outline = Color(0xFF8E9382),
    outlineVariant = Color(0xFF43493A),
    inverseSurface = Color(0xFFE3E4DA),
    inverseOnSurface = Color(0xFF2E312A),
    inversePrimary = Color(0xFF456800),
    surfaceTint = Color(0xFFC9F26C),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFF0F110D),
    surfaceBright = Color(0xFF353930),
    surfaceContainerLowest = Color(0xFF0A0C08),
    surfaceContainerLow = Color(0xFF171A14),
    surfaceContainer = Color(0xFF1C1F18),
    surfaceContainerHigh = Color(0xFF262A21),
    surfaceContainerHighest = Color(0xFF31352B),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF456800),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9F26C),
    onPrimaryContainer = Color(0xFF121F00),
    secondary = Color(0xFF566340),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE9BA),
    onSecondaryContainer = Color(0xFF141F03),
    tertiary = Color(0xFF44682B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4F0A2),
    onTertiaryContainer = Color(0xFF0B2000),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF9FAEF),
    onBackground = Color(0xFF1A1C16),
    surface = Color(0xFFF9FAEF),
    onSurface = Color(0xFF1A1C16),
    surfaceVariant = Color(0xFFE0E5D1),
    onSurfaceVariant = Color(0xFF43493A),
    outline = Color(0xFF747967),
    outlineVariant = Color(0xFFC4C9B6),
    inverseSurface = Color(0xFF2F312A),
    inverseOnSurface = Color(0xFFF0F2E6),
    inversePrimary = Color(0xFFADD556),
    surfaceTint = Color(0xFF456800),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFD9DBD0),
    surfaceBright = Color(0xFFF9FAEF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4E9),
    surfaceContainer = Color(0xFFEDEFE3),
    surfaceContainerHigh = Color(0xFFE7E9DE),
    surfaceContainerHighest = Color(0xFFE2E3D8),
)

private fun ColorScheme.pureBlack() = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF080A06),
    surfaceContainer = Color(0xFF10120D),
    surfaceContainerHigh = Color(0xFF191C15),
    surfaceContainerHighest = Color(0xFF23271E)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpmTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    pureBlackTheme: Boolean,
    content: @Composable () -> Unit
) {
    val base = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            compatibleDynamicColorScheme(LocalContext.current, darkTheme)
        darkTheme -> DarkColors
        else -> LightColors
    }
    val colors = if (darkTheme && pureBlackTheme) base.pureBlack() else base

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as Activity

            WindowCompat.setDecorFitsSystemWindows(activity.window, false)

            activity.window.statusBarColor = Color.Transparent.toArgb()
            activity.window.navigationBarColor = Color.Transparent.toArgb()

            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography,
        content = content
    )
}

@Serializable
enum class Theme(val displayName: Int) {
    SYSTEM(R.string.system),
    LIGHT(R.string.light),
    DARK(R.string.dark);
}

internal fun Color.contrastingForeground(): Color {
    val background = toArgb() or 0xFF000000.toInt()
    val blackContrast = ColorUtils.calculateContrast(AndroidColor.BLACK, background)
    val whiteContrast = ColorUtils.calculateContrast(AndroidColor.WHITE, background)
    return if (blackContrast >= whiteContrast) Color.Black else Color.White
}
