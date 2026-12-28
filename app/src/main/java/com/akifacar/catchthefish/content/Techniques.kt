package com.akifacar.catchthefish.content

/** The three shelves of the Tool Wall. Chapter numbers follow the book "Catch the Fish". */
enum class Shelf(val title: String, val subtitle: String) {
    Picture("Picture it", "See the problem"),
    Try("Try it", "Test and compute"),
    Reason("Reason it", "Think it through"),
}

data class Technique(val chapter: Int, val title: String, val shelf: Shelf, val playable: Boolean = false)

object Techniques {
    /** Chapter 1 (How to Solve) is the intro card, not a shelf item. */
    val intro = Technique(1, "How to Solve", Shelf.Picture)

    val all: List<Technique> = listOf(
        Technique(5, "Draw a Picture", Shelf.Picture),
        Technique(6, "Draw a Diagram", Shelf.Picture),
        Technique(7, "Make a List / Table", Shelf.Picture),
        Technique(18, "Use a Model", Shelf.Picture),
        Technique(20, "Use Coordinates", Shelf.Picture),
        Technique(21, "Use Symmetry", Shelf.Picture),

        Technique(2, "Guess and Test", Shelf.Try, playable = true),
        Technique(3, "Use a Variable", Shelf.Try),
        Technique(4, "Solve an Equation", Shelf.Try),
        Technique(8, "Look for a Pattern", Shelf.Try),
        Technique(12, "Number Properties", Shelf.Try),
        Technique(17, "Look for a Formula", Shelf.Try),
        Technique(19, "Dimensional Analysis", Shelf.Try),
        Technique(23, "Do a Simulation", Shelf.Try),

        Technique(9, "Solve a Simpler Problem", Shelf.Reason),
        Technique(10, "Use Logic", Shelf.Reason),
        Technique(11, "Indirect Reasoning", Shelf.Reason),
        Technique(13, "Equivalent Problem", Shelf.Reason),
        Technique(14, "Work Backwards", Shelf.Reason),
        Technique(15, "Use Cases", Shelf.Reason),
        Technique(16, "Identify Subgoals", Shelf.Reason),
        Technique(22, "Extreme Cases", Shelf.Reason),
    )

    fun titleOf(chapter: Int) = if (chapter == 1) intro.title else all.first { it.chapter == chapter }.title

    fun onShelf(s: Shelf) = all.filter { it.shelf == s }
}
