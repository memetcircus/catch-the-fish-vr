package com.akifacar.catchthefish.content

/*
 * Chapter 1 content, in the book's own words (OPS/content5-11.xhtml of the iBook export), cut into short pages for VR.
 * Small typos of the export are fixed ("Georga Polya was collected" -> "George Polya collected").
 */

internal const val CH1_QUOTE = "Discovering a solution to a big problem is great, but every problem has the potential for discovery. " +
    "Even if your problem is modest, if it sparks your curiosity and requires you to use your creativity, solving it alone can bring excitement and accomplishment."

internal data class Section1(val number: Int, val title: String, val banner: String)

internal val CH1_SECTIONS = listOf(
    Section1(1, "How to Solve a Problem?", "koi_header1.jpg"),
    Section1(2, "Understanding the Problem", "koi_header2.jpg"),
    Section1(3, "Exercises", "chalkboard.jpg"),
    Section1(4, "Make Plan and Choose a Technique", "koi_header4.jpg"),
    Section1(5, "Applying the Plan", "koi_header5.jpg"),
    Section1(6, "Look Back", "koi_header6.jpg"),
)

internal val S1_PAGES = listOf(
    BookText("A real problem", listOf(
        "What we usually encounter as problems at school are standardised texts with a pre-knowledge solution.",
        "However, the path to the answer to a real problem is not predetermined. There is no quick or ready-made solution. We need to use our creativity.",
    ), "tech_evolution.jpg"),
    BookText("Standing on giants", listOf(
        "When Steve Jobs introduced the first iPhone in 2007, he reinvented many technologies that were previously available separately.",
        "\"If I have seen further it is by standing on the shoulders of giants.\" - Isaac Newton",
    )),
    BookText("Polya's four steps", listOf(
        "George Polya collected the intellectual processes behind problem-solving techniques in a heuristic model and published it in \"How to Solve It\" in 1945.",
        "He defines solving a problem as four successive steps: understand the problem, make a plan, apply it, and look back.",
    ), "polya.jpg", "Photo 1.1 George Polya (Alchetron)"),
    BookText("Every step matters", listOf(
        "Passing directly to the solution without comprehending the question, or without studying the solution again, diverts us from the problem.",
        "If the result is correct, the process is complete. If it is incorrect, we go back to the beginning, reread the question and start again.",
    )),
    BookText("When a technique fails", listOf(
        "We chose \"Guess and Test\", applied it, but failed to reach the result. Then we must try a new approach.",
        "The failure of Guess and Test gave us the idea that \"Look for a Pattern\" would be better. We applied it, and this time we solved the problem.",
        "\"It is better to solve one problem in several ways than several problems in one way.\" - Polya",
    )),
)

internal val S2_PAGES = listOf(
    BookText("Two stages", listOf(
        "According to Polya, understanding a problem takes place in two stages: first become familiar with the problem, then work on it to understand it better.",
        "To understand it better, we break the problem into its main elements: the unknown, the data given, and the conditions.",
    )),
    BookText("Ask yourself", listOf(
        "Did you understand every sentence? Is there any extra or unnecessary information?",
        "Can you express the question in your own words? Do you know the data, the unknown and the conditions?",
        "Can you draw a figure or state the problem with a notation?",
    ), source = "[Mus14;p.5], [Pol04;p.33-34]"),
    BookText("Read slowly", listOf(
        "As we read, we pay attention to commas, periods and semicolons.",
        "We stop at each punctuation mark and move on to the next sentence only if we understood the part up to that mark.",
    )),
    BookText("Practice", listOf(
        "\"Solving problems is a practical art, like swimming, or playing the piano. You can learn it only by imitation and practice.\" - Polya",
        "Remember that learning starts with imitation! If an exercise is hard, reread the related parts and apply the steps the same way.",
    ), "piano_underwater.jpg"),
)

internal val S3_PAGES = listOf(
    BookText("Exercises", listOf(
        "If there is unnecessary information in the questions, remove it.",
        "Rewrite the questions in your own words. Define what the data is, what is unknown and what the condition is.",
        "State the problem using notation or a figure.",
    ), "chalkboard.jpg"),
)

