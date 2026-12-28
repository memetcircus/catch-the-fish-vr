package com.akifacar.catchthefish

import com.akifacar.catchthefish.game.couplesSafe
import com.akifacar.catchthefish.game.foldsToCube
import com.akifacar.catchthefish.game.gardenRows
import com.akifacar.catchthefish.game.writerOk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleLogicTest {
    @Test fun cubeNets() {
        assertTrue(foldsToCube(listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 1 to 2)))      // cross
        assertTrue(foldsToCube(listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 2, 3 to 2)))      // staircase
        assertTrue(foldsToCube(listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 3 to 1, 4 to 1)))      // 3-3
        assertFalse(foldsToCube(listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 3 to 0)))     // flaps on one side
        assertFalse(foldsToCube(listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1)))     // 2x2 block
        assertFalse(foldsToCube(listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 2 to 0)))     // row of five
    }

    @Test fun gardenTwoRowsOfThree() {
        assertEquals(2, gardenRows(listOf(0 to 0, 1 to 1, 2 to 2, 0 to 2, 2 to 0)).size)
        assertEquals(1, gardenRows(listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0)).size)
    }

    @Test fun pairings() {
        val w = listOf(
            setOf("Detroit", "Charlotte", "Atlanta", "San Antonio"),
            setOf("El Paso", "Atlanta", "Minnesota", "Charlotte"),
            setOf("San Antonio", "Minnesota", "Atlanta", "Houston"),
        )
        val book = listOf("Charlotte" to "Houston", "Atlanta" to "Falcon", "Detroit" to "Minnesota", "San Antonio" to "El Paso")
        assertTrue(w.all { writerOk(it, book) })
        assertFalse(w.all { writerOk(it, listOf("Atlanta" to "Charlotte") + book.drop(2) + ("Falcon" to "Houston")) })
    }

    @Test fun couples() {
        assertTrue(couplesSafe(listOf(0, 3, 4, 1)))   // two couples together
        assertFalse(couplesSafe(listOf(0, 4)))        // wife 2 with man 1
        assertTrue(couplesSafe(listOf(3, 4, 5)))      // wives alone
    }
}
