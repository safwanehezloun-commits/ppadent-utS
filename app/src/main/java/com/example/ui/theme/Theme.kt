package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemePalette
import com.example.domain.model.ThemeMode

@Immutable
data class StudyColors(
    val knownContent: Color,
    val knownContainer: Color,
    val reviewContent: Color,
    val reviewContainer: Color,
    val cardBorder: Color,
    val cardBorderWidth: Dp = 1.dp,
    val cardElevation: Dp = 1.dp,
    val branchColors: List<Color> = DefaultBranchColorsLight,
    val heroStart: Color = ForestTeal,
    val heroEnd: Color = Color(0xFF0E3936)
)

private val DefaultBranchColorsLight = listOf(
    Color(0xFF1B5E5A),
    Color(0xFFC06C3A),
    Color(0xFF355C8C),
    Color(0xFF6B4C8A),
    Color(0xFF2E6F52),
    Color(0xFF9C4B5E)
)

private val DefaultBranchColorsDark = listOf(
    Color(0xFF76CEC6),
    Color(0xFFF0B47C),
    Color(0xFF8AB4F8),
    Color(0xFFC5A3F0),
    Color(0xFF7BD3AE),
    Color(0xFFF29BB2)
)

@Immutable
data class ThemeSpec(
    val palette: AppThemePalette,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
    val lightStudy: StudyColors,
    val darkStudy: StudyColors,
    val shapes: Shapes,
    val displayFont: FontFamily = CairoDisplayFont,
    val bodyFont: FontFamily = IbmPlexArabicFont,
    val tightHeadlines: Boolean = false,
    val previewRadiusDp: Dp = 16.dp
)

private val AcademicTealSpec = ThemeSpec(
    palette = AppThemePalette.ACADEMIC_TEAL,
    lightScheme = lightColorScheme(
        primary = ForestTeal,
        onPrimary = Color.White,
        primaryContainer = SoftSageContainer,
        onPrimaryContainer = DeepSageInk,
        secondary = SlateSecondary,
        onSecondary = Color.White,
        secondaryContainer = SlateSecondaryContainer,
        onSecondaryContainer = CharcoalInk,
        tertiary = TerracottaTertiary,
        onTertiary = Color.White,
        tertiaryContainer = TerracottaContainer,
        onTertiaryContainer = DeepTerracottaInk,
        background = AlabasterBg,
        onBackground = CharcoalInk,
        surface = PureCardSurface,
        onSurface = CharcoalInk,
        surfaceVariant = SoftLinenSurface,
        onSurfaceVariant = MutedInk,
        surfaceContainerLowest = PureCardSurface,
        surfaceContainerLow = Color(0xFFF4F2ED),
        surfaceContainer = SoftLinenSurface,
        surfaceContainerHigh = WarmSandSurface,
        outline = SubtleOutline,
        outlineVariant = Color(0xFFE5E0D7),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = Color(0xFF410E0B)
    ),
    darkScheme = darkColorScheme(
        primary = SeafoamPrimary,
        onPrimary = SeafoamOnPrimary,
        primaryContainer = DarkTealContainer,
        onPrimaryContainer = LightSageInk,
        secondary = DarkSecondary,
        onSecondary = Color(0xFF152928),
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = SoftIvoryInk,
        tertiary = WarmSandTertiary,
        onTertiary = Color(0xFF431E09),
        tertiaryContainer = WarmSandContainer,
        onTertiaryContainer = LightPeachInk,
        background = DarkSlateBg,
        onBackground = SoftIvoryInk,
        surface = DarkCardSurface,
        onSurface = SoftIvoryInk,
        surfaceVariant = DarkElevatedSurface,
        onSurfaceVariant = DarkMutedInk,
        surfaceContainerLowest = Color(0xFF0C1212),
        surfaceContainerLow = DarkCardSurface,
        surfaceContainer = Color(0xFF1C2727),
        surfaceContainerHigh = DarkElevatedSurface,
        outline = DarkOutline,
        outlineVariant = Color(0xFF253232),
        error = ErrorDark,
        onError = Color(0xFF601410),
        errorContainer = ErrorContainerDark,
        onErrorContainer = Color(0xFFF9DEDC)
    ),
    lightStudy = StudyColors(
        knownContent = KnownGreenLight,
        knownContainer = KnownGreenContainerLight,
        reviewContent = ReviewAmberLight,
        reviewContainer = ReviewAmberContainerLight,
        cardBorder = SubtleOutline,
        cardBorderWidth = 1.dp,
        cardElevation = 1.dp,
        branchColors = DefaultBranchColorsLight,
        heroStart = ForestTeal,
        heroEnd = Color(0xFF0E3936)
    ),
    darkStudy = StudyColors(
        knownContent = KnownGreenDark,
        knownContainer = KnownGreenContainerDark,
        reviewContent = ReviewAmberDark,
        reviewContainer = ReviewAmberContainerDark,
        cardBorder = DarkOutline,
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = DefaultBranchColorsDark,
        heroStart = Color(0xFF1C534E),
        heroEnd = Color(0xFF0D2927)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp)
    ),
    previewRadiusDp = 16.dp
)

