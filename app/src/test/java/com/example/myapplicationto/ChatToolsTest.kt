package com.example.myapplicationto

import org.junit.Assert.*
import org.junit.Test

class ChatToolsTest {
    @Test fun alternateAndRejectOccupied() {
        val first = GridGame.parse(GridGame.move(GridGame.empty, 0)!!)!!
        assertEquals("X........", first)
        assertNull(GridGame.move(first, 0))
        assertEquals("XO.......", GridGame.parse(GridGame.move(first, 1)!!))
    }

    @Test fun rejectInvalidAndFinishedBoards() {
        assertNull(GridGame.parse(GridGame.prefix + "invalid"))
        assertNull(GridGame.parse(GridGame.prefix + "OOOOOOOOO"))
        assertEquals('X', GridGame.winner("XO..XO..X"))
        assertNull(GridGame.move("XO..XO..X", 2))
    }

    @Test fun highlightsUseConversationOnly() {
        assertEquals(listOf("Meet at 7?", "OK"), highlights(listOf("Hello", "Meet at 7?", "OK")))
        assertTrue(highlights(emptyList()).isEmpty())
        assertTrue(replies("").isEmpty())
    }
}
