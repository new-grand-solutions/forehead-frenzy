package com.example.foreheadfrenzy.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foreheadfrenzy.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface DecksUiState {
    data object Loading : DecksUiState
    data class Loaded(val decks: List<Deck>, val source: DeckSource) : DecksUiState
}

class DecksViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DeckRepository(app, BuildConfig.DECKS_URL)
    private val _state = MutableStateFlow<DecksUiState>(DecksUiState.Loading)
    val state: StateFlow<DecksUiState> = _state

    init {
        load()
    }

    fun load(forceRefresh: Boolean = false) {
        _state.value = DecksUiState.Loading
        viewModelScope.launch {
            val r = repo.load(forceRefresh)
            _state.value = DecksUiState.Loaded(r.decks, r.source)
        }
    }
}
