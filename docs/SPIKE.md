# Spike results (2026-12-24, PICO Emulator 6.3.1, Spatial SDK 6.3.4)

| Question | Result |
|---|---|
| Kotlin project builds with Gradle CLI (no Android Studio) | Yes. `./gradlew assembleDebug` works with JDK 21 and build-tools 36.0.0 |
| App installs and runs in the emulator | Yes, via adb |
| 3D entities render in a Stage | Yes. Stage origin is the floor under the user, -z is forward, +y is up. Use UnlitMaterial (Full Space has no default lighting) |
| Spatial tap on an entity | Yes. InteractableComponent + CollisionComponent + detectSpatialTapGesture. Verified with `pico-cli emulator input tap --source eye_hand` |
| Spatial drag on an entity | Yes. detectSpatialDragGesture, dragAmount in px converted with LocalPhysicalLengthConverter (dp to meters). Verified with `pico-cli emulator input drag`: the cube followed the path |
| Raw hand joints (HandTrackingProvider) | No data in eye_hand mode so far. Not needed: gestures cover interaction |
| Plane detection (TABLE) | No plane events received yet (simulated room) |

Design consequence: build interactions on spatial gestures (tap, drag, rotate, scale), which work with eye-hand input on device and can be driven from the CLI for automated tests.
