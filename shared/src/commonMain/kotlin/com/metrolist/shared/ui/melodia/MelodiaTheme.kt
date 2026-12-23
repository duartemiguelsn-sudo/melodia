/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.metrolist.shared.ui.theme.ArtworkFallbackSeedColor
import com.metrolist.shared.ui.theme.toHsv

/** Cores fixas da app: fundo quase preto, texto branco e um só verde para o que está ativo. */
object MelodiaColors {
    val Background = Color(0xFF121212)
    val Bar = Color(0xFF0B0B0B)
    val Card = Color(0xFF1F1F1F)
    val Raised = Color(0xFF2A2A2A)
    val Accent = Color(0xFF1ED760)
    val Text = Color.White
    val Muted = Color(0xFFB3B3B3)
}

val MelodiaColorScheme: ColorScheme =
    darkColorScheme(
        primary = MelodiaColors.Accent,
        onPrimary = Color.Black,
        primaryContainer = MelodiaColors.Raised,
        onPrimaryContainer = Color.White,
        secondary = Color.White,
        onSecondary = Color.Black,
        secondaryContainer = MelodiaColors.Raised,
        onSecondaryContainer = Color.White,
        tertiary = MelodiaColors.Accent,
        onTertiary = Color.Black,
        tertiaryContainer = MelodiaColors.Raised,
        onTertiaryContainer = Color.White,
        background = MelodiaColors.Background,
        onBackground = Color.White,
        surface = MelodiaColors.Background,
        onSurface = Color.White,
        surfaceVariant = MelodiaColors.Raised,
        onSurfaceVariant = MelodiaColors.Muted,
        surfaceTint = Color.Transparent,
        surfaceDim = MelodiaColors.Background,
        surfaceBright = MelodiaColors.Raised,
        surfaceContainerLowest = MelodiaColors.Bar,
        surfaceContainerLow = MelodiaColors.Background,
        surfaceContainer = MelodiaColors.Background,
        surfaceContainerHigh = MelodiaColors.Card,
        surfaceContainerHighest = MelodiaColors.Raised,
        outline = Color(0xFF7C7C7C),
        outlineVariant = Color(0xFF3A3A3A),
        error = Color(0xFFF3727F),
        onError = Color.Black,
        inverseSurface = Color.White,
        inverseOnSurface = Color.Black,
        inversePrimary = Color(0xFF107434),
        primaryFixed = MelodiaColors.Accent,
        primaryFixedDim = MelodiaColors.Accent,
        onPrimaryFixed = Color.Black,
        onPrimaryFixedVariant = Color.Black,
        secondaryFixed = MelodiaColors.Raised,
        secondaryFixedDim = MelodiaColors.Raised,
        onSecondaryFixed = Color.White,
        onSecondaryFixedVariant = Color.White,
        tertiaryFixed = MelodiaColors.Raised,
        tertiaryFixedDim = MelodiaColors.Raised,
        onTertiaryFixed = Color.White,
        onTertiaryFixedVariant = Color.White,
    )

/** No telemóvel os cabeçalhos são brancos: o verde fica só para o que toca ou está ligado. */
val ColorScheme.headingColor: Color get() = if (isMelodia) onSurface else primary

val ColorScheme.isMelodia: Boolean get() = background == MelodiaColors.Background

/** Tom da capa escurecido o suficiente para texto branco se ler por cima. */
fun coverTint(seed: Color?): Color {
    // Capas a preto e branco não têm cor própria: ficam cinzentas.
    if (seed == null || seed == ArtworkFallbackSeedColor) return Color(0xFF535353)
    val (hue, saturation, value) = seed.toHsv()
    return Color.hsv(hue, saturation.coerceIn(0f, 0.62f), value.coerceIn(0.38f, 0.52f))
}

/** Cor do cartão da letra: a da capa bem viva, mas nunca tão clara que o texto branco se perca. */
fun lyricsTint(seed: Color?): Color {
    if (seed == null || seed == ArtworkFallbackSeedColor) return Color(0xFF6A6A6A)
    val (hue, saturation, value) = seed.toHsv()
    val vivid = if (saturation < 0.12f) saturation else saturation.coerceIn(0.55f, 0.92f)
    var level = value.coerceIn(0.55f, 0.85f)
    while (level > 0.3f && Color.hsv(hue, vivid, level).luminance() > 0.26f) level -= 0.03f
    return Color.hsv(hue, vivid, level)
}

fun Color.darker(amount: Float): Color = lerp(this, Color.Black, amount)

/** Cores dos mosaicos da pesquisa, atribuídas por ordem para vizinhos nunca repetirem. */
val TileColors =
    listOf(
        Color(0xFFDC148C),
        Color(0xFF006450),
        Color(0xFF8400E7),
        Color(0xFF1E3264),
        Color(0xFFE8115B),
        Color(0xFF608108),
        Color(0xFFBC5900),
        Color(0xFF477D95),
        Color(0xFF503750),
        Color(0xFFE13300),
        Color(0xFF148A08),
        Color(0xFF7358FF),
    )
