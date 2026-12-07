package com.example.appfacturacion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val EsquemaClaro = lightColorScheme(
    primary = AzulPrimario,
    onPrimary = Color.White,
    primaryContainer = AzulInfoFondo,
    onPrimaryContainer = AzulOscuro,
    secondary = AzulPrimarioClaro,
    onSecondary = Color.White,
    secondaryContainer = AzulInfoFondo,
    tertiary = VerdeExito,
    background = FondoSuave,
    onBackground = Color(0xFF1B1C1F),
    surface = Color.White,
    onSurface = Color(0xFF1B1C1F),
    surfaceVariant = Color(0xFFE4E7EE),
    outline = Color(0xFFB9C0CC),
    error = RojoError,
    onError = Color.White,
)

private val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF90B4FF),
    onPrimary = AzulOscuro,
    primaryContainer = Color(0xFF16376B),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFB9C7F5),
    onSecondary = AzulOscuro,
    tertiary = Color(0xFF8BD493),
    background = Color(0xFF101317),
    onBackground = Color(0xFFE2E3E6),
    surface = Color(0xFF171A1F),
    onSurface = Color(0xFFE2E3E6),
    surfaceVariant = Color(0xFF2A2E35),
    outline = Color(0xFF8C939E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val Tipografia = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun AppFacturacionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        content = content,
    )
}
