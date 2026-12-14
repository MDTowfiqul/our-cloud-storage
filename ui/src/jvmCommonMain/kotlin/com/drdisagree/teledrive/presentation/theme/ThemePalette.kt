package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.drdisagree.teledrive.domain.model.ThemeColor

/**
 * Hand-authored complete Material 3 schemes for the five app themes, light and
 * dark. No dynamic/Material You colors: a theme looks the same on every device.
 *
 * Contrast (WCAG, onPrimary/primary and onSurface/surface):
 * Monochrome 19.80/19.80 light, 21.00/19.80 dark; Ocean 5.93/17.70, 7.29/18.02;
 * Sunset 5.18/17.82, 6.79/17.34; Violet 7.10/18.05, 5.75/17.38.
 * Emerald: Towfiqul chose readability over the exact brand green in light
 * mode, so light primary is darkened #069A51 -> #057A40 (white onPrimary
 * 5.43:1, AA small text). Dark keeps #069A51 primary (5.75:1 on black as a
 * foreground) with near-black onPrimary #0B1510 (5.09:1) instead of white
 * (3.65:1); onSurface/surface is 18.60 light, 20.11 dark.
 */
fun ThemeColor.colorScheme(darkTheme: Boolean): ColorScheme = when (this) {
    ThemeColor.MONOCHROME -> if (darkTheme) MonochromeDark else MonochromeLight
    ThemeColor.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
    ThemeColor.OCEAN -> if (darkTheme) OceanDark else OceanLight
    ThemeColor.SUNSET -> if (darkTheme) SunsetDark else SunsetLight
    ThemeColor.VIOLET -> if (darkTheme) VioletDark else VioletLight
}

/** Representative swatch color (the light primary) for picker previews. */
val ThemeColor.seedColor: Color
    get() = colorScheme(darkTheme = false).primary

private val MonochromeLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF0A0A0A), onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E8E8), onPrimaryContainer = Color(0xFF0A0A0A),
    inversePrimary = Color.White, secondary = Color(0xFF444444),
    onSecondary = Color.White, secondaryContainer = Color(0xFFECECEC),
    onSecondaryContainer = Color(0xFF1A1A1A), tertiary = Color(0xFF666666),
    onTertiary = Color.White, tertiaryContainer = Color(0xFFF0F0F0),
    onTertiaryContainer = Color(0xFF1A1A1A), background = Color.White,
    onBackground = Color(0xFF0A0A0A), surface = Color.White,
    onSurface = Color(0xFF0A0A0A), surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF555555), surfaceTint = Color(0xFF0A0A0A),
    inverseSurface = Color(0xFF0A0A0A), inverseOnSurface = Color.White,
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFFBDBDBD), outlineVariant = Color(0xFFE0E0E0),
    scrim = Color.Black, surfaceBright = Color.White,
    surfaceDim = Color(0xFFF2F2F2), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA), surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFEEEEEE), surfaceContainerHighest = Color(0xFFE6E6E6),
    primaryFixed = Color(0xFFE8E8E8), primaryFixedDim = Color(0xFFE8E8E8),
    onPrimaryFixed = Color(0xFF0A0A0A), onPrimaryFixedVariant = Color(0xFF0A0A0A),
    secondaryFixed = Color(0xFFECECEC), secondaryFixedDim = Color(0xFFECECEC),
    onSecondaryFixed = Color(0xFF1A1A1A), onSecondaryFixedVariant = Color(0xFF444444),
    tertiaryFixed = Color(0xFFF0F0F0), tertiaryFixedDim = Color(0xFFF0F0F0),
    onTertiaryFixed = Color(0xFF1A1A1A), onTertiaryFixedVariant = Color(0xFF666666)
)

