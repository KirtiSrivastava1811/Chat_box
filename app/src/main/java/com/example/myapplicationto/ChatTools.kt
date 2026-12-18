package com.example.myapplicationto

internal object GridGame {
    const val prefix = "🎮 Tic Tac Toe\n"
    const val empty = "........."
    private val lines = listOf("012","345","678","036","147","258","048","246")

    fun winner(board: String): Char? = lines.firstOrNull { line ->
        val symbols = line.map { board[it - '0'] }
        symbols.first() != '.' && symbols.distinct().size == 1
    }?.let { board[it.first() - '0'] }

    fun parse(text: String): String? {
        if (!text.startsWith(prefix)) return null
        val board = text.removePrefix(prefix).replace("\n", "")
        if (board.length != 9 || board.any { it !in ".XO" }) return null
        val delta = board.count { it == 'X' } - board.count { it == 'O' }
        return board.takeIf { delta in 0..1 }
    }

    fun move(board: String, index: Int): String? {
        if (index !in 0..8 || board[index] != '.' || winner(board) != null) return null
        val piece = if (board.count { it == '.' } % 2 == 1) "X" else "O"
        return prefix + board.replaceRange(index, index + 1, piece).chunked(3).joinToString("\n")
    }
}

internal fun highlights(messages: List<String>): List<String> {
    val recent = messages.filter { it.isNotBlank() && !it.startsWith(GridGame.prefix) }.takeLast(40).distinct()
    val important = Regex("""[?0-9]|\b(today|tomorrow|please|meet|call|kal|aaj|kab|deadline|urgent)\b""", RegexOption.IGNORE_CASE)
    val chosen = recent.filter { important.containsMatchIn(it) }.takeLast(3) + recent.takeLast(1)
    return chosen.distinct().map { it.take(220) }
}

internal fun replies(message: String): List<String> {
    val lower = message.lowercase()
    return when {
        lower.isBlank() -> emptyList()
        "thank" in lower || "shukriya" in lower -> listOf("You're welcome!", "Koi baat nahi 😊")
        "call" in lower -> listOf("When can I call?", "I'll call you later.")
        "?" in lower -> listOf("Let me check and get back to you.", "Can you share more details?")
        else -> listOf("Got it, thanks!", "Okay 👍", "Tell me more.")
    }
}
