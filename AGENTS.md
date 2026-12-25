# Catch the Fish VR: agent guide

Read this first, then `docs/LOG.md` (what was done, in order) and `docs/DESIGN.md` (what we are building).

## What this is
A spatial puzzle game for the PICO Space Program 2027 (submission deadline 2027-02-01 12:00 PT, aim to submit by 2027-01-31).
Built from the author's own book "Catch the Fish" (M. Akif Acar). Each problem-solving technique is a physical tool on the player's desk.
Track: Native Spatial SDK (Kotlin). Categories to enter: Best Use of Agentic Workflow, Best Use of Frontier Models.

## Status
See the top of `docs/LOG.md`. Update it at the end of every working session.

## Build and run
```
export GRADLE_USER_HOME=/Volumes/Ugreen/.gradle ANDROID_HOME=$HOME/Library/Android/sdk
export JAVA_HOME=/Users/akif/Library/Java/JavaVirtualMachines/jbr-21.0.11/Contents/Home
./gradlew --no-daemon assembleDebug
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 shell pm grant com.akifacar.catchthefish com.picovr.permission.HAND_TRACKING
adb -s emulator-5554 shell pm grant com.akifacar.catchthefish com.picovr.permission.SPATIAL_DATA
adb -s emulator-5554 shell monkey -p com.akifacar.catchthefish -c android.intent.category.LAUNCHER 1
adb -s emulator-5554 logcat -d -s CTF_SPIKE
```
`adb` lives in `~/Library/Android/sdk/platform-tools`. Automated input: `PICO_HOME=/Volumes/Ugreen/pico-home pico-cli emulator input tap|drag --source eye_hand ...`.

## Environment facts
- `pico-cli setup`, `emulator create/start` fail inside the agent sandbox (file lock EPERM). Akif runs them in his own Terminal.
- The internal disk is nearly full. Heavy caches live on `/Volumes/Ugreen` (Gradle, PICO_HOME, emulator).
- Stage coordinates: origin on the floor under the user, -z forward, +y up. Use `UnlitMaterial` (Full Space has no default light).
- Interaction uses spatial gestures (tap, drag, rotate, scale) with `InteractableComponent` + `CollisionComponent`. Raw hand joints are not needed.

## Rules
- Real commits spread over time matter for the portal's "built during the competition" check. Commit working increments, push to `main`.
- No third-party brand names or logos in the app UI or video.
- Keep AI-workflow evidence: this file, `docs/LOG.md` and the commit history.
- Describe in the portal form only what is actually built.