private val MonochromeDark: ColorScheme = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF2C2C2C), onPrimaryContainer = Color.White,
    inversePrimary = Color.Black, secondary = Color(0xFFCCCCCC),
    onSecondary = Color.Black, secondaryContainer = Color(0xFF262626),
    onSecondaryContainer = Color(0xFFF0F0F0), tertiary = Color(0xFFAAAAAA),
    onTertiary = Color.Black, tertiaryContainer = Color(0xFF222222),
    onTertiaryContainer = Color(0xFFF0F0F0), background = Color.Black,
    onBackground = Color.White, surface = Color(0xFF0A0A0A),
    onSurface = Color.White, surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFB0B0B0), surfaceTint = Color.White,
    inverseSurface = Color.White, inverseOnSurface = Color.Black,
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF555555), outlineVariant = Color(0xFF333333),
    scrim = Color.Black, surfaceBright = Color(0xFF2C2C2C),
    surfaceDim = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF141414), surfaceContainer = Color(0xFF1C1C1C),
    surfaceContainerHigh = Color(0xFF242424), surfaceContainerHighest = Color(0xFF2C2C2C),
    primaryFixed = Color(0xFFE8E8E8), primaryFixedDim = Color(0xFFE8E8E8),
    onPrimaryFixed = Color(0xFF0A0A0A), onPrimaryFixedVariant = Color(0xFF0A0A0A),
    secondaryFixed = Color(0xFFECECEC), secondaryFixedDim = Color(0xFFECECEC),
    onSecondaryFixed = Color(0xFF1A1A1A), onSecondaryFixedVariant = Color(0xFF444444),
    tertiaryFixed = Color(0xFFF0F0F0), tertiaryFixedDim = Color(0xFFF0F0F0),
    onTertiaryFixed = Color(0xFF1A1A1A), onTertiaryFixedVariant = Color(0xFF666666)
)

private val EmeraldLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF057A40), onPrimary = Color.White,
    primaryContainer = Color(0xFFB9EBCF), onPrimaryContainer = Color(0xFF053B21),
    inversePrimary = Color(0xFF34D399), secondary = Color(0xFF0F766E),
    onSecondary = Color.White, secondaryContainer = Color(0xFFC7EDE6),
    onSecondaryContainer = Color(0xFF063F39), tertiary = Color(0xFF4D7C0F),
    onTertiary = Color.White, tertiaryContainer = Color(0xFFE3F2C2),
    onTertiaryContainer = Color(0xFF2E4A08), background = Color.White,
    onBackground = Color(0xFF0B1510), surface = Color.White,
    onSurface = Color(0xFF0B1510), surfaceVariant = Color(0xFFE6EDE9),
    onSurfaceVariant = Color(0xFF43534A), surfaceTint = Color(0xFF057A40),
    inverseSurface = Color(0xFF12211A), inverseOnSurface = Color(0xFFEAF5EE),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8A9A90), outlineVariant = Color(0xFFD6DEDA),
    scrim = Color.Black, surfaceBright = Color.White,
    surfaceDim = Color(0xFFE4EAE6), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F8F7), surfaceContainer = Color(0xFFEFF3F0),
    surfaceContainerHigh = Color(0xFFE8EDEA), surfaceContainerHighest = Color(0xFFE0E7E2),
    primaryFixed = Color(0xFFB9EBCF), primaryFixedDim = Color(0xFFB9EBCF),
    onPrimaryFixed = Color(0xFF053B21), onPrimaryFixedVariant = Color(0xFF057A40),
    secondaryFixed = Color(0xFFC7EDE6), secondaryFixedDim = Color(0xFFC7EDE6),
    onSecondaryFixed = Color(0xFF063F39), onSecondaryFixedVariant = Color(0xFF0F766E),
    tertiaryFixed = Color(0xFFE3F2C2), tertiaryFixedDim = Color(0xFFE3F2C2),
    onTertiaryFixed = Color(0xFF2E4A08), onTertiaryFixedVariant = Color(0xFF4D7C0F)
)

