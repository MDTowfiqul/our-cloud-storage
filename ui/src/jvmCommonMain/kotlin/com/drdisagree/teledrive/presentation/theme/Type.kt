package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.plus_jakarta_sans_bold
import com.drdisagree.teledrive.resources.plus_jakarta_sans_extrabold
import com.drdisagree.teledrive.resources.plus_jakarta_sans_medium
import com.drdisagree.teledrive.resources.plus_jakarta_sans_regular
import com.drdisagree.teledrive.resources.plus_jakarta_sans_semibold
import org.jetbrains.compose.resources.Font

private const val SCALE = 0.95f

private fun TextUnit.scaled(): TextUnit = if (isSpecified) this * SCALE else this

private fun TextStyle.scaled(family: FontFamily): TextStyle = copy(
    fontFamily = family,
    fontSize = fontSize.scaled(),
    lineHeight = lineHeight.scaled(),
    // Tabular figures everywhere: storage and transfer numbers update in
    // place instead of jittering as digit widths change.
    fontFeatureSettings = "tnum"
)

/** Plus Jakarta Sans (SIL OFL 1.1, tokotype/PlusJakartaSans) — Telistore-style type. */
@Composable
private fun jakartaFamily(): FontFamily = FontFamily(
    Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(Res.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(Res.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun teleDriveTypography(): Typography {
    val family = jakartaFamily()
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.scaled(family),
        displayLargeEmphasized = base.displayLargeEmphasized.scaled(family),
        displayMedium = base.displayMedium.scaled(family),
        displayMediumEmphasized = base.displayMediumEmphasized.scaled(family),
        displaySmall = base.displaySmall.scaled(family),
        displaySmallEmphasized = base.displaySmallEmphasized.scaled(family),
        headlineLarge = base.headlineLarge.scaled(family),
        headlineLargeEmphasized = base.headlineLargeEmphasized.scaled(family),
        headlineMedium = base.headlineMedium.scaled(family),
        headlineMediumEmphasized = base.headlineMediumEmphasized.scaled(family),
        headlineSmall = base.headlineSmall.scaled(family),
        headlineSmallEmphasized = base.headlineSmallEmphasized.scaled(family),
        titleLarge = base.titleLarge.scaled(family),
        titleLargeEmphasized = base.titleLargeEmphasized.scaled(family),
        titleMedium = base.titleMedium.scaled(family),
        titleMediumEmphasized = base.titleMediumEmphasized.scaled(family),
        titleSmall = base.titleSmall.scaled(family),
        titleSmallEmphasized = base.titleSmallEmphasized.scaled(family),
        bodyLarge = base.bodyLarge.scaled(family),
        bodyLargeEmphasized = base.bodyLargeEmphasized.scaled(family),
        bodyMedium = base.bodyMedium.scaled(family),
        bodyMediumEmphasized = base.bodyMediumEmphasized.scaled(family),
        bodySmall = base.bodySmall.scaled(family),
        bodySmallEmphasized = base.bodySmallEmphasized.scaled(family),
        labelLarge = base.labelLarge.scaled(family),
        labelLargeEmphasized = base.labelLargeEmphasized.scaled(family),
        labelMedium = base.labelMedium.scaled(family),
        labelMediumEmphasized = base.labelMediumEmphasized.scaled(family),
        labelSmall = base.labelSmall.scaled(family),
        labelSmallEmphasized = base.labelSmallEmphasized.scaled(family)
    )
}
