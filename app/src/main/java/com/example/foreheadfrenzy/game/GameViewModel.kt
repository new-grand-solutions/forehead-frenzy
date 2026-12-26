package com.example.foreheadfrenzy.game

import android.app.Application
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foreheadfrenzy.data.Deck
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Phase { Ready, Countdown, Playing, Finished }

enum class Flash { Correct, Pass }

data class WordResult(val word: String, val correct: Boolean)

data class GameState(
    val deck: Deck? = null,
    val roundSeconds: Int = 60,
    val phase: Phase = Phase.Ready,
    val countdown: Int = 0,
    val word: String = "",
    val timeLeft: Int = 60,
    val results: List<WordResult> = emptyList(),
    val flash: Flash? = null,
) {
    val score: Int get() = results.count { it.correct }
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state

    private var queue: ArrayDeque<String> = ArrayDeque()

    // Words already shown since the app was launched (lives as long as this ViewModel / process).
    // Shared across categories, so "Mix It Up" and the normal decks don't repeat each other either.
    private val usedThisLaunch = mutableSetOf<String>()
    private val shownThisRound = mutableSetOf<String>()
    private var timerJob: Job? = null
    private var flashJob: Job? = null

    @Suppress("DEPRECATION")
    private val vibrator = app.getSystemService(Vibrator::class.java)

    /** Prepare a new round for [deck]; the Ready screen then waits for [begin]. */
    fun prepare(deck: Deck, roundSeconds: Int) {
        cancelJobs()
        shownThisRound.clear()
        queue = ArrayDeque(freshWords(deck))
        _state.value = GameState(deck = deck, roundSeconds = roundSeconds, timeLeft = roundSeconds)
    }

    fun playAgain() {
        val s = _state.value
        s.deck?.let { prepare(it, s.roundSeconds) }
    }

    /** Ready -> Countdown -> Playing. */
    fun begin() {
        if (_state.value.phase != Phase.Ready) return
        timerJob = viewModelScope.launch {
            _state.update { it.copy(phase = Phase.Countdown) }
            for (n in COUNTDOWN_SECONDS downTo 1) {
                _state.update { it.copy(countdown = n) }
                delay(1000)
            }
            startPlaying()
        }
    }

    private suspend fun startPlaying() {
        val first = nextWord()
        if (first == null) {
            finish()
            return
        }
        _state.update { it.copy(phase = Phase.Playing, word = first, timeLeft = it.roundSeconds) }
        val end = SystemClock.elapsedRealtime() + _state.value.roundSeconds * 1000L
        while (true) {
            val remainingMs = end - SystemClock.elapsedRealtime()
            if (remainingMs <= 0) break
            _state.update { it.copy(timeLeft = ((remainingMs + 999) / 1000).toInt()) }
            delay(100)
        }
        finish()
    }

    /** Called from the tilt sensor or the on-screen buttons. */
    fun answer(correct: Boolean) {
        val s = _state.value
        if (s.phase != Phase.Playing || s.flash != null) return

        buzz(correct)
        val results = s.results + WordResult(s.word, correct)
        val next = nextWord()
        if (next == null) {
            _state.update { it.copy(results = results, flash = if (correct) Flash.Correct else Flash.Pass) }
            flashJob = viewModelScope.launch {
                delay(FLASH_MS)
                finish()
            }
            return
        }
        _state.update { it.copy(results = results, flash = if (correct) Flash.Correct else Flash.Pass) }
        flashJob = viewModelScope.launch {
            delay(FLASH_MS)
            _state.update { it.copy(word = next, flash = null) }
        }
    }

    /**
     * Unused words of [deck], shuffled. Once every word in the deck has been shown this launch,
     * the deck's words are released again so play can continue (repeats are allowed only then).
     */
    private fun freshWords(deck: Deck): List<String> {
        val unused = deck.words.filter { it !in usedThisLaunch }
        if (unused.isNotEmpty()) return unused.shuffled()
        usedThisLaunch.removeAll(deck.words.toSet())
        return deck.words.shuffled()
    }

    /** Next word to show; refills from the deck if the round outlasts the unseen words. */
    private fun nextWord(): String? {
        if (queue.isEmpty()) {
            val deck = _state.value.deck ?: return null
            queue = ArrayDeque(freshWords(deck).filter { it !in shownThisRound })
        }
        val word = queue.removeFirstOrNull() ?: return null
        usedThisLaunch.add(word)
        shownThisRound.add(word)
        return word
    }

    private fun finish() {
        timerJob?.cancel()
        _state.update { it.copy(phase = Phase.Finished, flash = null) }
    }

    fun abort() {
        cancelJobs()
        _state.update { it.copy(phase = Phase.Ready, flash = null, results = emptyList(), timeLeft = it.roundSeconds) }
    }

    private fun cancelJobs() {
        timerJob?.cancel()
        flashJob?.cancel()
    }

    private fun buzz(correct: Boolean) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val ms = if (correct) 60L else 140L
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    companion object {
        const val COUNTDOWN_SECONDS = 5
        const val FLASH_MS = 700L
    }
}