internal val S4_PAGES = listOf(
    BookText("Planning is like a picnic", listOf(
        "Planning is similar to preparing what to take on a picnic, where to go, and what to cook, from previous experiences.",
        "We have to show extra effort and be careful, or we may miss things we should have included in our plan.",
    ), "picnic.jpg"),
    BookText("Have I seen it before?", listOf(
        "First we ask: \"Have I solved a similar problem before?\" We can notice a similar problem by looking at the unknown.",
        "If we recall another problem that demands the same, we can apply its solution.",
    ), source = "[Pol04;p.35]"),
    BookText("Choose the technique", listOf(
        "After we understand the problem, the most essential thing is to select one or more problem-solving techniques and make a plan.",
        "Techniques can be applied singly or in combination. A practical habit: note in a corner of the question which technique you use.",
    )),
    BookText("Now apply!", listOf(
        "Is this a \"guess and test\" question? Or does it need you to \"identify sub-goals\"?",
        "We chose the technique, and now it's time to apply!",
    ), "paper_planes.jpg", "[Pol04;p.8]"),
)

internal val S5_PAGES = listOf(
    BookText("Be patient", listOf(
        "When we start to apply our plan, we need patience: we continue to apply the technique until we reach the desired result.",
        "If we cannot get the result, the first and obvious strategy is to change our solution technique.",
    )),
    BookText("A train in a loop", listOf(
        "Trying to apply the same thing over and over will get us nowhere. This is like a train that never changes tracks.",
        "It will always stay in the same loop. It could crash after a while and cannot complete its journey.",
    ), "railroad.jpg"),
    BookText("Give it time", listOf(
        "Another strategy is to give ourselves some time. Leaving the problem for a while does not mean abandoning it.",
        "Our minds keep working in the background, and we find another way or the missing piece of the puzzle.",
    ), source = "[Pol04;p.12-13]"),
    BookText("Three principles", listOf(
        "Apply the technique until you reach the unknown.",
        "Give yourself some time. If you can't finalise, you can delay solving for a while.",
        "Be bold and start over. Often, a fresh start and a different technique will result in success.",
    ), source = "[Mus14;p.6]"),
    BookText("Movie 1.1 Great Pyramid of Giza", listOf(
        "About 2.3 million blocks of 6 million tonnes were quarried to build it in around 27 years.",
        "Kurt Mendelssohn believed that what mattered was not the pyramid but building it: it was about applying the plan.",
    ), "pyramids.jpg", "[Kurt74; p.196-197], Wikipedia"),
)

internal val S6_PAGES = listOf(
    BookText("We found an answer", listOf(
        "We understood the problem, chose and applied our technique, and found an answer. Now we should check the result.",
        "Many of us skip this step, believing that reaching the result ends the whole process.",
    )),
    BookText("Reconsider the solution", listOf(
        "Checking is reconsidering our solution. It may be long and complex; another technique might have been more creative.",
        "Then ask: \"Can we apply this solution to other problems?\" Every effort to generalise takes us one step further.",
    )),
    BookText("Key questions", listOf(
        "Is your solution correct? Did you recheck it against the data and conditions?",
        "Did you use all the data? Is there a more straightforward solution?",
        "Can you use or generalise the solution for another problem?",
    ), source = "[Mus14;p.6]"),
    BookText("Gallery 1.1 The most expensive hyphen in history", listOf(
        "In 1962 the Mariner 1 rocket had to be destroyed minutes after launch, partly because of a missing hyphen (a bar) in its guidance code.",
        "Look back again and again!",
    ), "rocket_art.jpg", "Business Insider"),
)

// ---- Understanding exercises (section 2 and 3) -----------------------------------------------------------------

/** A piece of a problem's text; [extra] = the book crosses it out as unnecessary. */
internal data class Phrase(val text: String, val extra: Boolean)