private val EmeraldDark: ColorScheme = darkColorScheme(
    primary = Color(0xFF069A51), onPrimary = Color(0xFF0B1510),
    primaryContainer = Color(0xFF0B4A2B), onPrimaryContainer = Color(0xFFC9F2DC),
    inversePrimary = Color(0xFF057A40), secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF04241A), secondaryContainer = Color(0xFF0C4A3A),
    onSecondaryContainer = Color(0xFFC7EDE6), tertiary = Color(0xFFA3E635),
    onTertiary = Color(0xFF243306), tertiaryContainer = Color(0xFF3A520E),
    onTertiaryContainer = Color(0xFFE3F2C2), background = Color.Black,
    onBackground = Color.White, surface = Color(0xFF050807),
    onSurface = Color.White, surfaceVariant = Color(0xFF1C2420),
    onSurfaceVariant = Color(0xFFB9C6BE), surfaceTint = Color(0xFF069A51),
    inverseSurface = Color.White, inverseOnSurface = Color(0xFF0B1510),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF5C6B62), outlineVariant = Color(0xFF2A332E),
    scrim = Color.Black, surfaceBright = Color(0xFF242E28),
    surfaceDim = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0D120F), surfaceContainer = Color(0xFF141A16),
    surfaceContainerHigh = Color(0xFF1C2420), surfaceContainerHighest = Color(0xFF242E28),
    primaryFixed = Color(0xFFB9EBCF), primaryFixedDim = Color(0xFFB9EBCF),
    onPrimaryFixed = Color(0xFF053B21), onPrimaryFixedVariant = Color(0xFF069A51),
    secondaryFixed = Color(0xFFC7EDE6), secondaryFixedDim = Color(0xFFC7EDE6),
    onSecondaryFixed = Color(0xFF063F39), onSecondaryFixedVariant = Color(0xFF0F766E),
    tertiaryFixed = Color(0xFFE3F2C2), tertiaryFixedDim = Color(0xFFE3F2C2),
    onTertiaryFixed = Color(0xFF2E4A08), onTertiaryFixedVariant = Color(0xFF4D7C0F)
)

private val OceanLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF0369A1), onPrimary = Color.White,
    primaryContainer = Color(0xFFCCE9F7), onPrimaryContainer = Color(0xFF0A3550),
    inversePrimary = Color(0xFF38BDF8), secondary = Color(0xFF0F766E),
    onSecondary = Color.White, secondaryContainer = Color(0xFFC7EDE6),
    onSecondaryContainer = Color(0xFF063F39), tertiary = Color(0xFF2563EB),
    onTertiary = Color.White, tertiaryContainer = Color(0xFFD6E4FD),
    onTertiaryContainer = Color(0xFF173A7A), background = Color(0xFFF4F9FB),
    onBackground = Color(0xFF0A1A24), surface = Color.White,
    onSurface = Color(0xFF0A1A24), surfaceVariant = Color(0xFFE1ECF1),
    onSurfaceVariant = Color(0xFF41565F), surfaceTint = Color(0xFF0369A1),
    inverseSurface = Color(0xFF0E2431), inverseOnSurface = Color(0xFFE6F2F8),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8496A1), outlineVariant = Color(0xFFD2DEE4),
    scrim = Color.Black, surfaceBright = Color.White,
    surfaceDim = Color(0xFFE2EBEF), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F7F9), surfaceContainer = Color(0xFFEAF2F5),
    surfaceContainerHigh = Color(0xFFE1EBEF), surfaceContainerHighest = Color(0xFFD8E4EA),
    primaryFixed = Color(0xFFCCE9F7), primaryFixedDim = Color(0xFFCCE9F7),
    onPrimaryFixed = Color(0xFF0A3550), onPrimaryFixedVariant = Color(0xFF0369A1),
    secondaryFixed = Color(0xFFC7EDE6), secondaryFixedDim = Color(0xFFC7EDE6),
    onSecondaryFixed = Color(0xFF063F39), onSecondaryFixedVariant = Color(0xFF0F766E),
    tertiaryFixed = Color(0xFFD6E4FD), tertiaryFixedDim = Color(0xFFD6E4FD),
    onTertiaryFixed = Color(0xFF173A7A), onTertiaryFixedVariant = Color(0xFF2563EB)
)

