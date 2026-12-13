package com.aprifinance.app.core.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import com.aprifinance.app.core.model.ThemeMode

@Immutable
data class ApriExtendedColors(
  val isDark: Boolean = false,
  val income: Color = IncomeEmeraldLight,
  val expense: Color = ExpenseCoralLight,
  val transfer: Color = TransferBlueLight,
  val cardSurface: Color = SurfaceContainerLight,
  val cardBorder: Color = OutlineLight,
  val heroStart: Color = HeroObsidianStart,
  val heroMid: Color = HeroObsidianMid,
  val heroEnd: Color = HeroObsidianEnd,
  val heroGlow: Color = HeroCopperGlowLight,
  val dockBackground: Color = DockBgLight,
  val dockBorder: Color = DockBorderLight,
  val copperGradientStart: Color = Color(0xFFE06D2B),
  val copperGradientEnd: Color = Color(0xFFC24914),
)

val LocalApriColors = staticCompositionLocalOf { ApriExtendedColors() }

private val LightColors = lightColorScheme(
  primary = ApricotPrimaryLight,
  onPrimary = ApricotOnPrimaryLight,
  primaryContainer = ApricotPrimaryContainerLight,
  onPrimaryContainer = ApricotOnPrimaryContainerLight,
  secondary = SlateSecondaryLight,
  onSecondary = SlateOnSecondaryLight,
  secondaryContainer = SlateSecondaryContainerLight,
  onSecondaryContainer = SlateOnSecondaryContainerLight,
  background = BackgroundLight,
  onBackground = OnSurfaceLight,
  surface = SurfaceLight,
  onSurface = OnSurfaceLight,
  surfaceVariant = SurfaceContainerHighLight,
  onSurfaceVariant = OnSurfaceVariantLight,
  surfaceContainer = SurfaceContainerLight,
  surfaceContainerHigh = SurfaceContainerHighLight,
  outline = OutlineLight,
  outlineVariant = OutlineLight,
)

private val DarkColors = darkColorScheme(
  primary = ApricotPrimaryDark,
  onPrimary = ApricotOnPrimaryDark,
  primaryContainer = ApricotPrimaryContainerDark,
  onPrimaryContainer = ApricotOnPrimaryContainerDark,
  secondary = SlateSecondaryDark,
  onSecondary = SlateOnSecondaryDark,
  secondaryContainer = SlateSecondaryContainerDark,
  onSecondaryContainer = SlateOnSecondaryContainerDark,
  background = BackgroundDark,
  onBackground = OnSurfaceDark,
  surface = SurfaceDark,
  onSurface = OnSurfaceDark,
  surfaceVariant = SurfaceContainerHighDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  surfaceContainer = SurfaceContainerDark,
  surfaceContainerHigh = SurfaceContainerHighDark,
  outline = OutlineDark,
  outlineVariant = OutlineDark,
)

@Composable
fun ApriFinanceTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowInsetsControllerCompat(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  val extendedColors = if (isDark) {
    ApriExtendedColors(
      isDark = true,
      income = IncomeEmeraldDark,
      expense = ExpenseCoralDark,
      transfer = TransferBlueDark,
      cardSurface = SurfaceContainerDark,
      cardBorder = OutlineDark,
      heroStart = HeroObsidianStart,
      heroMid = HeroObsidianMid,
      heroEnd = HeroObsidianEnd,
      heroGlow = HeroCopperGlowDark,
      dockBackground = DockBgDark,
      dockBorder = DockBorderDark,
      copperGradientStart = Color(0xFFF39C6B),
      copperGradientEnd = Color(0xFFD45A1A),
    )
  } else {
    ApriExtendedColors(
      isDark = false,
      income = IncomeEmeraldLight,
      expense = ExpenseCoralLight,
      transfer = TransferBlueLight,
      cardSurface = SurfaceContainerLight,
      cardBorder = OutlineLight,
      heroStart = HeroObsidianStart,
      heroMid = HeroObsidianMid,
      heroEnd = HeroObsidianEnd,
      heroGlow = HeroCopperGlowLight,
      dockBackground = DockBgLight,
      dockBorder = DockBorderLight,
      copperGradientStart = Color(0xFFE06D2B),
      copperGradientEnd = Color(0xFFC24914),
    )
  }

  CompositionLocalProvider(LocalApriColors provides extendedColors) {
    MaterialTheme(
      colorScheme = if (isDark) DarkColors else LightColors,
      typography = ApriTypography,
      content = content,
    )
  }
}
