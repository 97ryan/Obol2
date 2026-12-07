package app.obol.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.obol.domain.model.AccentPalette

/**
 * Curated static palettes, used when dynamic (wallpaper) colour is off or
 * unavailable (< Android 12). Each palette is defined by a handful of seed
 * tones; container and surface roles are derived by mixing toward white/black
 * so every palette stays internally consistent.
 */
internal data class PaletteSeeds(
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val tertiaryLight: Color,
    val tertiaryDark: Color,
    val neutral: Color,
)

internal fun seedsFor(palette: AccentPalette): PaletteSeeds = when (palette) {
    AccentPalette.DYNAMIC, AccentPalette.OLIVE -> PaletteSeeds(
        primaryLight = Color(0xFF56652B), primaryDark = Color(0xFFBDCF8B),
        secondaryLight = Color(0xFF6A6A4C), secondaryDark = Color(0xFFCECBA9),
        tertiaryLight = Color(0xFF3C6A5A), tertiaryDark = Color(0xFFA3D0BE),
        neutral = Color(0xFF76776A),
    )
    AccentPalette.SLATE -> PaletteSeeds(
        primaryLight = Color(0xFF42566A), primaryDark = Color(0xFFAFC7DE),
        secondaryLight = Color(0xFF56606B), secondaryDark = Color(0xFFBEC7D2),
        tertiaryLight = Color(0xFF6A5777), tertiaryDark = Color(0xFFD7BFE4),
        neutral = Color(0xFF72777D),
    )
    AccentPalette.TERRACOTTA -> PaletteSeeds(
        primaryLight = Color(0xFF9A4A2A), primaryDark = Color(0xFFFFB596),
        secondaryLight = Color(0xFF77574A), secondaryDark = Color(0xFFE7BDAE),
        tertiaryLight = Color(0xFF6A5E2F), tertiaryDark = Color(0xFFD8C68D),
        neutral = Color(0xFF7E7471),
    )
    AccentPalette.COBALT -> PaletteSeeds(
        primaryLight = Color(0xFF2D55AE), primaryDark = Color(0xFFB2C5FF),
        secondaryLight = Color(0xFF575E71), secondaryDark = Color(0xFFBFC6DC),
        tertiaryLight = Color(0xFF6E5677), tertiaryDark = Color(0xFFDABDE2),
        neutral = Color(0xFF75777F),
    )
    AccentPalette.MONOCHROME -> PaletteSeeds(
        primaryLight = Color(0xFF353535), primaryDark = Color(0xFFDADADA),
        secondaryLight = Color(0xFF5C5C5C), secondaryDark = Color(0xFFC0C0C0),
        tertiaryLight = Color(0xFF474747), tertiaryDark = Color(0xFFCBCBCB),
        neutral = Color(0xFF777777),
    )
}

/** Swatch shown in the accent picker. */
fun swatchColor(palette: AccentPalette): Color = seedsFor(palette).primaryLight

private val White = Color.White
private val Black = Color.Black

internal fun lightScheme(s: PaletteSeeds): ColorScheme {
    val n = s.neutral
    return lightColorScheme(
        primary = s.primaryLight,
        onPrimary = White,
        primaryContainer = lerp(s.primaryLight, White, 0.78f),
        onPrimaryContainer = lerp(s.primaryLight, Black, 0.55f),
        inversePrimary = s.primaryDark,
        secondary = s.secondaryLight,
        onSecondary = White,
        secondaryContainer = lerp(s.secondaryLight, White, 0.80f),
        onSecondaryContainer = lerp(s.secondaryLight, Black, 0.55f),
        tertiary = s.tertiaryLight,
        onTertiary = White,
        tertiaryContainer = lerp(s.tertiaryLight, White, 0.80f),
        onTertiaryContainer = lerp(s.tertiaryLight, Black, 0.55f),
        background = lerp(n, White, 0.965f),
        onBackground = lerp(n, Black, 0.82f),
        surface = lerp(n, White, 0.965f),
        onSurface = lerp(n, Black, 0.82f),
        surfaceVariant = lerp(n, White, 0.82f),
        onSurfaceVariant = lerp(n, Black, 0.45f),
        surfaceTint = s.primaryLight,
        inverseSurface = lerp(n, Black, 0.78f),
        inverseOnSurface = lerp(n, White, 0.93f),
        outline = lerp(n, Black, 0.05f),
        outlineVariant = lerp(n, White, 0.72f),
        surfaceBright = lerp(n, White, 0.965f),
        surfaceDim = lerp(n, White, 0.80f),
        surfaceContainerLowest = White,
        surfaceContainerLow = lerp(n, White, 0.93f),
        surfaceContainer = lerp(n, White, 0.90f),
        surfaceContainerHigh = lerp(n, White, 0.87f),
        surfaceContainerHighest = lerp(n, White, 0.84f),
    )
}