private val OceanDark: ColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8), onPrimary = Color(0xFF04263B),
    primaryContainer = Color(0xFF0B4A6B), onPrimaryContainer = Color(0xFFCCE9F7),
    inversePrimary = Color(0xFF0369A1), secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF04332D), secondaryContainer = Color(0xFF0C4A42),
    onSecondaryContainer = Color(0xFFC7EDE6), tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF12315E), tertiaryContainer = Color(0xFF1E3E73),
    onTertiaryContainer = Color(0xFFD6E4FD), background = Color(0xFF02090E),
    onBackground = Color(0xFFF2F8FB), surface = Color(0xFF060F16),
    onSurface = Color(0xFFF2F8FB), surfaceVariant = Color(0xFF1A2A34),
    onSurfaceVariant = Color(0xFFB4C6D0), surfaceTint = Color(0xFF38BDF8),
    inverseSurface = Color(0xFFF2F8FB), inverseOnSurface = Color(0xFF0A1A24),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF5A6E7A), outlineVariant = Color(0xFF27363F),
    scrim = Color.Black, surfaceBright = Color(0xFF26363F),
    surfaceDim = Color(0xFF02090E), surfaceContainerLowest = Color(0xFF01070B),
    surfaceContainerLow = Color(0xFF0A161E), surfaceContainer = Color(0xFF101E27),
    surfaceContainerHigh = Color(0xFF182832), surfaceContainerHighest = Color(0xFF21343F),
    primaryFixed = Color(0xFFCCE9F7), primaryFixedDim = Color(0xFFCCE9F7),
    onPrimaryFixed = Color(0xFF0A3550), onPrimaryFixedVariant = Color(0xFF0369A1),
    secondaryFixed = Color(0xFFC7EDE6), secondaryFixedDim = Color(0xFFC7EDE6),
    onSecondaryFixed = Color(0xFF063F39), onSecondaryFixedVariant = Color(0xFF0F766E),
    tertiaryFixed = Color(0xFFD6E4FD), tertiaryFixedDim = Color(0xFFD6E4FD),
    onTertiaryFixed = Color(0xFF173A7A), onTertiaryFixedVariant = Color(0xFF2563EB)
)

private val SunsetLight: ColorScheme = lightColorScheme(
    primary = Color(0xFFC2410C), onPrimary = Color.White,
    primaryContainer = Color(0xFFFBD9C2), onPrimaryContainer = Color(0xFF5C2408),
    inversePrimary = Color(0xFFFB923C), secondary = Color(0xFFB45309),
    onSecondary = Color.White, secondaryContainer = Color(0xFFFBE8C8),
    onSecondaryContainer = Color(0xFF573006), tertiary = Color(0xFF9D174D),
    onTertiary = Color.White, tertiaryContainer = Color(0xFFFBDCE9),
    onTertiaryContainer = Color(0xFF5C0E2E), background = Color(0xFFFFF9F4),
    onBackground = Color(0xFF241408), surface = Color.White,
    onSurface = Color(0xFF241408), surfaceVariant = Color(0xFFF2E4D8),
    onSurfaceVariant = Color(0xFF5F4A3A), surfaceTint = Color(0xFFC2410C),
    inverseSurface = Color(0xFF2E1A0C), inverseOnSurface = Color(0xFFFBEFE4),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFFA08A78), outlineVariant = Color(0xFFE3D5C8),
    scrim = Color.Black, surfaceBright = Color.White,
    surfaceDim = Color(0xFFF3E6DA), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDF5EE), surfaceContainer = Color(0xFFF9EDE2),
    surfaceContainerHigh = Color(0xFFF3E3D4), surfaceContainerHighest = Color(0xFFECD8C6),
    primaryFixed = Color(0xFFFBD9C2), primaryFixedDim = Color(0xFFFBD9C2),
    onPrimaryFixed = Color(0xFF5C2408), onPrimaryFixedVariant = Color(0xFFC2410C),
    secondaryFixed = Color(0xFFFBE8C8), secondaryFixedDim = Color(0xFFFBE8C8),
    onSecondaryFixed = Color(0xFF573006), onSecondaryFixedVariant = Color(0xFFB45309),
    tertiaryFixed = Color(0xFFFBDCE9), tertiaryFixedDim = Color(0xFFFBDCE9),
    onTertiaryFixed = Color(0xFF5C0E2E), onTertiaryFixedVariant = Color(0xFF9D174D)
)

