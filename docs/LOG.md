# Work log

Newest entry first. One line of "Next" at the top of each entry.

## 2026-12-25
Next: first game mechanic (grab, rotate, snap) driven by level data, then the tool shelf.
- Spike closed. Verified: Gradle CLI build, emulator install, 3D entities in a Stage, spatial tap and drag (injected with `pico-cli emulator input`). Not verified: plane detection (no TABLE plane seen), aerial drawing, webcam hand joints (not needed).
- Decision: keep Kotlin (Native Spatial SDK). Unity dropped.

## 2026-12-24
- Studied PICO rules and the existing research note; decided on a new project from the author's book (new project, Best/Runner-Up eligible).
- Created the repo, design doc (`docs/DESIGN.md`), PICO CLI and emulator setup, Kotlin project from the `stage` template, first spike code.
- Set up a daily watcher (`pico-watch`) for PICO developer docs changes.
- Open items for the author: Sponsor email ("is a from-scratch project new?"), portal project form after real code exists, Devpost registration, Discord connection.

## 2026-12-25 — ChipsTriangle render fix
- Chips not showing: `chipEntities.forEach { root.addChild(it) }` was commented out. Fixed.
- `adb exec-out screencap` returns a FROZEN frame on the spatial emulator (identical md5s). Use instead:
  `pico-cli capture camera reset -d emulator-5554` then
  `pico-cli capture screenshot -d emulator-5554 -o out.png --spatial --size 1920x1080`.
- `attachmentPanelComponent` set directly on a box renders inside the mesh (hidden). Put it on a child
  `Entity` offset +z just past the box face (box depth 0.02 → child z=0.012). Numbers 1–6 now visible.
- Tray moved to y=1.00, z=-0.65 so it is in view. Top slot (y=1.70) is near the top edge of the default view.

## 2026-12-25 — ChipsTriangle visual redesign
- Replaced flat unlit boxes with a lit scene: wooden board (PBR, CC0 texture Wood049 from ambientCG), brass rings
  around dark felt wells, brass rods for the triangle sides, ivory chips with bold numbers, a wooden shelf, a
  directional light with shadows, and a status pill above the board. Hover highlight on chips.
- SDK gotcha: `MeshResource.createCylinder` takes (height, radius) in practice, not (radius, height) as the docs show.
- `TextureCreateOption.colorSpace` and `Entity.parent` are not accessible from Kotlin in 6.3.4, so normal/roughness maps
  (need RAW color space) are skipped for now.
- Layout is at z=-1.3, eye height: board 1.05–1.99 m, shelf 1.15 m, status 2.05 m. Fits the default emulator view.
- polyhaven.com downloads are blocked from the agent sandbox (connection reset); ambientCG and GitHub work.
- Screenshot: docs/screens/chips-triangle-v2.png. Drag into slots still to be re-tested with the new chip entities.

## 2026-12-26 — ChipsTriangle feedback (right / wrong)
- Per action: snap click + chip "pop" (scale 1.18 -> 1) when a chip lands in a slot.
- Per side: a sum badge outside each side ("?" until full; green at the target, terracotta otherwise), felt turns
  green/terracotta, and a two-note chime when a side newly reaches the target.
- Full board, wrong (tested 700 ms after it settles): gentle decaying board shake, low two-note tone, wrong sides'
  felts turn red, status names the side and says "smaller/bigger chip". After 3 tries: corner-sum hint
  (3*target - sum(chips)).
- Solved: confetti burst (150 procedural flakes with gravity, drag, spin, fade), rising arpeggio, chips pop in
  sequence, status turns green with the number of tries.
- Sounds are synthesized with AudioTrack (no assets). Feedback helpers live in game/Feedback.kt.
- Drag fix: chips track an unsnapped finger position, so a chip no longer sticks in a slot.
- Debug autoplay: `adb shell setprop debug.ctf.autoplay solve|wrong` places the chips (debuggable builds only).
- Screens: docs/screens/chips-triangle-wrong.png, docs/screens/chips-triangle-solved.png.
- Next: "play again" after solving, re-test real drag with pico-cli input, haptics on snap.

## 2026-12-26 — ChipsTriangle drag feel, haptics, play again
- Drag: a picked chip grows to 1.08x and lifts 2 cm off the board. On drop outside a slot it glides back to its
  shelf spot (`tweenTo` in Feedback.kt).
- Haptics via `LocalHandControllerHaptic`: hover on pick-up, press on snap, a longer pulse on solve. Not verifiable
  on the emulator; test on a headset.