private val ParchmentScholarSpec = ThemeSpec(
    palette = AppThemePalette.PARCHMENT_SCHOLAR,
    lightScheme = lightColorScheme(
        primary = Color(0xFF8C4A1C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF6DFC9),
        onPrimaryContainer = Color(0xFF3E1C06),
        secondary = Color(0xFF6E5A45),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECE2D6),
        onSecondaryContainer = Color(0xFF2B2117),
        tertiary = Color(0xFF3C6A5B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD5EBE3),
        onTertiaryContainer = Color(0xFF123328),
        background = Color(0xFFF7EFE1),
        onBackground = Color(0xFF261C12),
        surface = Color(0xFFFFFAF1),
        onSurface = Color(0xFF261C12),
        surfaceVariant = Color(0xFFEDE2D0),
        onSurfaceVariant = Color(0xFF665646),
        surfaceContainerLowest = Color(0xFFFFFCF6),
        surfaceContainerLow = Color(0xFFF3E9D8),
        surfaceContainer = Color(0xFFEDE2D0),
        surfaceContainerHigh = Color(0xFFE3D5BE),
        outline = Color(0xFFCBBBA4),
        outlineVariant = Color(0xFFDFD2BE),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = Color(0xFF410E0B)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFF0B37E),
        onPrimary = Color(0xFF472005),
        primaryContainer = Color(0xFF5F3211),
        onPrimaryContainer = Color(0xFFFCE4CE),
        secondary = Color(0xFFD2BEAA),
        onSecondary = Color(0xFF362819),
        secondaryContainer = Color(0xFF453626),
        onSecondaryContainer = Color(0xFFF4E8DB),
        tertiary = Color(0xFF83CBB2),
        onTertiary = Color(0xFF0A3729),
        tertiaryContainer = Color(0xFF1E4C3C),
        onTertiaryContainer = Color(0xFFCDEEE2),
        background = Color(0xFF19140F),
        onBackground = Color(0xFFF3E8DA),
        surface = Color(0xFF221B14),
        onSurface = Color(0xFFF3E8DA),
        surfaceVariant = Color(0xFF2D241B),
        onSurfaceVariant = Color(0xFFBDAD9B),
        surfaceContainerLowest = Color(0xFF120E0A),
        surfaceContainerLow = Color(0xFF221B14),
        surfaceContainer = Color(0xFF282018),
        surfaceContainerHigh = Color(0xFF33291F),
        outline = Color(0xFF4A3D2F),
        outlineVariant = Color(0xFF362B20),
        error = ErrorDark,
        onError = Color(0xFF601410),
        errorContainer = ErrorContainerDark,
        onErrorContainer = Color(0xFFF9DEDC)
    ),
    lightStudy = StudyColors(
        knownContent = Color(0xFF27694E),
        knownContainer = Color(0xFFDAEFE5),
        reviewContent = Color(0xFF9F4713),
        reviewContainer = Color(0xFFFCE4D2),
        cardBorder = Color(0xFFC8B49A),
        cardBorderWidth = 1.25.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFF8C4A1C), Color(0xFF3C6A5B), Color(0xFF7D5D28),
            Color(0xFF6B3E52), Color(0xFF385A7A), Color(0xFF5D6B3B)
        ),
        heroStart = Color(0xFF8C4A1C),
        heroEnd = Color(0xFF4E260A)
    ),
    darkStudy = StudyColors(
        knownContent = Color(0xFF83CBB2),
        knownContainer = Color(0xFF1E4C3C),
        reviewContent = Color(0xFFF4B67B),
        reviewContainer = Color(0xFF593112),
        cardBorder = Color(0xFF4A3D2F),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFFF0B37E), Color(0xFF83CBB2), Color(0xFFE5C47B),
            Color(0xFFE29EB8), Color(0xFF8EBBE6), Color(0xFFBBD18A)
        ),
        heroStart = Color(0xFF6A3815),
        heroEnd = Color(0xFF311909)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(18.dp)
    ),
    displayFont = CairoDisplayFont,
    bodyFont = IbmPlexArabicFont,
    tightHeadlines = true,
    previewRadiusDp = 9.dp
)

