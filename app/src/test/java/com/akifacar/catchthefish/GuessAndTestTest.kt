package com.akifacar.catchthefish

import com.akifacar.catchthefish.game.ChipsTriangleLevel
import com.akifacar.catchthefish.game.GuessAndTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuessAndTestTest {
    private val ten = ChipsTriangleLevel(target = 10)
    private val eleven = ChipsTriangleLevel(target = 11)

    @Test fun bookExampleSolves() {
        // Book, Movie 2.3: 1 on top, 3 and 6 on one side, 4 and 5 on the other, 2 in the bottom middle.
        val board = intArrayOf(1, 3, 5, 6, 2, 4)
        assertTrue(GuessAndTest.isSolved(ten, board))
    }

    @Test fun inferenceMatchesBook() {
        val inf = GuessAndTest.inference(ten)!!
        assertEquals(1, inf.top)
        assertEquals(9, inf.need)
        assertEquals(listOf(3 to 6, 4 to 5), inf.pairs)
    }

    @Test fun elevenHasSolutionsAndInference() {
        assertTrue(GuessAndTest.solutions(eleven).isNotEmpty())
        val inf = GuessAndTest.inference(eleven)!!
        assertEquals(2, inf.top)
        assertEquals(listOf(3 to 6, 4 to 5), inf.pairs)
    }

    @Test fun systematicOrder() {
        assertEquals("1·2·3", GuessAndTest.nextCorners(ten, emptySet()))
        assertEquals("1·2·4", GuessAndTest.nextCorners(ten, setOf("1·2·3")))
        assertEquals("1·2·3", GuessAndTest.cornerKey(intArrayOf(3, 1, 2, 4, 5, 6)))
    }
}
