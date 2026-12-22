package app.tarkeez

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection

// Calm dark surfaces with teal and blue accents.
val Ink = Color(0xFF101D24)
val Graphite = Color(0xFF182A33)
val GraphiteHigh = Color(0xFF203741)
val Crimson = Color(0xFF63D8C4)
val Gold = Color(0xFF8FB6F5)

private val Scheme = darkColorScheme(
    primary = Crimson,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF21483F),
    onPrimaryContainer = Color(0xFFB2F5E5),
    secondary = Gold,
    onSecondary = Color(0xFF112C49),
    secondaryContainer = Color(0xFF21483F),
    onSecondaryContainer = Color(0xFFE7F2F4),
    background = Ink,
    onBackground = Color(0xFFE7F2F4),
    surface = Ink,
    onSurface = Color(0xFFE7F2F4),
    surfaceVariant = Graphite,
    onSurfaceVariant = Color(0xFFAAC0C8),
    surfaceContainer = Graphite,
    surfaceContainerHigh = GraphiteHigh,
    error = Color(0xFFFFA88F),
    errorContainer = Color(0xFF402A28),
    onErrorContainer = Color(0xFFFFC9B9),
    outline = Color(0xFF21483F),
    outlineVariant = Color(0xFF30454E),
)

private val PlexArabic = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_medium, FontWeight.Medium),
    Font(R.font.plex_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.plex_arabic_semibold, FontWeight.Bold),
)

private val Base = Typography()
private val AppTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = PlexArabic),
    displayMedium = Base.displayMedium.copy(fontFamily = PlexArabic),
    displaySmall = Base.displaySmall.copy(fontFamily = PlexArabic),
    headlineLarge = Base.headlineLarge.copy(fontFamily = PlexArabic),
    headlineMedium = Base.headlineMedium.copy(fontFamily = PlexArabic),
    headlineSmall = Base.headlineSmall.copy(fontFamily = PlexArabic),
    titleLarge = Base.titleLarge.copy(fontFamily = PlexArabic),
    titleMedium = Base.titleMedium.copy(fontFamily = PlexArabic),
    titleSmall = Base.titleSmall.copy(fontFamily = PlexArabic),
    bodyLarge = Base.bodyLarge.copy(fontFamily = PlexArabic),
    bodyMedium = Base.bodyMedium.copy(fontFamily = PlexArabic),
    bodySmall = Base.bodySmall.copy(fontFamily = PlexArabic),
    labelLarge = Base.labelLarge.copy(fontFamily = PlexArabic),
    labelMedium = Base.labelMedium.copy(fontFamily = PlexArabic),
    labelSmall = Base.labelSmall.copy(fontFamily = PlexArabic),
)

@Composable
fun TarkeezTheme(content: @Composable () -> Unit) {
    // The whole UI is Arabic, so force right-to-left whatever the phone language is.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
    }
}