private val OceanFocusSpec = ThemeSpec(
    palette = AppThemePalette.OCEAN_FOCUS,
    lightScheme = lightColorScheme(
        primary = Color(0xFF15569A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E6FB),
        onPrimaryContainer = Color(0xFF0A2A4D),
        secondary = Color(0xFF28738E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD4ECF4),
        onSecondaryContainer = Color(0xFF0D2E3B),
        tertiary = Color(0xFFD96B38),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFCE4D8),
        onTertiaryContainer = Color(0xFF56220B),
        background = Color(0xFFF3F7FC),
        onBackground = Color(0xFF101D2B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF101D2B),
        surfaceVariant = Color(0xFFE6EEF7),
        onSurfaceVariant = Color(0xFF475A6E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEEF4FB),
        surfaceContainer = Color(0xFFE6EEF7),
        surfaceContainerHigh = Color(0xFFDCE6F2),
        outline = Color(0xFFC2D1E2),
        outlineVariant = Color(0xFFD9E3EF),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = Color(0xFF410E0B)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF83BDFB),
        onPrimary = Color(0xFF052E58),
        primaryContainer = Color(0xFF13447A),
        onPrimaryContainer = Color(0xFFD6E9FF),
        secondary = Color(0xFF7FD0E6),
        onSecondary = Color(0xFF073442),
        secondaryContainer = Color(0xFF1B4B59),
        onSecondaryContainer = Color(0xFFD0F1FA),
        tertiary = Color(0xFFF4A87E),
        onTertiary = Color(0xFF4A1D06),
        tertiaryContainer = Color(0xFF612B10),
        onTertiaryContainer = Color(0xFFFDE0D0),
        background = Color(0xFF0C141E),
        onBackground = Color(0xFFE6EEF7),
        surface = Color(0xFF131E2C),
        onSurface = Color(0xFFE6EEF7),
        surfaceVariant = Color(0xFF1C2A3B),
        onSurfaceVariant = Color(0xFF9EB1C6),
        surfaceContainerLowest = Color(0xFF080E16),
        surfaceContainerLow = Color(0xFF131E2C),
        surfaceContainer = Color(0xFF192636),
        surfaceContainerHigh = Color(0xFF213144),
        outline = Color(0xFF2F445C),
        outlineVariant = Color(0xFF223244),
        error = ErrorDark,
        onError = Color(0xFF601410),
        errorContainer = ErrorContainerDark,
        onErrorContainer = Color(0xFFF9DEDC)
    ),
    lightStudy = StudyColors(
        knownContent = Color(0xFF116A5A),
        knownContainer = Color(0xFFD2EFE9),
        reviewContent = Color(0xFFB5511E),
        reviewContainer = Color(0xFFFCE5D8),
        cardBorder = Color(0xFFC5D5E6),
        cardBorderWidth = 1.dp,
        cardElevation = 2.dp,
        branchColors = listOf(
            Color(0xFF15569A), Color(0xFF0F7C8C), Color(0xFFD96B38),
            Color(0xFF5C4EA6), Color(0xFF1F7A5D), Color(0xFF9A3E63)
        ),
        heroStart = Color(0xFF15569A),
        heroEnd = Color(0xFF0B2E59)
    ),
    darkStudy = StudyColors(
        knownContent = Color(0xFF72D6C3),
        knownContainer = Color(0xFF11463C),
        reviewContent = Color(0xFFF4A87E),
        reviewContainer = Color(0xFF552A14),
        cardBorder = Color(0xFF2F445C),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFF83BDFB), Color(0xFF7FD0E6), Color(0xFFF4A87E),
            Color(0xFFB7A6F6), Color(0xFF72D6C3), Color(0xFFF29BBF)
        ),
        heroStart = Color(0xFF1A4F8A),
        heroEnd = Color(0xFF0B223E)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp)
    ),
    displayFont = IbmPlexArabicFont,
    bodyFont = IbmPlexArabicFont,
    previewRadiusDp = 18.dp
)

