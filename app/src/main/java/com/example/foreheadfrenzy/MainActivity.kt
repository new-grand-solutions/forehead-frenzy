package com.example.foreheadfrenzy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.foreheadfrenzy.data.DecksViewModel
import com.example.foreheadfrenzy.data.Level
import com.example.foreheadfrenzy.game.GameViewModel
import com.example.foreheadfrenzy.game.Phase
import com.example.foreheadfrenzy.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ForeheadFrenzyTheme { ForeheadFrenzyApp() } }
    }
}

@Composable
fun ForeheadFrenzyApp() {
    val nav = rememberNavController()
    val decksVm: DecksViewModel = viewModel()   // starts loading/caching decks on launch
    val gameVm: GameViewModel = viewModel()
    val decksState by decksVm.state.collectAsStateWithLifecycle()
    val game by gameVm.state.collectAsStateWithLifecycle()
    var roundSeconds by rememberSaveable { mutableIntStateOf(60) }
    var levelOrdinal by rememberSaveable { mutableIntStateOf(Level.Medium.ordinal) }

    LaunchedEffect(game.phase) {
        if (game.phase == Phase.Finished) {
            nav.navigate("results") { popUpTo("game") { inclusive = true } }
        }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        NavHost(nav, startDestination = "home") {
            composable("home") { HomeScreen(onPlay = { nav.navigate("decks") }) }
            composable("decks") {
                DeckSelectScreen(
                    state = decksState,
                    roundSeconds = roundSeconds,
                    onRoundSecondsChange = { roundSeconds = it },
                    level = Level.entries[levelOrdinal],
                    onLevelChange = { levelOrdinal = it.ordinal },
                    onPick = { deck ->
                        gameVm.prepare(deck, roundSeconds, Level.entries[levelOrdinal])
                        nav.navigate("game")
                    },
                    onRefresh = { decksVm.load(forceRefresh = true) },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("game") {
                GameScreen(
                    state = game,
                    onBegin = gameVm::begin,
                    onAnswer = gameVm::answer,
                    onQuit = {
                        gameVm.abort()
                        nav.popBackStack()
                    },
                )
            }
            composable("results") {
                ResultsScreen(
                    state = game,
                    onPlayAgain = {
                        gameVm.playAgain()
                        nav.navigate("game") { popUpTo("results") { inclusive = true } }
                    },
                    onChangeDeck = { nav.popBackStack("decks", inclusive = false) },
                    onHome = { nav.popBackStack("home", inclusive = false) },
                )
            }
        }
    }
}