/** A Data / Unknown / Condition card; [tray] 0 = Data, 1 = Unknown, 2 = Condition, 3 = Not needed. */
internal data class DucCard(val text: String, val tray: Int)

internal data class Understand(
    val id: String, val title: String, val phrases: List<Phrase>, val ownWords: String, val cards: List<DucCard>,
    /** A game that plays this problem, if there is one. */
    val game: String? = null,
)

internal val TRAYS = listOf("Data", "Unknown", "Condition", "Not needed")

internal val UNDERSTAND = listOf(
    Understand(
        "1.1", "Chips on a triangle",
        listOf(
            Phrase("Lucy prepared an activity as in the Image 1.1", false),
            Phrase("while explaining the subject of Problem Solving Techniques.", true),
            Phrase("Accordingly, she asked her pupil Henry", true),
            Phrase("to place the chips numbered from 1 to 6 in six circular areas,", false),
            Phrase("with the sum of the numbers written on the chips on each side of the triangle being 10.", false),
            Phrase("How should Henry do this placement?", false),
        ),
        "Place the six chips in the marked blue areas. The sum of the numbers on each side of the triangle must be 10.",
        listOf(
            DucCard("Six chips and six areas", 0),
            DucCard("Place of the chips", 1),
            DucCard("Each chip is used only once, and the sum on each side must be 10", 2),
            DucCard("Lucy teaches Problem Solving Techniques", 3),
        ),
        game = "2.1",
    ),
    Understand(
        "1.2", "Farmer Joe and the river",
        listOf(
            Phrase("Farmer Joe wants to cross the river with his boat,", false),
            Phrase("his pet", true),
            Phrase("wolf, goat, and a bag of cabbage", false),
            Phrase("he bought.", true),
            Phrase("But since his boat is small, he can only carry himself and one of the things he brought with him at a time.", false),
            Phrase("The wolf will eat the goat if he takes the cabbage with him. If he leaves the cabbage with his goat, the goat will eat the cabbage.", false),
            Phrase("At least how many trips must Farmer Joe make to cross the river", false),
            Phrase("without harming his goat and the cabbage he bought?", true),
        ),
        "The wolf, the goat and the cabbage will be passed. Only one of them can be moved at a time. Goat with wolf, or cabbage with goat, will not be left alone. At least how many trips?",
        listOf(
            DucCard("Wolf, goat, cabbage, farmer", 0),
            DucCard("The least number of trips", 1),
            DucCard("Wolf with goat, or goat with cabbage, cannot be left alone; only one crosses at a time", 2),
            DucCard("The wolf is Joe's pet", 3),
        ),
        game = "6.3",
    ),
    Understand(
        "1.3", "Three mislabeled boxes",
        listOf(
            Phrase("Three boxes of yellow and/or white marbles are sold in a toy store.", true),
            Phrase("Among these boxes, there are only yellow balls in one, only white balls in another, and yellow and white balls mixed in the other.", false),
            Phrase("The boxes are labeled as yellow, white, or mixed.", false),
            Phrase("However, the shop owner realized that", true),
            Phrase("all three boxes were mislabeled,", false),
            Phrase("and he called his staff, Cem, and asked him to correct these labels.", true),
            Phrase("Since the boxes are on a high shelf, Cem cannot see the inside but can reach and take balls from them.", true),
            Phrase("If Cem can correctly label these boxes by simply taking marbles from one of them,", false),
            Phrase("which box is it?", false),
        ),
        "Among three boxes there are only yellow balls, only white balls, and mixed balls. All boxes are mislabeled. Cem can label them correctly by taking marbles from one of them. Which box is it?",
        listOf(
            DucCard("Three mislabeled boxes with yellow, white and mixed balls", 0),
            DucCard("The box", 1),
            DucCard("Marbles come from only one box, and the inside cannot be seen", 2),
            DucCard("The boxes are on a high shelf in a toy store", 3),
        ),
    ),
)

