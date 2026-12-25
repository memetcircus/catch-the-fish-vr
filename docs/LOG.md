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
