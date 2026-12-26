package com.mebudget.app.ui.theme

import androidx.compose.ui.graphics.Color

// Latte & Espresso — Light palette (default)
val LattePrimary = Color(0xFF6F4E37)
val LatteOnPrimary = Color(0xFFFFFFFF)
val LattePrimaryContainer = Color(0xFFF3EAE1)
val LatteOnPrimaryContainer = Color(0xFF4A3222)

val EspressoSecondary = Color(0xFF141210)
val EspressoOnSecondary = Color(0xFFFFFFFF)
val LatteSecondaryContainer = Color(0xFFF3EAE1)
val LatteOnSecondaryContainer = Color(0xFF3B2314)

val LatteError = Color(0xFFBA1A1A)
val LatteOnError = Color(0xFFFFFFFF)
val LatteErrorContainer = Color(0xFFFFDAD6)
val LatteOnErrorContainer = Color(0xFF93000A)

val LatteBackground = Color(0xFFFAF6F1)
val LatteOnBackground = Color(0xFF3B2314)
val LatteSurface = Color(0xFFFFFFFF)
val LatteSurfaceContainerLow = Color(0xFFF3EAE1)
val LatteSurfaceContainer = Color(0xFFE8DFD5)
val LatteSurfaceContainerHigh = Color(0xFFDDD0C2)
val LatteOnSurface = Color(0xFF3B2314)
val LatteOnSurfaceVariant = Color(0xFF6E5648)
val LatteOutline = Color(0xFF6E5648)
val LatteOutlineVariant = Color(0xFFE8DFD5)

// Dark Espresso palette (system dark mode)
val DarkEspressoPrimary = Color(0xFFC8A98E)
val DarkEspressoOnPrimary = Color(0xFF2B1B10)
val DarkEspressoPrimaryContainer = Color(0xFF4A3222)
val DarkEspressoOnPrimaryContainer = Color(0xFFF3EAE1)

val DarkEspressoSecondary = Color(0xFFFAF6F1)
val DarkEspressoOnSecondary = Color(0xFF141210)
val DarkEspressoBackground = Color(0xFF141210)
val DarkEspressoSurface = Color(0xFF1E1A17)
val DarkEspressoSurfaceContainerLow = Color(0xFF26201C)
val DarkEspressoSurfaceContainer = Color(0xFF322A24)
val DarkEspressoSurfaceContainerHigh = Color(0xFF3E342D)
val DarkEspressoOnSurface = Color(0xFFF3EAE1)
val DarkEspressoOnSurfaceVariant = Color(0xFFC2B2A3)
val DarkEspressoOutline = Color(0xFF8E7B6B)
val DarkEspressoOutlineVariant = Color(0xFF3A312A)
val DarkEspressoError = Color(0xFFFFB4AB)
val DarkEspressoOnError = Color(0xFF690005)

// Curated harmonious category swatch palette
val CategorySwatchHexes: List<String> = listOf(
    "#6F4E37", // Roasted Espresso
    "#3B2314", // Dark Roast
    "#9A6B4C", // Caramel
    "#5D6E5E", // Sage Leaf
    "#4A6670", // Slate Blue
    "#8C4A3E", // Terracotta
    "#7A6A4F", // Olive Brass
    "#5E5468"  // Plum Slate
)

fun parseHexColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(LattePrimary)
