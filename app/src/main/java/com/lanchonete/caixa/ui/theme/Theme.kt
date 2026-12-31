package com.lanchonete.caixa.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CaixaColors {
    val BrandRed = Color(0xFFC62828)
    val BrandRedDark = Color(0xFF8E0000)
    val BrandRedSoft = Color(0xFFFFE5E5)

    val BrandOrange = Color(0xFFEF6C00)
    val BrandOrangeSoft = Color(0xFFFFE9D6)

    val CashGreen = Color(0xFF2E7D32)
    val CashGreenDark = Color(0xFF1B5E20)
    val CashGreenSoft = Color(0xFFE3F4E4)

    val AppBackground = Color(0xFFFFF8F2)
    val CardSurface = Color(0xFFFFFFFF)
    val SurfaceWarm = Color(0xFFFFEDE0)
    val SurfaceWarmStrong = Color(0xFFFBE0CE)

    val CodeBadgeAmber = Color(0xFFF9A825)
    val CodeBadgeText = Color(0xFF1F1612)

    val InkPrimary = Color(0xFF1F1612)
    val InkSecondary = Color(0xFF5D4C43)
    val OutlineWarm = Color(0xFFE4CFC1)
    val OutlineStrong = Color(0xFFC9B0A0)

    val DangerRed = Color(0xFFB71C1C)
    val DangerSoft = Color(0xFFFFEBEE)
    val WarningAmberSoft = Color(0xFFFFF3CD)
    val WarningAmberInk = Color(0xFF6A4800)
    val SnackbarDark = Color(0xFF2A1D17)
}

private val LightColorScheme = lightColorScheme(
    primary = CaixaColors.BrandRed,
    onPrimary = Color.White,
    primaryContainer = CaixaColors.BrandRedSoft,
    onPrimaryContainer = CaixaColors.BrandRedDark,
    secondary = CaixaColors.BrandOrange,
    onSecondary = Color.White,
    secondaryContainer = CaixaColors.BrandOrangeSoft,
    onSecondaryContainer = Color(0xFF5C2800),
    tertiary = CaixaColors.CashGreen,
    onTertiary = Color.White,
    tertiaryContainer = CaixaColors.CashGreenSoft,
    onTertiaryContainer = CaixaColors.CashGreenDark,
    background = CaixaColors.AppBackground,
    onBackground = CaixaColors.InkPrimary,
    surface = CaixaColors.CardSurface,
    onSurface = CaixaColors.InkPrimary,
    surfaceVariant = CaixaColors.SurfaceWarm,
    onSurfaceVariant = CaixaColors.InkSecondary,
    outline = CaixaColors.OutlineStrong,
    outlineVariant = CaixaColors.OutlineWarm,
    error = CaixaColors.DangerRed,
    onError = Color.White,
    errorContainer = CaixaColors.DangerSoft,
    onErrorContainer = Color(0xFF7A0C0C)
)

private val CaixaTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = CaixaColors.InkPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        color = CaixaColors.InkPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = CaixaColors.InkPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = CaixaColors.InkPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = CaixaColors.InkPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = CaixaColors.InkSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = CaixaColors.InkSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val CaixaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CaixaLanchoneteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = CaixaTypography,
        shapes = CaixaShapes,
        content = content
    )
}