- "Play again" button appears under the board when solved and resets the board (`resetBoard`).
- Tested with real injected input (`pico-cli emulator input drag/tap --source eye_hand`): chips 2–6 dragged into
  the right slots with real drags; tapping "Play again" logged "board reset". The full solve screen
  (docs/screens/chips-triangle-replay.png) came from debug autoplay.
- Emulator input notes:
  - Coordinates are normalized to the 1080x1079 eye view (`pico-cli capture screenshot` without --spatial), not the
    1920x1080 spatial capture. Hit-testing needs about +0.05 on x relative to that eye view.
  - In this layout, 1 normalized unit of drag moves a chip about 2.25 m (so the chip moves faster than the pointer
    on the emulator). No headset is available, so the scale stays on the SDK's own px->m converter: SpatialDragValue
    only exposes dragAmount, the hand pose and the target (no pointer hit point), so a ray-plane mapping is not possible.
  - The first drag after a pause can go to the previously gazed chip.
  - A long upward drag from the leftmost chip sometimes stops all guest input for a minute or more (host reports
    success, app sees nothing). Restarting the app did not help immediately; it recovered on its own.
- Logs: one line on drag start and one on drop (chip, raw position, slot). The per-frame drag log is removed.

## 2026-12-26 — ChipsTriangle follows the book's Guess and Test (Chapter 2, Section 2)
- Left card: Problem 2.1 with Data / Unknown / Condition (the book's "understand the problem" step).
- Right card: the three strategies (1. Random, 2. Systematic, 3. Inferential) and a test log. Every tested full board
  is logged with its corners and side sums, marked X (like the crossed-out keys in Gallery 2.1).
- Coaching follows the book order: random guesses first; after 2 failed tests "Systematic: put 1·2·4 on the corners next"
  (next untested corner set in order); after 4 "Put 1 on top. Both its sides need 9: 3+6 or 4+5" (Image 2.1 / Movie 2.3),
  and chip 1 pops. The player can also tap a strategy to switch. Retesting the same board says "Already tested".
  The old corner-sum formula hint (not in the book) is removed.
- Look back: after solving, "Look back: can the same idea make every side 11?" with a "Sides = 11" button next to
  "Play again". The inference is computed for any target (11: put 2 on top, sides need 9).
- Logic in game/GuessAndTest.kt with unit tests (GuessAndTestTest). Autoplay modes: solve, wrong, hint, repeat.
- Verified on the emulator: hint autoplay walked Random -> Systematic -> Inferential; a real eye_hand tap on
  "Sides = 11" switched the level. The first tap after a pause went to "Play again" (known emulator input issue).
- Screens: docs/screens/chips-guess-test-hint.png, -lookback.png, -eleven.png.

- 2026-12-26: Chips Triangle cards enlarged (panels 500x600, larger fonts, shorter test-log lines). Emulator screenshot checked, no clipping.

- 2026-12-28: Tool Wall main menu (MenuStage, Techniques.kt): 3 shelves (Picture it 6, Try it 8, Reason it 8) plus intro card, wired to Guess and Test, Menu button added to the stage. Book text extracted to docs/book.txt. iBooks export (assets-src/, git-ignored) holds figures, video, audio, widgets.

- 2026-12-28: Problem lists for all 23 chapters (ProblemsStage, 130 problems from assets/problems.json, show/hide answer, 13 verified figures in assets/figures), Chapter 1 intro (IntroStage: Polya four steps, Data/Unknown/Condition), HomeStage navigation (Menu -> Intro/Problems -> Chips Triangle for problem 2.1, Back returns to the list). Debug props: debug.ctf.screen intro|ch<N>, debug.ctf.sel <index>. Figures: 23 of 36 figure problems still have none (PDF extraction matched them wrongly or found no image).
- Video + music: VideoStage (chapter 2 video only, CypressMediaPlayer), synthesized ambient pad (Music.kt) with On/Off pill, debug.ctf.screen video<N>. Touch navigation and sound unverified.
- Chapter 5 interactive: GardenRows.kt (problem 5.1, drag 5 seedlings on a 5x5 grid, two rows of three detected, rods drawn). Debug: debug.ctf.screen game5.1. Plan in docs/INTERACTIVE_PLAN.md. Waiting for Akif to confirm before chapter 6.
- Chapter 6 interactive: RiverCrossing.kt (problem 6.3 wolf/goat/cabbage, tap items and boat). Debug: debug.ctf.screen game6.3. Waiting for Akif to confirm before chapter 7.
- Chapters 3,4,7-23 interactive (Kit.kt frame + Stages1-3, RiverCrossing, GardenRows). Each is a tap-based bench on the wooden board; logic unit-tested (PuzzleLogicTest). Sheets in docs/screens/sheet*.png. Touch input unverified on emulator. Needs Akif's final check.
- 6.3 redesigned: real pictures (OpenMoji), a state diagram that grows with every trip, red dead ends, tap a box to go back. Autoplay modes solve|wrong|dead.
- 6.3 upgraded to real 3D models (Quaternius/Mint CC0 glTF: wolf, goat, cabbage, farmer, rowboat) on a tilted diorama table. Animals hop into the boat, ride across, get eaten visibly on a dead end. Diagram panel unchanged. Models in app/src/main/assets/models, credited in CREDITS.md.
- 6.3 tuning: boat scale 0.165->0.095 (was almost as wide as the river), farmer's in-boat offset scaled to match, water-shimmer drift slowed 0.04->0.012 per tick (river no longer rushes).
- 6.3 diagram + reset button fix: the state diagram now draws a green arrow from each box to the box it led to
  (Canvas overlay under the existing vertical/indented box list), matching the book's tree-with-arrows style
  (see docs/book pages ~114-119: boxes joined by green arrows, branch points split into a V, dead ends red).
  Reset button ("Start over"/"Play again") was sitting behind the tilted board and invisible; moved from
  Vector3(0, 0.98, Z+0.05) to Vector3(0, 1.30, Z+0.30), now clear of the board in both the win and dead-end
  states. Verified on the emulator with debug.ctf.autoplay solve (7-trip diagram with arrows, "Play again"
  visible) and wrong (dead-end message, "Play again" visible, no clipping).

- 2026-12-30: Every interactive problem (3.4, 4.4, 7.3-23.1) is now a 3D board with moving pieces, like 5.1 and 6.3.
  Each game has its own file in game/ (VariableBlocks, SpeedRoads, ChessSquares, TriangleDots, HandshakeRing, JugsPour,
  SquareChips, RemainderBeads, CarpetLayers, PocketMoney, TeamCourts, LochNess, LinesRegions, CubeNets, UnitChain,
  Coordinates, Collector, Sprinkler, FamilySim) and draws on Puzzle(scene = ..., benchHeight = 150): the board fills the
  wooden frame and a slim control strip stays at its foot. Shared helpers in game/Board.kt (bBox/bBall/bDisc/bRod, span,
  Panel/Pill/TapArea, Autoplay). Stages1.kt, Stages2.kt and Stages3.kt are removed.
- tweenTo (Feedback.kt) keeps a ticket per entity, so a newer move stops an older one still running (fixed riders
  jumping in 16.4).
- Back from a menu card returns to the menu; from "Play this puzzle" it returns to the problem list (Screen.Game returnTo).
- Verified on the emulator with debug.ctf.autoplay solve for every chapter (screenshots read one by one). Not verified:
  real hand/controller taps on a headset, haptics, sound.

- 2026-12-31: Main menu. Shelf panels were cut at the bottom: attachment panels taller than about 720 dp are clipped,
  so the shelves are now 700 dp with 62 dp cards. Every chapter with a game reads "Playable" (GAME_OF_CHAPTER).
  The shelves stand off the wall in wooden frames, the side ones turned 14 degrees toward the player.
  Five 3D koi (content/KoiPond.kt, built from scaled spheres, no external art) swim loops through the room:
  under the shelves, above the title, high overhead and one wide loop behind the player. Body sway and tail wag.
  The koi images in the book export look like stock photos, so they are not used in the app.
- 2026-12-31: The sphere-built koi looked like balloons, so they are replaced by the CC0 "Koi Fish" GLB from the Mint free library
  (assets/models/koi.glb, 18,828 triangles, 1.6 MB, credited in CREDITS.md). Four koi, 0.40-0.55 m long; the static mesh
  turns along its path and sways. Loading takes about 0.2 s per koi on the emulator (logcat tag CTF_KOI).
- 2026-12-31: Koi now swim with a real fish motion. The static Mint mesh is replaced by Mint's animated "Koi Fish"
  (assets/models/koi-animated.glb, CC0, skinned Body/Head/Tail1-Tail4, clips Idle, Swim, SwimFast, TurnLeft,
  TurnRight, Attack, Hit, Die). Each koi plays the looping Swim clip (0.77 s) at its own rate, 0.8x to 1.2x, through
  Entity.getAnimationResources() and playAnimation(clip.repeat(...)); logcat showed playing=true with the clip time
  advancing, and cropped frames show the tail and body bending. vinish.dev's "Koi Carp" (CC BY 4.0) was tried and
  dropped: it animates, but looks like a salmon. If no clip plays, the code wags Tail1 and Tail2 itself.
- 2026-12-31: Chapter 1 "How to Solve a Problem?" rebuilt as a VR place from the book's own content (replaces IntroStage).
  Research (VR education UX, Meta / Android XR / PICO guidance) pointed to: stationary player, short text, content on a
  table diorama, progressive reveal, audio feedback. Files: content/Book1Kit.kt (music, images, video screens, Station
  frame), Book1Data.kt (book text per section, exercises), Book1Understand.kt (cross-out, Data/Unknown/Condition trays,
  three boxes), Book1Stations.kt (pond hub and sections 1, 4, 5, 6).
  - Pond hub: the book's koi-pond video plays on the water, six lily pads open the sections (done ones get a gold flower),
    3D koi swim around, Polya's opening quote, music "Curiosity".
  - Each section: koi banner, the section's photo or video in a frame, the book page on the left (paged, no scroll),
    a wooden table with the activity, controls on the right, and the section's own music from the book.
  - S1: Interactive 1.1 and 1.2 rebuilt as a notebook on the table: tap the four steps in order, arrows draw in,
    "Correct result" / "start again"; then Guess and Test fails, choose another technique, Look for a Pattern works.
  - S2: Problems 1.1-1.3: cross out the extra words (the book's Image 1.2), own words, sort cards into 3D trays, and for
    1.3 draw a marble from one of three mislabeled boxes; 1.1 and 1.2 open their games (2.1, 6.3).
  - S3: Exercises 1.4-1.8 with the same template. S4: pick a technique token for five problems.
  - S5: a train circles a loop on the table until you switch tracks (the book's train metaphor), railroad video,
    Movie 1.1 pyramids on a small screen, train horn. S6: look back on problem 1.5 with coin stacks, rocket gallery.
  - Assets in assets/book1 (20 MB): images shrunk to 1600 px, videos re-encoded to 720p without sound, music as AAC.
  - Debug: `debug.ctf.screen intro` + `debug.ctf.station 0-6`, autoplay `solve` per station.
  - Layout (Dec 31): the book page (x -0.57) and the question panel (x 0.10) stand flat toward the player just behind
    the table (z -1.25); the question panel holds the problem text and sits right above the table's choice pieces.
    Station backdrops moved closer (z -1.60) as a theme picture. Hub: the title picture stands on the pond's far rim.
  - Layout fix 2 (Dec 31): panels are about 0.71 mm per dp. The book page is 620 x 700 dp scaled 1.25 (0.55 x 0.62 m)
    at x -0.60; the question panel stands on the back of the table (z TABLE_Z - 0.17, bottom on the table top)
    right behind the choice pieces (the train station puts it further back, behind the track). The section picture
    is only a theme: 0.45 of the book size, just behind and above the panels (y 1.99, z -1.40), plaque on top.
  - Layout fix 3 (Dec 31): symmetric stations. Two equal panels (620 x 700 dp scaled 1.25) stand mirrored at
    x -0.34 (book page) and x +0.34 (question) on the back of the table, bottoms just above the pieces; the theme
    picture is centred above them. Section 1's notebook widget is drawn inside the question panel (scaled 0.63).
  - Legibility pass (Dec 31): rule "text at least about 1 degree tall" (font >= 24 sp x distance / panel scale,
    documented in Book1Kit). Station panels scale 1.4 (centre y 1.48, just below eye height, clear of the table
    pieces), body text 25 sp, plaque and nav bars scaled 1.25. Hub: picture as wide as the pond (1.65 x 1.2 m) with
    the title text scaled 1.5; Back and Music moved from loose tags above the picture into one bar on the near rim.
  - Same-depth window (Dec 31), from the PICO OS 6 design guidelines (core content within about +-33 deg across and
    +-20 deg up/down, panels about 56 dp apart, closer reads as more important, avoid content at mixed depths): the
    section picture now stands on the same plane as the two panels (z -1.22), as a small header right above them with
    the title bar over its top edge. Panels centre y 1.40. The train station keeps the whole group behind the track.
  - Banner (Dec 31): a banner as wide as both panels replaces the plaque and the separate picture: the book's koi
    header strip with section number, title and progress dots, and the section picture or video as a 16:9 inset at
    its right end (videos play on a plane over the inset). Book citations and photo credits are no longer shown in
    the pages or on the hub; they are kept in CREDITS.md.
