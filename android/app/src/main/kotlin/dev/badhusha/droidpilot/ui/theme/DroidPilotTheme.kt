// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class SemanticColors(
    val border: Color,
    val borderStrong: Color,
    val telemetry: Color,
    val telemetryContainer: Color,
    val verified: Color,
    val verifiedContainer: Color,
    val approval: Color,
    val approvalContainer: Color,
    val blocked: Color,
    val blockedContainer: Color,
    val textMuted: Color,
)

private val DarkSemantic = SemanticColors(
    border = DroidPilotDarkTokens.Border,
    borderStrong = DroidPilotDarkTokens.BorderStrong,
    telemetry = DroidPilotDarkTokens.Telemetry,
    telemetryContainer = DroidPilotDarkTokens.TelemetryContainer,
    verified = DroidPilotDarkTokens.Verified,
    verifiedContainer = DroidPilotDarkTokens.VerifiedContainer,
    approval = DroidPilotDarkTokens.Approval,
    approvalContainer = DroidPilotDarkTokens.ApprovalContainer,
    blocked = DroidPilotDarkTokens.Blocked,
    blockedContainer = DroidPilotDarkTokens.BlockedContainer,
    textMuted = DroidPilotDarkTokens.TextMuted,
)

private val LightSemantic = SemanticColors(
    border = DroidPilotLightTokens.Border,
    borderStrong = DroidPilotLightTokens.BorderStrong,
    telemetry = DroidPilotLightTokens.Telemetry,
    telemetryContainer = DroidPilotLightTokens.TelemetryContainer,
    verified = DroidPilotLightTokens.Verified,
    verifiedContainer = DroidPilotLightTokens.VerifiedContainer,
    approval = DroidPilotLightTokens.Approval,
    approvalContainer = DroidPilotLightTokens.ApprovalContainer,
    blocked = DroidPilotLightTokens.Blocked,
    blockedContainer = DroidPilotLightTokens.BlockedContainer,
    textMuted = DroidPilotLightTokens.TextMuted,
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemantic }

private val DarkScheme = darkColorScheme(
    primary = DroidPilotDarkTokens.Primary,
    onPrimary = DroidPilotDarkTokens.OnPrimary,
    primaryContainer = DroidPilotDarkTokens.PrimaryContainer,
    background = DroidPilotDarkTokens.Canvas,
    surface = DroidPilotDarkTokens.Surface,
    surfaceVariant = DroidPilotDarkTokens.SurfaceElevated,
    onBackground = DroidPilotDarkTokens.TextPrimary,
    onSurface = DroidPilotDarkTokens.TextPrimary,
    onSurfaceVariant = DroidPilotDarkTokens.TextSecondary,
    error = DroidPilotDarkTokens.Blocked,
    outline = DroidPilotDarkTokens.Border,
)

private val LightScheme = lightColorScheme(
    primary = DroidPilotLightTokens.Primary,
    onPrimary = DroidPilotLightTokens.OnPrimary,
    primaryContainer = DroidPilotLightTokens.PrimaryContainer,
    background = DroidPilotLightTokens.Canvas,
    surface = DroidPilotLightTokens.Surface,
    surfaceVariant = DroidPilotLightTokens.SurfaceElevated,
    onBackground = DroidPilotLightTokens.TextPrimary,
    onSurface = DroidPilotLightTokens.TextPrimary,
    onSurfaceVariant = DroidPilotLightTokens.TextSecondary,
    error = DroidPilotLightTokens.Blocked,
    outline = DroidPilotLightTokens.Border,
)

private val InstrumentTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp),
)

@Composable
fun DroidPilotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkScheme else LightScheme
    val semantic = if (darkTheme) DarkSemantic else LightSemantic
    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = colors,
            typography = InstrumentTypography,
            content = content,
        )
    }
}
