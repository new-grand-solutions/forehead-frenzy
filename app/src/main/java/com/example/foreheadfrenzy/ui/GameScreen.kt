package com.example.foreheadfrenzy.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foreheadfrenzy.game.Flash
import com.example.foreheadfrenzy.game.GameState
import com.example.foreheadfrenzy.game.Phase
import com.example.foreheadfrenzy.game.TiltDetector

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Landscape, screen kept on, tilt sensor active only while a round is being played. */
@Composable
fun GameScreen(
    state: GameState,
    onBegin: () -> Unit,
    onAnswer: (correct: Boolean) -> Unit,
    onQuit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val currentOnAnswer by rememberUpdatedState(onAnswer)
    val playing = state.phase == Phase.Playing
    DisposableEffect(playing) {
        if (!playing) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val detector = TiltDetector(sm) { dir ->
            currentOnAnswer(dir == TiltDetector.TiltDirection.DOWN)
        }
        detector.start()
        onDispose { detector.stop() }
    }

    val bg = when (state.flash) {
        Flash.Correct -> Modifier.background(Color(0xFF16A34A))
        Flash.Pass -> Modifier.background(Color(0xFFDC2626))
        null -> Modifier.background(deckGradient(state.deck?.id.orEmpty()))
    }

    Box(Modifier.fillMaxSize().then(bg).systemBarsPadding(), contentAlignment = Alignment.Center) {
        when (state.phase) {
            Phase.Ready -> ReadyContent(state, onBegin, onQuit)
            Phase.Countdown -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${state.countdown}", fontSize = 140.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("Put the phone on your forehead!", fontSize = 20.sp, color = Color.White, textAlign = TextAlign.Center)
                }
            }
            Phase.Playing -> PlayingContent(state, onAnswer, onQuit)
            Phase.Finished -> Unit // navigation moves to Results
        }
    }
}

@Composable
private fun ReadyContent(state: GameState, onBegin: () -> Unit, onQuit: () -> Unit) {
    Column(
        Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(state.deck?.emoji.orEmpty(), fontSize = 48.sp)
        Text(state.deck?.name.orEmpty(), fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
        Text(
            "${state.level.label}  ·  ${state.roundSeconds}s  ·  tilt down = correct  ·  tilt up = pass",
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("Back", onQuit)
            GradientButton("Start", onBegin, colors = listOf(Color(0xFF1F1B3A), Color(0xFF3B2A7A)))
        }
    }
}

@Composable
private fun PlayingContent(state: GameState, onAnswer: (Boolean) -> Unit, onQuit: () -> Unit) {
    val lowTime = state.timeLeft <= 10
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill("Score ${state.score}")
            Spacer(Modifier.weight(1f))
            Pill("⏱ ${state.timeLeft}", background = if (lowTime) Color(0xFFDC2626) else Color.Black.copy(alpha = 0.25f))
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { state.timeLeft.toFloat() / state.roundSeconds },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
        )

        // Word area takes all remaining space; text shrinks to fit any screen (cover display, phone, unfolded).
        AutoSizeText(
            text = when (state.flash) {
                Flash.Correct -> "Correct! ✓"
                Flash.Pass -> "Pass →"
                null -> state.word
            },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp),
        )

        // Fallback buttons for when tilting isn't practical (accessibility, emulator).
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            GhostButton("Quit", onQuit)
            GhostButton("Pass", { onAnswer(false) })
            GhostButton("Correct", { onAnswer(true) })
        }
    }
}
