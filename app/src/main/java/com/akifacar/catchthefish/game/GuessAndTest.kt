package com.akifacar.catchthefish.game

/**
 * Pure logic for the Chips puzzle, following the book's three Guess and Test strategies
 * (Chapter 2, Section 2): Random, Systematic (corners in order), Inferential (fix one corner,
 * the two sides through it then need a known sum).
 * A board is an IntArray of chip values indexed by slot (0..2 corners, 3..5 side middles).
 */
object GuessAndTest {
    enum class Strategy(val title: String, val line: String) {
        Random("Random", "Place chips freely, test, adjust."),
        Systematic("Systematic", "Try the corners in order: 1·2·3, 1·2·4 ..."),
        Inferential("Inferential", "Fix one corner. Its two sides need a known sum."),
    }

    fun sideSums(level: ChipsTriangleLevel, board: IntArray) = level.sides.map { s -> s.sumOf { board[it] } }

    fun isSolved(level: ChipsTriangleLevel, board: IntArray) = sideSums(level, board).all { it == level.target }

    /** Every solving board (slot -> chip value). */
    fun solutions(level: ChipsTriangleLevel): List<IntArray> =
        permutations(level.chips).map { it.toIntArray() }.filter { isSolved(level, it) }

    /** Corner chips of a board, sorted, e.g. "1·2·3". */
    fun cornerKey(board: IntArray) = intArrayOf(board[0], board[1], board[2]).sorted().joinToString("·")

    /** Next corner triple in the book's order (1·2·3, 1·2·4, ...) that has not been tested yet. */
    fun nextCorners(level: ChipsTriangleLevel, tested: Collection<String>): String? {
        val c = level.chips.sorted()
        for (i in c.indices) for (j in i + 1 until c.size) for (k in j + 1 until c.size) {
            val key = "${c[i]}·${c[j]}·${c[k]}"
            if (key !in tested) return key
        }
        return null
    }

    data class Inference(val top: Int, val need: Int, val pairs: List<Pair<Int, Int>>)

    /**
     * The book's shortcut: put one chip on the top corner; both sides through it must then add up to
     * target - top, which leaves only a few chip pairs. Picks the smallest chip that is a corner of a solution.
     */
    fun inference(level: ChipsTriangleLevel): Inference? {
        val top = solutions(level).flatMap { listOf(it[0], it[1], it[2]) }.minOrNull() ?: return null
        val need = level.target - top
        val rest = level.chips.filter { it != top }.sorted()
        val pairs = rest.flatMapIndexed { i, a -> rest.drop(i + 1).filter { a + it == need }.map { a to it } }
        return Inference(top, need, pairs)
    }

    private fun permutations(xs: List<Int>): List<List<Int>> =
        if (xs.size <= 1) listOf(xs) else xs.flatMap { x -> permutations(xs - x).map { listOf(x) + it } }
}
