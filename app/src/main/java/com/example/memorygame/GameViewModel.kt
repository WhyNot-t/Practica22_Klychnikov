package com.example.memorygame

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Набор эмодзи-картинок — 18 уникальных пар для поля 6×6
val EMOJI_SET = listOf(
    "🐶", "🐱", "🐭", "🐹", "🐰", "🦊",
    "🐻", "🐼", "🐨", "🐯", "🦁", "🐮",
    "🐷", "🐸", "🐙", "🦋", "🐝", "🦄"
)

data class Card(
    val id: Int,          // уникальный порядковый номер карточки
    val emoji: String,    // символ на карточке
    val state: CardState = CardState.CLOSED
)

enum class CardState { CLOSED, OPEN, MATCHED }

enum class Screen { START, GAME, RECORDS }

data class Record(val moves: Int)

data class GameUiState(
    val screen: Screen = Screen.START,
    val cards: List<Card> = emptyList(),
    val moves: Int = 0,
    val isGameOver: Boolean = false,
    val records: List<Record> = emptyList(),
    // id двух открытых карточек (ожидающих проверки)
    val firstOpenId: Int? = null,
    val secondOpenId: Int? = null,
    val isChecking: Boolean = false   // блокировка кликов во время анимации паузы
)

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // ---- навигация ----

    fun showStart() {
        _uiState.value = _uiState.value.copy(screen = Screen.START, isGameOver = false)
    }

    fun showRecords() {
        _uiState.value = _uiState.value.copy(screen = Screen.RECORDS)
    }

    fun startGame() {
        val pairs = EMOJI_SET.take(18)   // 18 пар = 36 карточек = 6×6
        val deck = (pairs + pairs)
            .shuffled()
            .mapIndexed { index, emoji -> Card(id = index, emoji = emoji) }

        _uiState.value = GameUiState(
            screen = Screen.GAME,
            cards = deck,
            moves = 0,
            records = _uiState.value.records
        )
    }

    // ---- клик по карточке ----

    fun onCardClick(cardId: Int) {
        val state = _uiState.value
        if (state.isChecking) return          // пауза между проверками

        val card = state.cards.find { it.id == cardId } ?: return
        if (card.state != CardState.CLOSED) return   // уже открыта или совпала

        when {
            // первая карточка хода
            state.firstOpenId == null -> {
                _uiState.value = state.copy(
                    cards = state.cards.map {
                        if (it.id == cardId) it.copy(state = CardState.OPEN) else it
                    },
                    firstOpenId = cardId
                )
            }

            // вторая карточка хода
            state.secondOpenId == null && cardId != state.firstOpenId -> {
                val newCards = state.cards.map {
                    if (it.id == cardId) it.copy(state = CardState.OPEN) else it
                }
                val newMoves = state.moves + 1
                _uiState.value = state.copy(
                    cards = newCards,
                    secondOpenId = cardId,
                    moves = newMoves,
                    isChecking = true
                )
                // Проверяем совпадение через небольшую задержку (coroutine)
                checkMatch(cardId, state.firstOpenId!!, newCards, newMoves)
            }
        }
    }

    private fun checkMatch(
        secondId: Int,
        firstId: Int,
        currentCards: List<Card>,
        moves: Int
    ) {
        val first  = currentCards.find { it.id == firstId  }!!
        val second = currentCards.find { it.id == secondId }!!

        val matched = first.emoji == second.emoji

        val updatedCards = currentCards.map {
            when {
                (it.id == firstId || it.id == secondId) && matched ->
                    it.copy(state = CardState.MATCHED)
                (it.id == firstId || it.id == secondId) && !matched ->
                    it.copy(state = CardState.CLOSED)
                else -> it
            }
        }

        val gameOver = updatedCards.all { it.state == CardState.MATCHED }
        val newRecords = if (gameOver) {
            (_uiState.value.records + Record(moves))
                .sortedBy { it.moves }
                .take(10)
        } else {
            _uiState.value.records
        }

        _uiState.value = _uiState.value.copy(
            cards = updatedCards,
            firstOpenId = null,
            secondOpenId = null,
            isChecking = false,
            isGameOver = gameOver,
            records = newRecords
        )
    }
}
