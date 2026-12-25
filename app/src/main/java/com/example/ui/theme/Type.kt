package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val CairoDisplayFont = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val IbmPlexArabicFont = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

fun buildAppTypography(
    scale: Float = 1.0f,
    displayFont: FontFamily = CairoDisplayFont,
    bodyFont: FontFamily = IbmPlexArabicFont,
    tightHeadlines: Boolean = false
): Typography {
    val s = scale.coerceIn(0.85f, 1.35f)
    val headWeight = if (tightHeadlines) FontWeight.Bold else FontWeight.SemiBold
    val letterSp = if (tightHeadlines) (-0.3).sp else 0.sp
    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28 * s).sp,
            lineHeight = (38 * s).sp,
            letterSpacing = letterSp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (23 * s).sp,
            lineHeight = (32 * s).sp,
            letterSpacing = letterSp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = headWeight,
            fontSize = (20 * s).sp,
            lineHeight = (29 * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = headWeight,
            fontSize = (18 * s).sp,
            lineHeight = (26 * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16 * s).sp,
            lineHeight = (24 * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (14 * s).sp,
            lineHeight = (21 * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (16 * s).sp,
            lineHeight = (26 * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (14 * s).sp,
            lineHeight = (22 * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (12.5 * s).sp,
            lineHeight = (18 * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14 * s).sp,
            lineHeight = (20 * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (12.5 * s).sp,
            lineHeight = (17 * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * s).sp,
            lineHeight = (15 * s).sp
        )
    )
}