private val BotanicalSageSpec = ThemeSpec(
    palette = AppThemePalette.BOTANICAL_SAGE,
    lightScheme = lightColorScheme(
        primary = Color(0xFF3E6B48),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBECD8),
        onPrimaryContainer = Color(0xFF16301C),
        secondary = Color(0xFF5E6F52),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE5ECDD),
        onSecondaryContainer = Color(0xFF222D1C),
        tertiary = Color(0xFFB87439),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF7E5D1),
        onTertiaryContainer = Color(0xFF47270C),
        background = Color(0xFFF5F8F2),
        onBackground = Color(0xFF1A241B),
        surface = Color(0xFFFCFEFA),
        onSurface = Color(0xFF1A241B),
        surfaceVariant = Color(0xFFEAF0E4),
        onSurfaceVariant = Color(0xFF505E4E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F4EC),
        surfaceContainer = Color(0xFFEAF0E4),
        surfaceContainerHigh = Color(0xFFDFE8D7),
        outline = Color(0xFFC5D0BC),
        outlineVariant = Color(0xFFD9E2D2),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = Color(0xFF410E0B)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF9CD4A3),
        onPrimary = Color(0xFF103818),
        primaryContainer = Color(0xFF264D2D),
        onPrimaryContainer = Color(0xFFD4F2D7),
        secondary = Color(0xFFB9CBAF),
        onSecondary = Color(0xFF24331C),
        secondaryContainer = Color(0xFF33442A),
        onSecondaryContainer = Color(0xFFE2EFDA),
        tertiary = Color(0xFFE8B584),
        onTertiary = Color(0xFF452408),
        tertiaryContainer = Color(0xFF5C3412),
        onTertiaryContainer = Color(0xFFFBE2CB),
        background = Color(0xFF111712),
        onBackground = Color(0xFFE8F0E6),
        surface = Color(0xFF182019),
        onSurface = Color(0xFFE8F0E6),
        surfaceVariant = Color(0xFF222C23),
        onSurfaceVariant = Color(0xFFA6B5A3),
        surfaceContainerLowest = Color(0xFF0C110D),
        surfaceContainerLow = Color(0xFF182019),
        surfaceContainer = Color(0xFF1E271F),
        surfaceContainerHigh = Color(0xFF28342A),
        outline = Color(0xFF39493B),
        outlineVariant = Color(0xFF28342A),
        error = ErrorDark,
        onError = Color(0xFF601410),
        errorContainer = ErrorContainerDark,
        onErrorContainer = Color(0xFFF9DEDC)
    ),
    lightStudy = StudyColors(
        knownContent = Color(0xFF296B3D),
        knownContainer = Color(0xFFD7F0DD),
        reviewContent = Color(0xFFA65E1E),
        reviewContainer = Color(0xFFFAE6D1),
        cardBorder = Color(0xFFC4D3BA),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFF3E6B48), Color(0xFFB87439), Color(0xFF456F74),
            Color(0xFF7B5E87), Color(0xFF6E7A2E), Color(0xFF9C5252)
        ),
        heroStart = Color(0xFF3E6B48),
        heroEnd = Color(0xFF1E3B25)
    ),
    darkStudy = StudyColors(
        knownContent = Color(0xFF9CD4A3),
        knownContainer = Color(0xFF214A2B),
        reviewContent = Color(0xFFE8B584),
        reviewContainer = Color(0xFF4E3015),
        cardBorder = Color(0xFF39493B),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFF9CD4A3), Color(0xFFE8B584), Color(0xFF8CD0D6),
            Color(0xFFCDB2DC), Color(0xFFCBD686), Color(0xFFE8A0A0)
        ),
        heroStart = Color(0xFF2F5437),
        heroEnd = Color(0xFF152919)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp)
    ),
    previewRadiusDp = 24.dp
)

