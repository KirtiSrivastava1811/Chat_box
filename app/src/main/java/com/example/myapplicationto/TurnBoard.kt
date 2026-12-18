package com.example.myapplicationto

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun TurnBoard(board: String, mine: Boolean, play: (String) -> Unit) {
    val winner = GridGame.winner(board)
    Column(Modifier.padding(10.dp)) {
        Text(when {
            winner != null -> if (mine) "You won!" else "Your contact won"
            '.' !in board -> "Draw"
            mine -> "Waiting for the next move"
            else -> "Your turn · tap to send a move"
        })
        repeat(3) { row ->
            Row {
                repeat(3) { col ->
                    val index = 3 * row + col
                    val move = GridGame.move(board, index)
                    FilledTonalButton(enabled = !mine && move != null, modifier = Modifier.size(54.dp),
                        contentPadding = PaddingValues(0.dp), onClick = { move?.let(play) }) {
                        Text(board[index].toString())
                    }
                }
            }
        }
    }
}
