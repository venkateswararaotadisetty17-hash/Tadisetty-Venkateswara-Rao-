package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.PresetCategory

// Light Mode — Crisp Paper & Hairline Precision
val LightCanvas = Color(0xFFFAF9F7)
val LightSheet = Color(0xFFFFFFFF)
val LightHeaderBg = Color(0xFFF3F2EE)
val LightSurfaceVariant = Color(0xFFEFEDE8)
val LightInk = Color(0xFF141518)
val LightMutedInk = Color(0xFF5F6572)
val LightGridBorder = Color(0xFFE4E2DC)
val LightPrimary = Color(0xFF2563EB)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDBEAFE)
val LightOnPrimaryContainer = Color(0xFF1E3A8A)
val LightError = Color(0xFFDC2626)

// Dark Mode — Linear Obsidian Precision
val DarkCanvas = Color(0xFF0D0F14)
val DarkSheet = Color(0xFF141820)
val DarkHeaderBg = Color(0xFF1A1F2B)
val DarkSurfaceVariant = Color(0xFF1E2433)
val DarkInk = Color(0xFFF3F4F6)
val DarkMutedInk = Color(0xFF939CAE)
val DarkGridBorder = Color(0xFF272E3E)
val DarkPrimary = Color(0xFF60A5FA)
val DarkOnPrimary = Color(0xFF0A1628)
val DarkPrimaryContainer = Color(0xFF1E3A5F)
val DarkOnPrimaryContainer = Color(0xFFDBEAFE)
val DarkError = Color(0xFFF87171)

@Immutable
data class PillPalette(
    val container: Color,
    val content: Color,
    val accent: Color
)

@Immutable
data class DayGridExtendedColors(
    val sheetSurface: Color,
    val gridHeaderBg: Color,
    val gridBorder: Color,
    val rowCompletedBg: Color,
    val rowAltBg: Color,
    val cellFocusFill: Color,
    val cellFocusBorder: Color,
    val checkboxCheckedBg: Color,
    val checkboxUncheckedBorder: Color,
    val progressLow: Color,
    val progressMid: Color,
    val progressHigh: Color,
    val progressTrack: Color,
    val reminderBannerBg: Color,
    val reminderBannerBorder: Color,
    val reminderBannerAccent: Color,
    val notifActiveBg: Color,
    val notifActiveContent: Color,
    val categoryStudy: PillPalette,
    val categoryCoding: PillPalette,
    val categoryGym: PillPalette,
    val categoryPersonal: PillPalette,
    val categoryRoutine: PillPalette,
    val categoryDefault: PillPalette
) {
    fun categoryPalette(category: String): PillPalette = when (PresetCategory.matchOrNull(category)) {
        PresetCategory.STUDY -> categoryStudy
        PresetCategory.CODING -> categoryCoding
        PresetCategory.GYM -> categoryGym
        PresetCategory.PERSONAL -> categoryPersonal
        PresetCategory.ROUTINE -> categoryRoutine
        null -> categoryDefault
    }
}

val LightDayGridExtendedColors = DayGridExtendedColors(
    sheetSurface = LightSheet,
    gridHeaderBg = LightHeaderBg,
    gridBorder = LightGridBorder,
    rowCompletedBg = Color(0xFFF7F7F5),
    rowAltBg = Color(0xFFFCFCFB),
    cellFocusFill = Color(0xFFEFF6FF),
    cellFocusBorder = Color(0xFF2563EB),
    checkboxCheckedBg = Color(0xFF059669),
    checkboxUncheckedBorder = Color(0xFFB8BDC8),
    progressLow = Color(0xFFE05A2B),
    progressMid = Color(0xFF2563EB),
    progressHigh = Color(0xFF059669),
    progressTrack = Color(0xFFE8E6E1),
    reminderBannerBg = Color(0xFFFFFBEB),
    reminderBannerBorder = Color(0xFFF59E0B),
    reminderBannerAccent = Color(0xFFB45309),
    notifActiveBg = Color(0xFFD1FAE5),
    notifActiveContent = Color(0xFF065F46),
    categoryStudy = PillPalette(
        container = Color(0xFFE0E7FF),
        content = Color(0xFF3730A3),
        accent = Color(0xFF4F46E5)
    ),
    categoryCoding = PillPalette(
        container = Color(0xFFF3E8FF),
        content = Color(0xFF6B21A8),
        accent = Color(0xFF9333EA)
    ),
    categoryGym = PillPalette(
        container = Color(0xFFD1FAE5),
        content = Color(0xFF065F46),
        accent = Color(0xFF10B981)
    ),
    categoryPersonal = PillPalette(
        container = Color(0xFFFFE4E6),
        content = Color(0xFF9F1239),
        accent = Color(0xFFF43F5E)
    ),
    categoryRoutine = PillPalette(
        container = Color(0xFFCCFBF1),
        content = Color(0xFF115E59),
        accent = Color(0xFF14B8A6)
    ),
    categoryDefault = PillPalette(
        container = Color(0xFFF1F5F9),
        content = Color(0xFF334155),
        accent = Color(0xFF64748B)
    )
)

val DarkDayGridExtendedColors = DayGridExtendedColors(
    sheetSurface = DarkSheet,
    gridHeaderBg = DarkHeaderBg,
    gridBorder = DarkGridBorder,
    rowCompletedBg = Color(0xFF11141B),
    rowAltBg = Color(0xFF161B24),
    cellFocusFill = Color(0xFF1A2842),
    cellFocusBorder = Color(0xFF60A5FA),
    checkboxCheckedBg = Color(0xFF10B981),
    checkboxUncheckedBorder = Color(0xFF4B5568),
    progressLow = Color(0xFFF97316),
    progressMid = Color(0xFF3B82F6),
    progressHigh = Color(0xFF10B981),
    progressTrack = Color(0xFF252C3B),
    reminderBannerBg = Color(0xFF2D2312),
    reminderBannerBorder = Color(0xFFD97706),
    reminderBannerAccent = Color(0xFFFCD34D),
    notifActiveBg = Color(0xFF133329),
    notifActiveContent = Color(0xFF6EE7B7),
    categoryStudy = PillPalette(
        container = Color(0xFF1E2448),
        content = Color(0xFFA5B4FC),
        accent = Color(0xFF818CF8)
    ),
    categoryCoding = PillPalette(
        container = Color(0xFF2E1E44),
        content = Color(0xFFD8B4FE),
        accent = Color(0xFFC084FC)
    ),
    categoryGym = PillPalette(
        container = Color(0xFF133329),
        content = Color(0xFF6EE7B7),
        accent = Color(0xFF34D399)
    ),
    categoryPersonal = PillPalette(
        container = Color(0xFF3E1926),
        content = Color(0xFFFDA4AF),
        accent = Color(0xFFFB7185)
    ),
    categoryRoutine = PillPalette(
        container = Color(0xFF133333),
        content = Color(0xFF5EEAD4),
        accent = Color(0xFF2DD4BF)
    ),
    categoryDefault = PillPalette(
        container = Color(0xFF232936),
        content = Color(0xFFCBD5E1),
        accent = Color(0xFF94A3B8)
    )
)

val LocalDayGridColors = staticCompositionLocalOf { LightDayGridExtendedColors }
