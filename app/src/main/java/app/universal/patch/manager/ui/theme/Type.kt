package app.universal.patch.manager.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.universal.patch.manager.R

private val LatkaGrotesk = FontFamily(
    Font(R.font.latka_grotesk_regular, FontWeight.Normal),
    Font(R.font.latka_grotesk_medium, FontWeight.Medium),
    Font(R.font.latka_grotesk_semibold, FontWeight.SemiBold)
)

private fun style(size: Int, height: Int, weight: FontWeight = FontWeight.Medium) = TextStyle(
    fontFamily = LatkaGrotesk,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = height.sp
)

private val scale = Typography(
    displayLarge = style(57, 64),
    displayMedium = style(45, 52),
    displaySmall = style(36, 44),
    headlineLarge = style(32, 38),
    headlineMedium = style(28, 34),
    headlineSmall = style(24, 30),
    titleLarge = style(22, 28, FontWeight.SemiBold),
    titleMedium = style(16, 22),
    titleSmall = style(14, 20),
    bodyLarge = style(16, 22, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20),
    labelMedium = style(12, 16),
    labelSmall = style(11, 16)
)

val Typography = scale.copy(
    displayLargeEmphasized = scale.displayLarge,
    displayMediumEmphasized = scale.displayMedium,
    displaySmallEmphasized = scale.displaySmall,
    headlineLargeEmphasized = scale.headlineLarge,
    headlineMediumEmphasized = scale.headlineMedium,
    headlineSmallEmphasized = scale.headlineSmall,
    titleLargeEmphasized = scale.titleLarge,
    titleMediumEmphasized = scale.titleMedium,
    titleSmallEmphasized = scale.titleSmall,
    bodyLargeEmphasized = scale.bodyLarge,
    bodyMediumEmphasized = scale.bodyMedium,
    bodySmallEmphasized = scale.bodySmall,
    labelLargeEmphasized = scale.labelLarge,
    labelMediumEmphasized = scale.labelMedium,
    labelSmallEmphasized = scale.labelSmall
)