/** Section 3: the book's exercises 1.4-1.8 (strike-outs and cards are ours; the book leaves them to the reader). */
internal val EXERCISES = listOf(
    Understand(
        "1.4", "Uber driver Richard",
        listOf(
            Phrase("Uber driver Richard took action in line with the customer's request from the system and followed the following route.", true),
            Phrase("From its current location, it first reached the customer by going", false),
            Phrase("50 meters to the north, 30 meters to the west, 20 meters to the north, 50 meters to the east, and 20 meters to the south.", false),
            Phrase("How far has Richard moved from its original position in total?", false),
        ),
        "A car goes 50 m north, 30 m west, 20 m north, 50 m east and 20 m south. How far is it from where it started?",
        listOf(
            DucCard("The five legs: 50 N, 30 W, 20 N, 50 E, 20 S (metres)", 0),
            DucCard("Distance from the starting point", 1),
            DucCard("The legs are driven one after another along the compass directions", 2),
            DucCard("Richard drives for Uber", 3),
        ),
    ),
    Understand(
        "1.5", "Sue and William's coins",
        listOf(
            Phrase("Sue and William have ten cents and five cents in their pockets.", false),
            Phrase("The total money in Sue's pocket is 75 cents,", false),
            Phrase("and the money in William's is 90 cents.", false),
            Phrase("William and Sue have the same number of coins.", false),
            Phrase("Sue has as much ten cents as William's five cents.", false),
            Phrase("How many ten cents does Sue have in her pocket?", false),
        ),
        "Nothing to cross out here: every sentence is needed. Sue has 75 cents and William 90 cents in 10c and 5c coins.",
        listOf(
            DucCard("Sue 75 cents, William 90 cents, only 10c and 5c coins", 0),
            DucCard("Number of Sue's ten-cent coins", 1),
            DucCard("Same number of coins; Sue's 10c count = William's 5c count", 2),
        ),
    ),
    Understand(
        "1.6", "Wedding invitations",
        listOf(
            Phrase("For their wedding organization, Ashly and Elon", true),
            Phrase("sent colorful invitations", false),
            Phrase("to his close relatives", true),
            Phrase("and black & white invitations", false),
            Phrase("to his friends and distant relatives.", true),
            Phrase("A color wedding invitation costs 2.9 dollars, and a black & white one costs 1.9 dollars.", false),
            Phrase("20 people were invited to the wedding,", false),
            Phrase("and a total of 52 dollars was spent on the invitations.", false),
            Phrase("How many black and white wedding invitations were sent to the guests?", false),
        ),
        "20 invitations cost 52 dollars. A color one costs 2.9 and a black & white one 1.9 dollars. How many were black & white?",
        listOf(
            DucCard("20 invitations, 52 dollars; color 2.9, black & white 1.9", 0),
            DucCard("Number of black & white invitations", 1),
            DucCard("Each guest gets exactly one invitation", 2),
            DucCard("Color ones go to close relatives", 3),
        ),
    ),
    Understand(
        "1.7", "The Grand Bazaar robbery",
        listOf(
            Phrase("Billy, Henry, and Lucy", false),
            Phrase("were caught red-handed by the police while trying to rob the Grand Bazaar Jeweler.", true),
            Phrase("As a result of the cross-examination,", true),
            Phrase("it was understood that at least one suspect told the truth and at least one suspect was lying.", false),
            Phrase("Billy: I am not guilty. I got into this business fully at the push of Henry.", true),
            Phrase("He ultimately planned and organised the robbery himself.", false),
            Phrase("Henry: I admit, I planned the robbery, and it was entirely my idea.", false),
            Phrase("Lucy: The idea of the robbery is not mine.", false),
            Phrase("It's not my opinion.", true),
            Phrase("Given statements, prove why Lucy cannot be the instigator of the robbery.", false),
        ),
        "Billy says Henry planned it. Henry says he planned it. Lucy says it was not her idea. At least one tells the truth and one lies. Why can't Lucy be the planner?",
        listOf(
            DucCard("Three statements: Billy and Henry both say Henry planned it; Lucy says not her", 0),
            DucCard("Why Lucy cannot be the planner", 1),
            DucCard("At least one suspect tells the truth and at least one lies", 2),
            DucCard("They were caught at the Grand Bazaar", 3),
        ),
    ),
    Understand(
        "1.8", "Fireman Joe's buckets",
        listOf(
            Phrase("Fireman Joe wants to prepare", true),
            Phrase("two buckets marked with the letters A and B, containing some water,", false),
            Phrase("for the fire drill.", true),
            Phrase("For this, he transfers as much water from bucket A to bucket B as there is in bucket B.", false),
            Phrase("Then he takes as much water as in bucket A from bucket B and pours it into bucket A.", false),
            Phrase("Then he takes the same amount of water as in the B bucket from the A bucket and pours it into the B bucket.", false),
            Phrase("If there were 16 liters of water in both buckets in the last case,", false),
            Phrase("how many liters of water were in both buckets at the beginning?", false),
        ),
        "Buckets A and B: three pourings, each doubling the bucket it pours into. At the end both hold 16 L. How much was in each at the start?",
        listOf(
            DucCard("Three pourings; 16 L in each bucket at the end", 0),
            DucCard("Water in A and in B at the start", 1),
            DucCard("Each pouring doubles the bucket it goes into", 2),
            DucCard("It is for a fire drill", 3),
        ),
    ),
)