internal fun darkScheme(s: PaletteSeeds): ColorScheme {
    val n = s.neutral
    return darkColorScheme(
        primary = s.primaryDark,
        onPrimary = lerp(s.primaryDark, Black, 0.72f),
        primaryContainer = lerp(s.primaryDark, Black, 0.62f),
        onPrimaryContainer = lerp(s.primaryDark, White, 0.65f),
        inversePrimary = s.primaryLight,
        secondary = s.secondaryDark,
        onSecondary = lerp(s.secondaryDark, Black, 0.72f),
        secondaryContainer = lerp(s.secondaryDark, Black, 0.64f),
        onSecondaryContainer = lerp(s.secondaryDark, White, 0.65f),
        tertiary = s.tertiaryDark,
        onTertiary = lerp(s.tertiaryDark, Black, 0.72f),
        tertiaryContainer = lerp(s.tertiaryDark, Black, 0.64f),
        onTertiaryContainer = lerp(s.tertiaryDark, White, 0.65f),
        background = lerp(n, Black, 0.87f),
        onBackground = lerp(n, White, 0.85f),
        surface = lerp(n, Black, 0.87f),
        onSurface = lerp(n, White, 0.85f),
        surfaceVariant = lerp(n, Black, 0.62f),
        onSurfaceVariant = lerp(n, White, 0.62f),
        surfaceTint = s.primaryDark,
        inverseSurface = lerp(n, White, 0.85f),
        inverseOnSurface = lerp(n, Black, 0.80f),
        outline = lerp(n, White, 0.18f),
        outlineVariant = lerp(n, Black, 0.58f),
        // Containers step up clearly from the background so cards stay
        // visible in dark mode.
        surfaceBright = lerp(n, Black, 0.62f),
        surfaceDim = lerp(n, Black, 0.87f),
        surfaceContainerLowest = lerp(n, Black, 0.92f),
        surfaceContainerLow = lerp(n, Black, 0.80f),
        surfaceContainer = lerp(n, Black, 0.76f),
        surfaceContainerHigh = lerp(n, Black, 0.71f),
        surfaceContainerHighest = lerp(n, Black, 0.66f),
    )
}

/** Pure-black surfaces for OLED screens; accents are left untouched. */
internal fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Black,
    surface = Black,
    surfaceDim = Black,
    surfaceContainerLowest = Black,
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF191919),
    surfaceContainerHigh = Color(0xFF202020),
    surfaceContainerHighest = Color(0xFF292929),
    surfaceBright = Color(0xFF2E2E2E),
)

/**
 * Category colours: mid-tone, muted hues that read on light and dark
 * surfaces alike. Indexed by Category.colorIndex (wraps around).
 */
val CategoryColors = listOf(
    Color(0xFF6F8F4E), // olive
    Color(0xFF4E7A9B), // steel blue
    Color(0xFFC0703F), // terracotta
    Color(0xFF8A6FB0), // lavender
    Color(0xFF3F8F86), // teal
    Color(0xFFB5893A), // ochre
    Color(0xFFA85B78), // rose
    Color(0xFF5C6BC0), // indigo
    Color(0xFF7D8A6A), // sage
    Color(0xFF9E6B4E), // clay
)

fun categoryColor(index: Int): Color = CategoryColors[Math.floorMod(index, CategoryColors.size)]

/** Neutral grey used for the virtual "Uncategorized" bucket. */
val UncategorizedColor = Color(0xFF8C8C84)
