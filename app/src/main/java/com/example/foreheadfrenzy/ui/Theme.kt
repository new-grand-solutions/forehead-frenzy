package com.example.foreheadfrenzy.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Purple = Color(0xFF6C3CE0)
val Green = Color(0xFF1FAE5B)
val Red = Color(0xFFE0443C)
val Ink = Color(0xFF14111F)
val Indigo = Color(0xFF2A1B5E)
val Sun = Color(0xFFFFC83D)

private val Colors = darkColorScheme(
    primary = Purple,
    background = Ink,
    surface = Color(0xFF211C33),
    onBackground = Color.White,
    onSurface = Color.White,
)

val AppBackground: Brush = Brush.verticalGradient(listOf(Ink, Indigo, Color(0xFF4A2A9B)))

private val DeckPalette = listOf(
    Color(0xFFFF5F6D) to Color(0xFFFFC371),
    Color(0xFF11998E) to Color(0xFF38EF7D),
    Color(0xFF4776E6) to Color(0xFF8E54E9),
    Color(0xFFF7971E) to Color(0xFFFFD200),
    Color(0xFFEE0979) to Color(0xFFFF6A00),
    Color(0xFF00B4DB) to Color(0xFF0083B0),
    Color(0xFFDA22FF) to Color(0xFF9733EE),
    Color(0xFF56AB2F) to Color(0xFFA8E063),
)

/** Stable gradient per deck so a category keeps its colour across screens. */
fun deckGradient(id: String): Brush {
    val (a, b) = DeckPalette[(id.sumOf { it.code }) % DeckPalette.size]
    return Brush.linearGradient(listOf(a, b))
}

@Composable
fun ForeheadFrenzyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