private val SunsetDark: ColorScheme = darkColorScheme(
    primary = Color(0xFFFB923C), onPrimary = Color(0xFF3D1C04),
    primaryContainer = Color(0xFF6E340A), onPrimaryContainer = Color(0xFFFBE0CF),
    inversePrimary = Color(0xFFC2410C), secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF3A2703), secondaryContainer = Color(0xFF5E4208),
    onSecondaryContainer = Color(0xFFFBE8C8), tertiary = Color(0xFFFDA4AF),
    onTertiary = Color(0xFF4A0E1E), tertiaryContainer = Color(0xFF701A33),
    onTertiaryContainer = Color(0xFFFBDCE9), background = Color(0xFF0E0703),
    onBackground = Color(0xFFFBF2E9), surface = Color(0xFF160D06),
    onSurface = Color(0xFFFBF2E9), surfaceVariant = Color(0xFF2E2015),
    onSurfaceVariant = Color(0xFFD3BCA6), surfaceTint = Color(0xFFFB923C),
    inverseSurface = Color(0xFFFBF2E9), inverseOnSurface = Color(0xFF241408),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF7A6350), outlineVariant = Color(0xFF3A2B1E),
    scrim = Color.Black, surfaceBright = Color(0xFF38281B),
    surfaceDim = Color(0xFF0E0703), surfaceContainerLowest = Color(0xFF0A0502),
    surfaceContainerLow = Color(0xFF1C1209), surfaceContainer = Color(0xFF25180E),
    surfaceContainerHigh = Color(0xFF2F2014), surfaceContainerHighest = Color(0xFF3A291A),
    primaryFixed = Color(0xFFFBD9C2), primaryFixedDim = Color(0xFFFBD9C2),
    onPrimaryFixed = Color(0xFF5C2408), onPrimaryFixedVariant = Color(0xFFC2410C),
    secondaryFixed = Color(0xFFFBE8C8), secondaryFixedDim = Color(0xFFFBE8C8),
    onSecondaryFixed = Color(0xFF573006), onSecondaryFixedVariant = Color(0xFFB45309),
    tertiaryFixed = Color(0xFFFBDCE9), tertiaryFixedDim = Color(0xFFFBDCE9),
    onTertiaryFixed = Color(0xFF5C0E2E), onTertiaryFixedVariant = Color(0xFF9D174D)
)

