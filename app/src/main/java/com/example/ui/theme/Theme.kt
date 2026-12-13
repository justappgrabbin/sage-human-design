package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemePreset(
    val id: String,
    val label: String,
    val tagline: String,
    val swatch: Color,
    val isDark: Boolean,
) {
    CELESTIAL("celestial", "Celestial", "Cosmic deep-space indigo", CelestialPrimary, true),
    VENOM("venom", "Venom", "Bio-obsidian & acid lime", VenomPrimary, true),
    SIREN("siren", "Siren", "Abyssal teal & coral glow", SirenPrimary, true),
    PRIME("prime", "Prime", "Imperial obsidian & solar gold", PrimePrimary, true),
    ECHO("echo", "Echo", "Verdant jade & moss resonance", EchoPrimary, true);

    companion object {
        private const val PREF_NAME = "hd_theme_prefs"
        private const val KEY_PRESET = "theme_preset"

        fun load(context: Context): AppThemePreset {
            val saved = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PRESET, CELESTIAL.id)
            return entries.firstOrNull { it.id == saved } ?: CELESTIAL
        }

        fun save(context: Context, preset: AppThemePreset) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PRESET, preset.id)
                .apply()
        }
    }
}

private val CelestialScheme = darkColorScheme(
    primary = CelestialPrimary,
    onPrimary = CelestialCanvas,
    primaryContainer = CelestialPrimaryContainer,
    onPrimaryContainer = CelestialInk,
    secondary = CelestialSecondary,
    onSecondary = CelestialCanvas,
    secondaryContainer = CelestialSecondaryContainer,
    onSecondaryContainer = CelestialInk,
    tertiary = CelestialTertiary,
    onTertiary = CelestialCanvas,
    tertiaryContainer = CelestialTertiaryContainer,
    onTertiaryContainer = CelestialInk,
    background = CelestialCanvas,
    onBackground = CelestialInk,
    surface = CelestialCard,
    onSurface = CelestialInk,
    surfaceVariant = CelestialSurface,
    onSurfaceVariant = CelestialMuted,
    outline = CelestialOutline,
    outlineVariant = CelestialDivider,
)

private val VenomScheme = darkColorScheme(
    primary = VenomPrimary,
    onPrimary = VenomCanvas,
    primaryContainer = VenomPrimaryContainer,
    onPrimaryContainer = VenomInk,
    secondary = VenomSecondary,
    onSecondary = VenomCanvas,
    secondaryContainer = VenomSecondaryContainer,
    onSecondaryContainer = VenomInk,
    tertiary = VenomTertiary,
    onTertiary = VenomCanvas,
    tertiaryContainer = VenomTertiaryContainer,
    onTertiaryContainer = VenomInk,
    background = VenomCanvas,
    onBackground = VenomInk,
    surface = VenomCard,
    onSurface = VenomInk,
    surfaceVariant = VenomSurface,
    onSurfaceVariant = VenomMuted,
    outline = VenomOutline,
    outlineVariant = VenomDivider,
)

private val SirenScheme = darkColorScheme(
    primary = SirenPrimary,
    onPrimary = SirenCanvas,
    primaryContainer = SirenPrimaryContainer,
    onPrimaryContainer = SirenInk,
    secondary = SirenSecondary,
    onSecondary = SirenCanvas,
    secondaryContainer = SirenSecondaryContainer,
    onSecondaryContainer = SirenInk,
    tertiary = SirenTertiary,
    onTertiary = SirenCanvas,
    tertiaryContainer = SirenTertiaryContainer,
    onTertiaryContainer = SirenInk,
    background = SirenCanvas,
    onBackground = SirenInk,
    surface = SirenCard,
    onSurface = SirenInk,
    surfaceVariant = SirenSurface,
    onSurfaceVariant = SirenMuted,
    outline = SirenOutline,
    outlineVariant = SirenDivider,
)

private val PrimeScheme = darkColorScheme(
    primary = PrimePrimary,
    onPrimary = PrimeCanvas,
    primaryContainer = PrimePrimaryContainer,
    onPrimaryContainer = PrimeInk,
    secondary = PrimeSecondary,
    onSecondary = PrimeCanvas,
    secondaryContainer = PrimeSecondaryContainer,
    onSecondaryContainer = PrimeInk,
    tertiary = PrimeTertiary,
    onTertiary = PrimeCanvas,
    tertiaryContainer = PrimeTertiaryContainer,
    onTertiaryContainer = PrimeInk,
    background = PrimeCanvas,
    onBackground = PrimeInk,
    surface = PrimeCard,
    onSurface = PrimeInk,
    surfaceVariant = PrimeSurface,
    onSurfaceVariant = PrimeMuted,
    outline = PrimeOutline,
    outlineVariant = PrimeDivider,
)

private val EchoScheme = darkColorScheme(
    primary = EchoPrimary,
    onPrimary = EchoCanvas,
    primaryContainer = EchoPrimaryContainer,
    onPrimaryContainer = EchoInk,
    secondary = EchoSecondary,
    onSecondary = EchoCanvas,
    secondaryContainer = EchoSecondaryContainer,
    onSecondaryContainer = EchoInk,
    tertiary = EchoTertiary,
    onTertiary = EchoCanvas,
    tertiaryContainer = EchoTertiaryContainer,
    onTertiaryContainer = EchoInk,
    background = EchoCanvas,
    onBackground = EchoInk,
    surface = EchoCard,
    onSurface = EchoInk,
    surfaceVariant = EchoSurface,
    onSurfaceVariant = EchoMuted,
    outline = EchoOutline,
    outlineVariant = EchoDivider,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

fun colorSchemeForPreset(preset: AppThemePreset): ColorScheme = when (preset) {
    AppThemePreset.CELESTIAL -> CelestialScheme
    AppThemePreset.VENOM -> VenomScheme
    AppThemePreset.SIREN -> SirenScheme
    AppThemePreset.PRIME -> PrimeScheme
    AppThemePreset.ECHO -> EchoScheme
}

@Composable
fun HumanDesignTheme(
    preset: AppThemePreset = AppThemePreset.CELESTIAL,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeForPreset(preset),
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
