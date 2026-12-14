package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val code: String, val label: String, val description: String) {
    LIGHT("LIGHT", "Terang", "Tampilan cerah dengan latar putih bersih"),
    DARK("DARK", "Gelap", "Tampilan gelap nyaman di mata saat minim cahaya"),
    SYSTEM("SYSTEM", "Ikuti Sistem", "Otomatis menyesuaikan pengaturan tema perangkat");

    companion object {
        fun fromCode(code: String): AppThemeMode =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class AppAccentTheme(
    val code: String,
    val label: String,
    val lightPrimary: Color,
    val lightDeep: Color,
    val lightContainer: Color,
    val lightIndicator: Color,
    val darkPrimary: Color,
    val darkDeep: Color,
    val darkContainer: Color,
    val darkIndicator: Color
) {
    QILO_BLUE(
        code = "QILO_BLUE",
        label = "Biru Qilo",
        lightPrimary = Color(0xFF00A2E8),
        lightDeep = Color(0xFF0077B6),
        lightContainer = Color(0xFFE0F5FE),
        lightIndicator = Color(0xFFBBE8FC),
        darkPrimary = Color(0xFF38BDF8),
        darkDeep = Color(0xFF7DD3FC),
        darkContainer = Color(0xFF0C2D42),
        darkIndicator = Color(0xFF124261)
    ),
    QILO_MINT(
        code = "QILO_MINT",
        label = "Hijau Mint",
        lightPrimary = Color(0xFF00E5A3),
        lightDeep = Color(0xFF008F63),
        lightContainer = Color(0xFFD9FFF3),
        lightIndicator = Color(0xFFB0FCE3),
        darkPrimary = Color(0xFF00E5A3),
        darkDeep = Color(0xFF6EE7B7),
        darkContainer = Color(0xFF0A3628),
        darkIndicator = Color(0xFF104F3B)
    ),
    EMERALD(
        code = "EMERALD",
        label = "Hijau Emerald",
        lightPrimary = Color(0xFF139A43),
        lightDeep = Color(0xFF15803D),
        lightContainer = Color(0xFFDDFCE4),
        lightIndicator = Color(0xFFBDF5CB),
        darkPrimary = Color(0xFF22C55E),
        darkDeep = Color(0xFF86EFAC),
        darkContainer = Color(0xFF133822),
        darkIndicator = Color(0xFF1A4D2E)
    ),
    BLUE(
        code = "BLUE",
        label = "Biru Samudra",
        lightPrimary = Color(0xFF2563EB),
        lightDeep = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFDBEAFE),
        lightIndicator = Color(0xFFBFDBFE),
        darkPrimary = Color(0xFF60A5FA),
        darkDeep = Color(0xFF93C5FD),
        darkContainer = Color(0xFF172554),
        darkIndicator = Color(0xFF1E3A8A)
    ),
    COFFEE(
        code = "COFFEE",
        label = "Coklat Kopi",
        lightPrimary = Color(0xFF8B5A2B),
        lightDeep = Color(0xFF6F451F),
        lightContainer = Color(0xFFF5E6D3),
        lightIndicator = Color(0xFFEAD2B5),
        darkPrimary = Color(0xFFD4A373),
        darkDeep = Color(0xFFE9C8A6),
        darkContainer = Color(0xFF3A2513),
        darkIndicator = Color(0xFF52351C)
    ),
    TEAL(
        code = "TEAL",
        label = "Teal Tosca",
        lightPrimary = Color(0xFF0D9488),
        lightDeep = Color(0xFF0F766E),
        lightContainer = Color(0xFFCCFBF1),
        lightIndicator = Color(0xFF99F6E4),
        darkPrimary = Color(0xFF2DD4BF),
        darkDeep = Color(0xFF99F6E4),
        darkContainer = Color(0xFF113834),
        darkIndicator = Color(0xFF164E48)
    ),
    PURPLE(
        code = "PURPLE",
        label = "Ungu Lavender",
        lightPrimary = Color(0xFF7C3AED),
        lightDeep = Color(0xFF6D28D9),
        lightContainer = Color(0xFFEDE9FE),
        lightIndicator = Color(0xFFDDD6FE),
        darkPrimary = Color(0xFFA78BFA),
        darkDeep = Color(0xFFC4B5FD),
        darkContainer = Color(0xFF2B1454),
        darkIndicator = Color(0xFF3E1C78)
    ),
    AMBER(
        code = "AMBER",
        label = "Oranye Senja",
        lightPrimary = Color(0xFFEA580C),
        lightDeep = Color(0xFFC2410C),
        lightContainer = Color(0xFFFFEDD5),
        lightIndicator = Color(0xFFFED7AA),
        darkPrimary = Color(0xFFFB923C),
        darkDeep = Color(0xFFFDBA74),
        darkContainer = Color(0xFF421C0A),
        darkIndicator = Color(0xFF5E280F)
    );

    companion object {
        fun fromCode(code: String): AppAccentTheme =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: QILO_BLUE
    }
}

@Immutable
data class KopiKasirPalette(
    val inkDark: Color,
    val inkMuted: Color,
    val primary: Color,
    val deep: Color,
    val container: Color,
    val indicator: Color,
    val canvas: Color,
    val subtleBg: Color,
    val chipSurface: Color,
    val border: Color,
    val danger: Color,
    val dangerContainer: Color,
    val warning: Color,
    val warningContainer: Color
)

fun buildKopiKasirPalette(
    isDark: Boolean,
    accent: AppAccentTheme
): KopiKasirPalette {
    return if (!isDark) {
        KopiKasirPalette(
            inkDark = Color(0xFF111827),
            inkMuted = Color(0xFF6B7280),
            primary = accent.lightPrimary,
            deep = accent.lightDeep,
            container = accent.lightContainer,
            indicator = accent.lightIndicator,
            canvas = Color(0xFFFFFFFF),
            subtleBg = Color(0xFFF9FAFB),
            chipSurface = Color(0xFFF3F4F6),
            border = Color(0xFFE5E7EB),
            danger = Color(0xFFDC2626),
            dangerContainer = Color(0xFFFEE2E2),
            warning = Color(0xFFD97706),
            warningContainer = Color(0xFFFEF3C7)
        )
    } else {
        KopiKasirPalette(
            inkDark = Color(0xFFF3F4F6),
            inkMuted = Color(0xFF9CA3AF),
            primary = accent.darkPrimary,
            deep = accent.darkDeep,
            container = accent.darkContainer,
            indicator = accent.darkIndicator,
            canvas = Color(0xFF15191E),
            subtleBg = Color(0xFF0D1014),
            chipSurface = Color(0xFF1F252C),
            border = Color(0xFF2D353F),
            danger = Color(0xFFF87171),
            dangerContainer = Color(0xFF3F1D1D),
            warning = Color(0xFFFBBF24),
            warningContainer = Color(0xFF3B2A10)
        )
    }
}

val LocalKopiKasirPalette = staticCompositionLocalOf {
    buildKopiKasirPalette(isDark = false, accent = AppAccentTheme.QILO_BLUE)
}

// Dynamic Semantic Tokens backed by LocalKopiKasirPalette
val InkDark: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkDark

val InkMuted: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkMuted

val EmeraldPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.primary

val EmeraldDeep: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.deep

val MintContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.container

val MintIndicator: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.indicator

val CanvasWhite: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.canvas

val SubtleGrayBg: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.subtleBg

val NeutralChipSurface: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.chipSurface

val BorderLight: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.border

val EspressoDark: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkDark

val EspressoMedium: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkDark

val RoastedBean: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkMuted

val CaramelAccent: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.primary

val CaramelContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.container

val WarmCreamBg: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.canvas

val WarmCreamSurface: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.chipSurface

val CardSurfaceLight: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.canvas

val CardSurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.canvas

val OutlineWarm: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.border

val SageGreen: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.primary

val SageGreenContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.container

val TerracottaRed: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.danger

val TerracottaContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.dangerContainer

val AmberWarning: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.warning

val AmberWarningContainer: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.warningContainer

val TextPrimaryEspresso: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkDark

val TextSecondaryMocha: Color
    @Composable @ReadOnlyComposable get() = LocalKopiKasirPalette.current.inkMuted

val ReceiptPaperWhite = Color(0xFFFFFFFF)
val ReceiptInkBlack = Color(0xFF000000)
val ReceiptBadgeSurface = Color(0xFFF3F4F6)
val ReceiptDividerColor = Color(0xFFD1D5DB)

val DeltaPositiveOnFeatured = Color(0xFF4ADE80)
val DeltaNegativeOnFeatured = Color(0xFFF87171)
