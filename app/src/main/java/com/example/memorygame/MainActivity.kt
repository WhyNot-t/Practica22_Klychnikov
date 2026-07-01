package com.example.memorygame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MemoryGameApp()
            }
        }
    }
}

@Composable
fun MemoryGameApp(vm: GameViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()

    when (state.screen) {
        Screen.START   -> StartScreen(
            onStart   = { vm.startGame() },
            onRecords = { vm.showRecords() }
        )
        Screen.GAME    -> GameScreen(
            state     = state,
            onCardClick = { vm.onCardClick(it) },
            onRestart = { vm.startGame() },
            onHome    = { vm.showStart() }
        )
        Screen.RECORDS -> RecordsScreen(
            records = state.records,
            onBack  = { vm.showStart() }
        )
    }
}

// ───────────────────────────── Начальный экран ─────────────────────────────

@Composable
fun StartScreen(onStart: () -> Unit, onRecords: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A237E))
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🧠", fontSize = 80.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Memory Game",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "Найди все пары!",
            fontSize = 18.sp,
            color = Color(0xFFBBDEFB),
            modifier = Modifier.padding(top = 8.dp, bottom = 40.dp)
        )
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF42A5F5))
        ) {
            Text("▶  Начать игру", fontSize = 20.sp)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRecords,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
            Text("🏆  Рекорды", fontSize = 20.sp)
        }
    }
}

// ───────────────────────────── Игровой экран ───────────────────────────────

@Composable
fun GameScreen(
    state: GameUiState,
    onCardClick: (Int) -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1B4B))
            .padding(8.dp)
    ) {
        // Шапка
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onHome) {
                Text("🏠", fontSize = 24.sp)
            }
            Text(
                "Ходов: ${state.moves}",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onRestart) {
                Text("🔄", fontSize = 24.sp)
            }
        }

        // Игровое поле 6×6
        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(state.cards, key = { it.id }) { card ->
                CardCell(
                    card = card,
                    onClick = { if (!state.isChecking) onCardClick(card.id) }
                )
            }
        }
    }

    // Диалог конца игры
    if (state.isGameOver) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("🎉 Победа!", fontWeight = FontWeight.Bold) },
            text  = { Text("Вы нашли все пары за ${state.moves} ходов!") },
            confirmButton = {
                TextButton(onClick = onRestart) { Text("Сыграть ещё") }
            },
            dismissButton = {
                TextButton(onClick = onHome) { Text("На главную") }
            }
        )
    }
}

@Composable
fun CardCell(card: Card, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue = when (card.state) {
            CardState.CLOSED  -> Color(0xFF3949AB)
            CardState.OPEN    -> Color(0xFF42A5F5)
            CardState.MATCHED -> Color(0xFF2E7D32)
        },
        animationSpec = tween(300),
        label = "card_bg"
    )

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(enabled = card.state == CardState.CLOSED) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        when (card.state) {
            CardState.CLOSED  -> Text("❓", fontSize = 20.sp)
            CardState.OPEN,
            CardState.MATCHED -> Text(card.emoji, fontSize = 20.sp)
        }
    }
}

// ───────────────────────────── Экран рекордов ──────────────────────────────

@Composable
fun RecordsScreen(records: List<Record>, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A237E))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Text("←", fontSize = 24.sp, color = Color.White)
            }
            Text(
                "🏆  Таблица рекордов",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        if (records.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Рекордов пока нет.\nСыграйте первую игру!",
                    color = Color(0xFFBBDEFB),
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(records) { index, record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = when (index) {
                                0    -> Color(0xFFFFD700)
                                1    -> Color(0xFFC0C0C0)
                                2    -> Color(0xFFCD7F32)
                                else -> Color(0xFF283593)
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = if (index < 3) Color.Black else Color.White
                            )
                            Text(
                                "${record.moves} ходов",
                                fontSize = 18.sp,
                                color = if (index < 3) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