private val VioletLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF6D28D9), onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DBFB), onPrimaryContainer = Color(0xFF35106E),
    inversePrimary = Color(0xFFA78BFA), secondary = Color(0xFF4338CA),
    onSecondary = Color.White, secondaryContainer = Color(0xFFDCD9F9),
    onSecondaryContainer = Color(0xFF221B66), tertiary = Color(0xFFA21CAF),
    onTertiary = Color.White, tertiaryContainer = Color(0xFFF8D7F5),
    onTertiaryContainer = Color(0xFF5A0F60), background = Color(0xFFFAF8FE),
    onBackground = Color(0xFF1B1030), surface = Color.White,
    onSurface = Color(0xFF1B1030), surfaceVariant = Color(0xFFE9E3F4),
    onSurfaceVariant = Color(0xFF524A66), surfaceTint = Color(0xFF6D28D9),
    inverseSurface = Color(0xFF251845), inverseOnSurface = Color(0xFFF0EAFB),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF9389A8), outlineVariant = Color(0xFFDCD4EA),
    scrim = Color.Black, surfaceBright = Color.White,
    surfaceDim = Color(0xFFE9E3F4), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2FC), surfaceContainer = Color(0xFFF0EAF8),
    surfaceContainerHigh = Color(0xFFE8E0F3), surfaceContainerHighest = Color(0xFFE0D5EE),
    primaryFixed = Color(0xFFE6DBFB), primaryFixedDim = Color(0xFFE6DBFB),
    onPrimaryFixed = Color(0xFF35106E), onPrimaryFixedVariant = Color(0xFF6D28D9),
    secondaryFixed = Color(0xFFDCD9F9), secondaryFixedDim = Color(0xFFDCD9F9),
    onSecondaryFixed = Color(0xFF221B66), onSecondaryFixedVariant = Color(0xFF4338CA),
    tertiaryFixed = Color(0xFFF8D7F5), tertiaryFixedDim = Color(0xFFF8D7F5),
    onTertiaryFixed = Color(0xFF5A0F60), onTertiaryFixedVariant = Color(0xFFA21CAF)
)

private val VioletDark: ColorScheme = darkColorScheme(
    primary = Color(0xFFA78BFA), onPrimary = Color(0xFF2A1060),
    primaryContainer = Color(0xFF4A2796), onPrimaryContainer = Color(0xFFE6DBFB),
    inversePrimary = Color(0xFF6D28D9), secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF2A1F66), secondaryContainer = Color(0xFF37308A),
    onSecondaryContainer = Color(0xFFDCD9F9), tertiary = Color(0xFFF0ABFC),
    onTertiary = Color(0xFF4D0A54), tertiaryContainer = Color(0xFF701A7A),
    onTertiaryContainer = Color(0xFFF8D7F5), background = Color(0xFF08050F),
    onBackground = Color(0xFFF4F0FC), surface = Color(0xFF0E0A1A),
    onSurface = Color(0xFFF4F0FC), surfaceVariant = Color(0xFF251E38),
    onSurfaceVariant = Color(0xFFC6BCD9), surfaceTint = Color(0xFFA78BFA),
    inverseSurface = Color(0xFFF4F0FC), inverseOnSurface = Color(0xFF1B1030),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF6E6488), outlineVariant = Color(0xFF322A48),
    scrim = Color.Black, surfaceBright = Color(0xFF322A48),
    surfaceDim = Color(0xFF08050F), surfaceContainerLowest = Color(0xFF05030A),
    surfaceContainerLow = Color(0xFF150F24), surfaceContainer = Color(0xFF1C1530),
    surfaceContainerHigh = Color(0xFF251E3D), surfaceContainerHighest = Color(0xFF2E2649),
    primaryFixed = Color(0xFFE6DBFB), primaryFixedDim = Color(0xFFE6DBFB),
    onPrimaryFixed = Color(0xFF35106E), onPrimaryFixedVariant = Color(0xFF6D28D9),
    secondaryFixed = Color(0xFFDCD9F9), secondaryFixedDim = Color(0xFFDCD9F9),
    onSecondaryFixed = Color(0xFF221B66), onSecondaryFixedVariant = Color(0xFF4338CA),
    tertiaryFixed = Color(0xFFF8D7F5), tertiaryFixedDim = Color(0xFFF8D7F5),
    onTertiaryFixed = Color(0xFF5A0F60), onTertiaryFixedVariant = Color(0xFFA21CAF)
)
