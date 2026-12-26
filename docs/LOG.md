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