// ---- Section 4: choose a technique --------------------------------------------------------------------------------

internal data class TechniqueQuestion(val id: String, val ownWords: String, val options: List<String>, val good: Set<String>, val why: String)

internal val TECHNIQUE_QUESTIONS = listOf(
    TechniqueQuestion("1.1", "Place chips 1-6 so each side of the triangle adds up to 10.",
        listOf("Guess and Test", "Use Coordinates", "Do a Simulation", "Look for a Formula"), setOf("Guess and Test"),
        "Try a placement, test the sides, and use what you learn for the next try. That is chapter 2."),
    TechniqueQuestion("1.2", "Carry the wolf, the goat and the cabbage across, one at a time.",
        listOf("Use Symmetry", "Draw a Diagram", "Solve an Equation", "Extreme Cases"), setOf("Draw a Diagram"),
        "A diagram of every state (fcgw|) shows the safe trips. That is chapter 6."),
    TechniqueQuestion("1.4", "A car goes 50 N, 30 W, 20 N, 50 E, 20 S. How far is it from the start?",
        listOf("Draw a Picture", "Use Cases", "Work Backwards", "Use Coordinates"), setOf("Draw a Picture", "Use Coordinates"),
        "Draw the route on a grid (or with coordinates) and read off the distance."),
    TechniqueQuestion("1.6", "20 invitations, 2.9 or 1.9 dollars each, 52 dollars in all.",
        listOf("Use a Variable", "Use Symmetry", "Draw a Diagram", "Do a Simulation"), setOf("Use a Variable"),
        "Let x be the black & white invitations: 1.9x + 2.9(20 - x) = 52."),
    TechniqueQuestion("1.8", "Three pourings end with 16 L in each bucket. What was there at the start?",
        listOf("Look for a Pattern", "Work Backwards", "Use Coordinates", "Guess and Test"), setOf("Work Backwards"),
        "Start from 16 and 16 and undo each pouring. That is chapter 14."),
)

// ---- Section 6: look back on problem 1.5 ----------------------------------------------------------------------------

/** Coins for an answer "Sue has [t] ten-cent coins" (using Sue's 75 c and William's 5c count = t). */
internal data class CoinCheck(val sueTens: Int, val sueFives: Double, val willFives: Int, val willTens: Double) {
    val sueCoins get() = sueTens + sueFives
    val willCoins get() = willFives + willTens
    fun whole(v: Double) = kotlin.math.abs(v - Math.round(v)) < 1e-9 && v >= 0
}

internal fun coinCheck(t: Int) = CoinCheck(t, (75 - 10.0 * t) / 5, t, (90 - 5.0 * t) / 10)