private val RoyalIndigoSpec = ThemeSpec(
    palette = AppThemePalette.ROYAL_INDIGO,
    lightScheme = lightColorScheme(
        primary = Color(0xFF4B3D8F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE5DFFF),
        onPrimaryContainer = Color(0xFF1D134B),
        secondary = Color(0xFF6E4E8E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF0E3FC),
        onSecondaryContainer = Color(0xFF2C1840),
        tertiary = Color(0xFF0E7A72),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFCFEFED),
        onTertiaryContainer = Color(0xFF04322E),
        background = Color(0xFFF6F4FC),
        onBackground = Color(0xFF181529),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF181529),
        surfaceVariant = Color(0xFFECE8F7),
        onSurfaceVariant = Color(0xFF534E6D),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1EEF9),
        surfaceContainer = Color(0xFFECE8F7),
        surfaceContainerHigh = Color(0xFFE2DCF1),
        outline = Color(0xFFCBC4DF),
        outlineVariant = Color(0xFFDFD9EE),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = ErrorContainerLight,
        onErrorContainer = Color(0xFF410E0B)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFC1B5FF),
        onPrimary = Color(0xFF23165B),
        primaryContainer = Color(0xFF392B75),
        onPrimaryContainer = Color(0xFFE9E4FF),
        secondary = Color(0xFFD9BDF5),
        onSecondary = Color(0xFF361E52),
        secondaryContainer = Color(0xFF4A2E6C),
        onSecondaryContainer = Color(0xFFF2E6FF),
        tertiary = Color(0xFF6CD6CD),
        onTertiary = Color(0xFF003733),
        tertiaryContainer = Color(0xFF0D4D47),
        onTertiaryContainer = Color(0xFFCAF5F1),
        background = Color(0xFF100E1B),
        onBackground = Color(0xFFECE8F7),
        surface = Color(0xFF181527),
        onSurface = Color(0xFFECE8F7),
        surfaceVariant = Color(0xFF231F36),
        onSurfaceVariant = Color(0xFFACA6C6),
        surfaceContainerLowest = Color(0xFF0A0912),
        surfaceContainerLow = Color(0xFF181527),
        surfaceContainer = Color(0xFF1F1B31),
        surfaceContainerHigh = Color(0xFF2A2540),
        outline = Color(0xFF3D365C),
        outlineVariant = Color(0xFF2C2745),
        error = ErrorDark,
        onError = Color(0xFF601410),
        errorContainer = ErrorContainerDark,
        onErrorContainer = Color(0xFFF9DEDC)
    ),
    lightStudy = StudyColors(
        knownContent = Color(0xFF0E7A62),
        knownContainer = Color(0xFFD1F2E9),
        reviewContent = Color(0xFFB3532B),
        reviewContainer = Color(0xFFFCE4DA),
        cardBorder = Color(0xFFCEC6E3),
        cardBorderWidth = 1.dp,
        cardElevation = 2.dp,
        branchColors = listOf(
            Color(0xFF4B3D8F), Color(0xFF0E7A72), Color(0xFFA64B77),
            Color(0xFF2D6A9F), Color(0xFFC06B2E), Color(0xFF47784C)
        ),
        heroStart = Color(0xFF4B3D8F),
        heroEnd = Color(0xFF231854)
    ),
    darkStudy = StudyColors(
        knownContent = Color(0xFF6CD6C1),
        knownContainer = Color(0xFF0D4A3F),
        reviewContent = Color(0xFFF3AA85),
        reviewContainer = Color(0xFF552A1B),
        cardBorder = Color(0xFF3D365C),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFFC1B5FF), Color(0xFF6CD6CD), Color(0xFFF1A3C6),
            Color(0xFF8CBCEB), Color(0xFFF0B47C), Color(0xFF93D19A)
        ),
        heroStart = Color(0xFF3B2E75),
        heroEnd = Color(0xFF1A133B)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp)
    ),
    previewRadiusDp = 20.dp
)

