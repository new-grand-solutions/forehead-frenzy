package com.example.foreheadfrenzy.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foreheadfrenzy.data.Deck
import com.example.foreheadfrenzy.data.DeckSource
import com.example.foreheadfrenzy.data.DecksUiState
import com.example.foreheadfrenzy.data.Level
import com.example.foreheadfrenzy.game.GameState

const val MIX_DECK_ID = "__mix__"

@Composable
fun HomeScreen(onPlay: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "wobble")
    val tilt by transition.animateFloat(
        initialValue = -10f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tilt",
    )

    // No scrolling: portrait stacks everything; landscape (or any wide/short window) splits into two columns.
    ScreenBackground(maxContentWidth = 900.dp) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val wide = maxWidth > maxHeight
            if (wide) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        HomeHeader(tilt)
                        Spacer(Modifier.height(16.dp))
                        GradientButton("Play", onPlay, Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        HowToSteps()
                    }
                }
            } else {
                Column(
                    Modifier.widthIn(max = 520.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    HomeHeader(tilt)
                    Spacer(Modifier.height(20.dp))
                    GradientButton("Play", onPlay, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(20.dp))
                    HowToSteps()
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(tilt: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Text("🤪", fontSize = 36.sp, modifier = Modifier.rotate(tilt))
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                append("Forehead ")
                withStyle(SpanStyle(color = Sun)) { append("Frenzy") }
            },
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "The party game where everyone knows the answer except you!",
        textAlign = TextAlign.Center,
        color = Color.White.copy(alpha = 0.75f),
        fontSize = 14.sp,
    )
}

@Composable
private fun HowToSteps() {
    HowToStep("📱", "Hold the phone on your forehead")
    HowToStep("🗣️", "Friends act out or describe the word")
    HowToStep("👇", "Tilt down if you got it, up to pass")
}

@Composable
private fun HowToStep(emoji: String, text: String) {
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Text(text, color = Color.White, fontSize = 14.sp)
    }
}

@Composable
fun DeckSelectScreen(
    state: DecksUiState,
    roundSeconds: Int,
    onRoundSecondsChange: (Int) -> Unit,
    level: Level,
    onLevelChange: (Level) -> Unit,
    onPick: (Deck) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenBackground(maxContentWidth = 900.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("‹ Back", onBack)
            Spacer(Modifier.weight(1f))
            GhostButton("↻ Refresh", onRefresh)
        }
        // Fixed header: Back/Refresh above, title below. Everything underneath scrolls together.
        Text(
            "Choose a category",
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        when (state) {
            DecksUiState.Loading -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                OptionPickers(roundSeconds, onRoundSecondsChange, level, onLevelChange)
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = Sun) }
            }
            is DecksUiState.Loaded -> {
                val decks = remember(state.decks) {
                    if (state.decks.size > 1) {
                        listOf(
                            Deck(
                                id = MIX_DECK_ID,
                                name = "Mix It Up",
                                emoji = "🎲",
                                words = state.decks.flatMap { it.words }.distinct(),
                                levels = Level.entries.associateWith { l -> state.decks.flatMap { it.wordsFor(l) }.distinct() },
                            )
                        ) + state.decks
                    } else state.decks
                }
                LazyVerticalGrid(
                    // Adaptive: 1 column on a folded Galaxy Fold cover screen, 2-3 on phones, 4+ on tablets / unfolded.
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "round-length", span = { GridItemSpan(maxLineSpan) }) {
                        OptionPickers(roundSeconds, onRoundSecondsChange, level, onLevelChange)
                    }
                    item(key = "source-note", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            when (state.source) {
                                DeckSource.NETWORK -> "Decks updated just now"
                                DeckSource.CACHE -> "Using saved decks"
                                DeckSource.STALE_CACHE -> "Offline – using previously saved decks"
                                DeckSource.BUNDLED -> "Offline – using built-in decks"
                            },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.55f),
                        )
                    }
                    items(decks, key = { it.id }) { deck -> DeckCard(deck) { onPick(deck) } }
                }
            }
        }
    }
}

/** Compact segmented control; sized to its content instead of stretching across the screen. */
/** Time and level pickers side by side; they wrap onto two lines on narrow screens (e.g. Fold cover display). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionPickers(
    roundSeconds: Int,
    onRoundSecondsChange: (Int) -> Unit,
    level: Level,
    onLevelChange: (Level) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        RoundLengthPicker(roundSeconds, onRoundSecondsChange)
        LevelPicker(level, onLevelChange)
    }
}

@Composable
private fun LevelPicker(selected: Level, onSelect: (Level) -> Unit) {
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎚", fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp, end = 4.dp))
        Level.entries.forEach { l ->
            val isOn = l == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isOn) l.color() else Color.Transparent)
                    .clickable { onSelect(l) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(l.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isOn) Ink else Color.White)
            }
        }
    }
}

fun Level.color(): Color = when (this) {
    Level.Easy -> Color(0xFF4ADE80)
    Level.Medium -> Sun
    Level.Hard -> Color(0xFFFF6B6B)
}

@Composable
private fun RoundLengthPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⏱", fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp, end = 4.dp))
        listOf(30, 60, 90).forEach { s ->
            val isOn = s == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isOn) Sun else Color.Transparent)
                    .clickable { onSelect(s) }
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("${s}s", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isOn) Ink else Color.White)
            }
        }
    }
}

@Composable
private fun DeckCard(deck: Deck, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(deckGradient(deck.id))
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(deck.emoji, fontSize = 44.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            deck.name,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text("${deck.words.size} words", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
fun ResultsScreen(
    state: GameState,
    onPlayAgain: () -> Unit,
    onChangeDeck: () -> Unit,
    onHome: () -> Unit,
) {
    ScreenBackground(maxContentWidth = 600.dp) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Time's up! ⏰", fontSize = 18.sp, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.size(132.dp).clip(CircleShape).background(deckGradient(state.deck?.id.orEmpty())),
                contentAlignment = Alignment.Center,
            ) {
                Text("${state.score}", fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "correct out of ${state.results.size}  ·  ${state.deck?.emoji.orEmpty()} ${state.deck?.name.orEmpty()}  ·  ${state.level.label}",
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)),
                contentPadding = PaddingValues(12.dp),
            ) {
                items(state.results) { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (r.correct) "✓" else "✗", color = if (r.correct) Color(0xFF4ADE80) else Color(0xFFFF6B6B), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(12.dp))
                        Text(r.word, fontSize = 18.sp, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GradientButton("Play again", onPlayAgain, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("Categories", onChangeDeck, Modifier.weight(1f))
                GhostButton("Home", onHome, Modifier.weight(1f))
            }
        }
    }
}
