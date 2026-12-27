package com.mebudget.app.ui.theme

import androidx.compose.ui.graphics.Color

// Papery Off-White Coffee — Light palette (default)
val LattePrimary = Color(0xFF7C5A43)
val LatteOnPrimary = Color(0xFFFCF9F4)
val LattePrimaryContainer = Color(0xFFF2ECE1)
val LatteOnPrimaryContainer = Color(0xFF4A3527)

val EspressoSecondary = Color(0xFF2E241E)
val EspressoOnSecondary = Color(0xFFFCF9F4)
val LatteSecondaryContainer = Color(0xFFF2ECE1)
val LatteOnSecondaryContainer = Color(0xFF2E221B)

val LatteError = Color(0xFFB3261E)
val LatteOnError = Color(0xFFFFFFFF)
val LatteErrorContainer = Color(0xFFF9DEDC)
val LatteOnErrorContainer = Color(0xFF8C1D18)

val LatteBackground = Color(0xFFF8F4EC)
val LatteOnBackground = Color(0xFF2E221B)
val LatteSurface = Color(0xFFFCF9F4)
val LatteSurfaceContainerLow = Color(0xFFF2ECE1)
val LatteSurfaceContainer = Color(0xFFEAE1D3)
val LatteSurfaceContainerHigh = Color(0xFFE0D5C5)
val LatteOnSurface = Color(0xFF2E221B)
val LatteOnSurfaceVariant = Color(0xFF756256)
val LatteOutline = Color(0xFF7D695B)
val LatteOutlineVariant = Color(0xFFE2D6C5)

// Dark Espresso palette (system dark mode)
val DarkEspressoPrimary = Color(0xFFC8A98E)
val DarkEspressoOnPrimary = Color(0xFF2B1B10)
val DarkEspressoPrimaryContainer = Color(0xFF4A3222)
val DarkEspressoOnPrimaryContainer = Color(0xFFF3EAE1)

val DarkEspressoSecondary = Color(0xFFF8F4EC)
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

// Procedural dried coffee-stain tints for CoffeePaperBackground
val CoffeeStainWashLight = Color(0xFFC4A17D)
val CoffeeStainRingLight = Color(0xFF9C7654)
val CoffeeStainFiberLight = Color(0xFF8C6B4F)
val CoffeeStainWashDark = Color(0xFF5A4331)
val CoffeeStainRingDark = Color(0xFF7A5D45)

data class CategorySwatch(val hex: String, val label: String)

// Curated harmonious category swatch palette with accessible names
val CategorySwatches: List<CategorySwatch> = listOf(
    CategorySwatch("#7C5A43", "Sepia Coffee"),
    CategorySwatch("#3B2A20", "Warm Espresso"),
    CategorySwatch("#9A7557", "Oat Caramel"),
    CategorySwatch("#5D6E5E", "Sage Leaf"),
    CategorySwatch("#4A6670", "Slate Blue"),
    CategorySwatch("#8C4A3E", "Terracotta"),
    CategorySwatch("#7A6A4F", "Olive Brass"),
    CategorySwatch("#5E5468", "Plum Slate")
)

fun parseHexColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(LattePrimary)
