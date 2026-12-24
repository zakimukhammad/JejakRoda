package com.ezlab.jejakroda.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand Palette — Jejak Roda
val MidnightNavy = Color(0xFF0F172A)
val MidnightNavyContainer = Color(0xFF1E293B)
val DeepNavyBackground = Color(0xFF0B1120)
val DeepNavyCard = Color(0xFF132238)
val DeepNavyElevated = Color(0xFF1E293B)

val LimeGreen = Color(0xFF84CC16)
val LimeGreenBright = Color(0xFFA3E635)
val LimeGreenSubtleLight = Color(0xFFECFCCB)
val LimeGreenOnSubtleLight = Color(0xFF365314)
val LimeGreenSubtleDark = Color(0xFF243414)
val LimeGreenOnSubtleDark = Color(0xFFD9F99D)

val PureWhite = Color(0xFFFFFFFF)
val SoftSlateBackground = Color(0xFFF8FAFC)
val SurfaceElevatedLight = Color(0xFFF1F5F9)
val OffWhiteText = Color(0xFFF8FAFC)
val DarkGrayText = Color(0xFF475569)
val CoolSlateText = Color(0xFF94A3B8)
val MutedSlateText = Color(0xFF64748B)

val BorderSubtleLight = Color(0xFFE2E8F0)
val BorderStrongLight = Color(0xFFCBD5E1)
val BorderSubtleDark = Color(0xFF27364F)
val BorderStrongDark = Color(0xFF3B4D6B)

// Semantic Status Colors — Light Mode
val StatusNormalLight = Color(0xFF15803D)
val StatusNormalContainerLight = Color(0xFFDCFCE7)
val StatusApproachingLight = Color(0xFFB45309)
val StatusApproachingContainerLight = Color(0xFFFEF3C7)
val StatusDueLight = Color(0xFFC2410C)
val StatusDueContainerLight = Color(0xFFFFEDD5)
val StatusOverdueLight = Color(0xFFB91C1C)
val StatusOverdueContainerLight = Color(0xFFFEE2E2)
val StatusInfoLight = Color(0xFF1D4ED8)
val StatusInfoContainerLight = Color(0xFFDBEAFE)

// Semantic Status Colors — Dark Mode
val StatusNormalDark = Color(0xFF4ADE80)
val StatusNormalContainerDark = Color(0xFF122B1E)
val StatusApproachingDark = Color(0xFFFBBF24)
val StatusApproachingContainerDark = Color(0xFF33250E)
val StatusDueDark = Color(0xFFFB923C)
val StatusDueContainerDark = Color(0xFF381E10)
val StatusOverdueDark = Color(0xFFF87171)
val StatusOverdueContainerDark = Color(0xFF3B1518)
val StatusInfoDark = Color(0xFF60A5FA)
val StatusInfoContainerDark = Color(0xFF15253E)

@Immutable
data class JejakRodaExtendedColors(
    val brandAccent: Color,
    val onBrandAccent: Color,
    val brandAccentSubtle: Color,
    val onBrandAccentSubtle: Color,
    val heroContainer: Color,
    val onHeroContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val statusNormal: Color,
    val statusNormalContainer: Color,
    val statusApproaching: Color,
    val statusApproachingContainer: Color,
    val statusDue: Color,
    val statusDueContainer: Color,
    val statusOverdue: Color,
    val statusOverdueContainer: Color,
    val statusInfo: Color,
    val statusInfoContainer: Color
)

val LightExtendedColors = JejakRodaExtendedColors(
    brandAccent = LimeGreen,
    onBrandAccent = MidnightNavy,
    brandAccentSubtle = LimeGreenSubtleLight,
    onBrandAccentSubtle = LimeGreenOnSubtleLight,
    heroContainer = MidnightNavy,
    onHeroContainer = OffWhiteText,
    textPrimary = MidnightNavy,
    textSecondary = DarkGrayText,
    textMuted = MutedSlateText,
    borderSubtle = BorderSubtleLight,
    borderStrong = BorderStrongLight,
    statusNormal = StatusNormalLight,
    statusNormalContainer = StatusNormalContainerLight,
    statusApproaching = StatusApproachingLight,
    statusApproachingContainer = StatusApproachingContainerLight,
    statusDue = StatusDueLight,
    statusDueContainer = StatusDueContainerLight,
    statusOverdue = StatusOverdueLight,
    statusOverdueContainer = StatusOverdueContainerLight,
    statusInfo = StatusInfoLight,
    statusInfoContainer = StatusInfoContainerLight
)

val DarkExtendedColors = JejakRodaExtendedColors(
    brandAccent = LimeGreenBright,
    onBrandAccent = MidnightNavy,
    brandAccentSubtle = LimeGreenSubtleDark,
    onBrandAccentSubtle = LimeGreenOnSubtleDark,
    heroContainer = DeepNavyCard,
    onHeroContainer = OffWhiteText,
    textPrimary = OffWhiteText,
    textSecondary = CoolSlateText,
    textMuted = MutedSlateText,
    borderSubtle = BorderSubtleDark,
    borderStrong = BorderStrongDark,
    statusNormal = StatusNormalDark,
    statusNormalContainer = StatusNormalContainerDark,
    statusApproaching = StatusApproachingDark,
    statusApproachingContainer = StatusApproachingContainerDark,
    statusDue = StatusDueDark,
    statusDueContainer = StatusDueContainerDark,
    statusOverdue = StatusOverdueDark,
    statusOverdueContainer = StatusOverdueContainerDark,
    statusInfo = StatusInfoDark,
    statusInfoContainer = StatusInfoContainerDark
)

val LocalJejakRodaColors = staticCompositionLocalOf { LightExtendedColors }