private val MonoInkSpec = ThemeSpec(
    palette = AppThemePalette.MONO_INK,
    lightScheme = lightColorScheme(
        primary = Color(0xFF171717),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE7E5E4),
        onPrimaryContainer = Color(0xFF111111),
        secondary = Color(0xFF44403C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECEAE8),
        onSecondaryContainer = Color(0xFF1C1917),
        tertiary = Color(0xFFC2410C),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE7DB),
        onTertiaryContainer = Color(0xFF4A1803),
        background = Color(0xFFFAFAFA),
        onBackground = Color(0xFF111111),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFF0EFED),
        onSurfaceVariant = Color(0xFF525252),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F4F4),
        surfaceContainer = Color(0xFFEDEDED),
        surfaceContainerHigh = Color(0xFFE5E5E5),
        outline = Color(0xFF262626),
        outlineVariant = Color(0xFFD4D4D4),
        error = Color(0xFFB91C1C),
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF450A0A)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFF5F5F5),
        onPrimary = Color(0xFF121212),
        primaryContainer = Color(0xFF2B2B2B),
        onPrimaryContainer = Color(0xFFF5F5F5),
        secondary = Color(0xFFD4D4D4),
        onSecondary = Color(0xFF1A1A1A),
        secondaryContainer = Color(0xFF2A2A2A),
        onSecondaryContainer = Color(0xFFF0F0F0),
        tertiary = Color(0xFFFB923C),
        onTertiary = Color(0xFF431407),
        tertiaryContainer = Color(0xFF5C2209),
        onTertiaryContainer = Color(0xFFFFE5D0),
        background = Color(0xFF0A0A0A),
        onBackground = Color(0xFFF5F5F5),
        surface = Color(0xFF141414),
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = Color(0xFF212121),
        onSurfaceVariant = Color(0xFFA3A3A3),
        surfaceContainerLowest = Color(0xFF050505),
        surfaceContainerLow = Color(0xFF141414),
        surfaceContainer = Color(0xFF1C1C1C),
        surfaceContainerHigh = Color(0xFF262626),
        outline = Color(0xFF525252),
        outlineVariant = Color(0xFF2B2B2B),
        error = Color(0xFFFCA5A5),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D),
        onErrorContainer = Color(0xFFFEE2E2)
    ),
    lightStudy = StudyColors(
        knownContent = Color(0xFF166534),
        knownContainer = Color(0xFFDCFCE7),
        reviewContent = Color(0xFFC2410C),
        reviewContainer = Color(0xFFFFEDD5),
        cardBorder = Color(0xFF262626),
        cardBorderWidth = 1.25.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFF171717), Color(0xFFC2410C), Color(0xFF0F4C81),
            Color(0xFF166534), Color(0xFF6B21A8), Color(0xFF854D0E)
        ),
        heroStart = Color(0xFF1A1A1A),
        heroEnd = Color(0xFF050505)
    ),
    darkStudy = StudyColors(
        knownContent = Color(0xFF86EFAC),
        knownContainer = Color(0xFF14532D),
        reviewContent = Color(0xFFFDBA74),
        reviewContainer = Color(0xFF5C240B),
        cardBorder = Color(0xFF474747),
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        branchColors = listOf(
            Color(0xFFF5F5F5), Color(0xFFFB923C), Color(0xFF60A5FA),
            Color(0xFF4ADE80), Color(0xFFC084FC), Color(0xFFFACC15)
        ),
        heroStart = Color(0xFF272727),
        heroEnd = Color(0xFF111111)
    ),
    shapes = Shapes(
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(8.dp),
        extraLarge = RoundedCornerShape(10.dp)
    ),
    displayFont = CairoDisplayFont,
    bodyFont = IbmPlexArabicFont,
    tightHeadlines = true,
    previewRadiusDp = 4.dp
)

val AllThemeSpecs: List<ThemeSpec> = listOf(
    AcademicTealSpec,
    ParchmentScholarSpec,
    OceanFocusSpec,
    BotanicalSageSpec,
    RoyalIndigoSpec,
    MonoInkSpec
)

fun themeSpecFor(palette: AppThemePalette): ThemeSpec =
    AllThemeSpecs.firstOrNull { it.palette == palette } ?: AcademicTealSpec

val LocalStudyColors = staticCompositionLocalOf { AcademicTealSpec.lightStudy }
val LocalThemeSpec = staticCompositionLocalOf { AcademicTealSpec }

val AppShapes = AcademicTealSpec.shapes

@Composable
fun BataqatiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: AppThemePalette = AppThemePalette.ACADEMIC_TEAL,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val spec = themeSpecFor(themePalette)
    val colors = if (darkTheme) spec.darkScheme else spec.lightScheme
    val studyColors = if (darkTheme) spec.darkStudy else spec.lightStudy

    CompositionLocalProvider(
        LocalStudyColors provides studyColors,
        LocalThemeSpec provides spec
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = buildAppTypography(
                scale = textScale,
                displayFont = spec.displayFont,
                bodyFont = spec.bodyFont,
                tightHeadlines = spec.tightHeadlines
            ),
            shapes = spec.shapes,
            content = content
        )
    }
}
