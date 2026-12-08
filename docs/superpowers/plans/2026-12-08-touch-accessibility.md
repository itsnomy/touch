# Touch Accessibility Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an Android accessibility app named Touch, package `com.itsnomy.touch`, with a virtual pointer, arrow-key movement, Enter/Space clicking, PageUp/PageDown scrolling, and Volume Up/Down power-menu access.

**Architecture:** Kotlin Android application. `TouchAccessibilityService` receives filtered key events, maintains `PointerState`, renders `PointerView`, injects tap and vertical-swipe gestures, and calls `GLOBAL_ACTION_POWER_DIALOG`. `MainActivity` opens permission screens and reports status. Pure key mapping and pointer movement are unit tested without Android runtime.

**Tech Stack:** Android, Kotlin, Gradle, JUnit 4. No runtime dependency. Android Gradle Plugin 8.2.2, Kotlin 1.9.22, Gradle 8.2, compileSdk 34, minSdk 26, targetSdk 34, JDK 17.

**Spec:** `docs/superpowers/specs/2026-12-08-touch-accessibility-design.md`

## Global Constraints

- Package name `com.itsnomy.touch`.
- Kotlin and Gradle; no added runtime dependency.
- Package name, app name, key map, permissions, gesture behavior, and scope follow `docs/superpowers/specs/2026-12-08-touch-accessibility-design.md`.
- Accessibility permission and display-over-other-apps permission are required for pointer keyboard controls; volume power menu requires accessibility permission only.
- `SYSTEM_ALERT_WINDOW` permission is requested.
- Accessibility service requires `BIND_ACCESSIBILITY_SERVICE`, `canPerformGestures`, `canRequestFilterKeyEvents`, `FLAG_REQUEST_FILTER_KEY_EVENTS`, and `GLOBAL_ACTION_POWER_DIALOG`.
- Pointer is non-focusable and non-touchable, uses `TYPE_APPLICATION_OVERLAY`, `FLAG_LAYOUT_IN_SCREEN`, `FLAG_LAYOUT_NO_LIMITS`, `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCHABLE`.
- Pointer clamps to `0..screenWidth-1`, `0..screenHeight-1`; re-clamps after bounds changes; starts centered.
- Keys: arrows move; Enter and Space click; PageUp scrolls toward earlier content; PageDown scrolls toward later content; Volume Up and Volume Down show power menu; physical mouse remains native.
- Without pointer readiness, arrow/click/scroll keys pass through; Volume Up/Down still request power menu. No key state is retained for passed-through events.
- Consumed `ACTION_DOWN` keys have matching `ACTION_UP` consumed. Unhandled keys pass through. Repeated arrow keys keep moving; repeated click/scroll/volume keys do not re-trigger. Android event streams must remain well formed.
- Repeated volume keys are not re-triggered. Volume key repeat and `ACTION_UP` do not re-trigger; `ACTION_UP` is consumed when matching `ACTION_DOWN` was consumed.
- PageUp injects downward swipe; PageDown injects upward swipe; exact target scrolling depends on app. No horizontal scrolling.
- No secure-window, app blocking, custom power menu, root, scripting, persistence, multi-display, or physical-mouse replacement.
- `dispatchGesture` return value is not proof a target responded; secure windows and apps can reject injected gestures.
- No APK build is claimed unless JDK, Gradle, Android SDK, and `gradle :app:testDebugUnitTest :app:assembleDebug` actually run successfully.
- Source comments, commits, docs, README, and PR text are plain, full sentences when used. No AI attribution. No em dash in prose.

## Review Focus

1. Unhandled keys must pass through; every consumed `ACTION_DOWN` must have matching `ACTION_UP`, not leave a stuck event stream.
2. Repeated arrow keys must move; repeated click, scroll, and volume keys must not repeatedly trigger; volume `ACTION_UP` must balance consumed `ACTION_DOWN`.
3. Pointer must clamp at left, right, top, bottom, after screen rotation, and when bounds shrink; it must not escape screen.
4. Missing overlay permission or failed pointer creation must make pointer keys pass through; Volume Up/Down power menu must still work.
5. Secure windows, apps rejecting accessibility, or `dispatchGesture` returning false must not crash; user must not be told injected action succeeded when Android or target app blocked it.
6. PageUp/PageDown direction must match earlier/later content; scrolling location must follow pointer; physical mouse must not be intercepted.
7. Power menu key filtering can vary by Android version, device, ROM, and key event source; failure must not crash.
8. Screen bounds changes must re-clamp rather than re-center; service shutdown must remove overlay and clear pressed keys.

---

### Task 1: Pointer State

**Files:**
- Create: `app/src/main/java/com/itsnomy/touch/PointerState.kt`
- Create: `app/src/test/java/com/itsnomy/touch/PointerStateTest.kt`

**Interfaces:**
- Consumes: none
- Produces: `internal class PointerState`; `x: Float`, `y: Float`, `width: Float`, `height: Float`; `fun setBounds(width: Float, height: Float): Unit`; `fun move(dx: Float, dy: Float): Unit`

- [ ] **Step 1: Write failing tests**

Test initial centering, movement in each direction, fixed-step-compatible positive and negative movement, clamping at all four edges, re-clamping after bounds shrink, re-clamping after screen rotation, zero-size bounds, non-finite input safety, unhandled independence, and retained clamped coordinates after bounds re-expand.

- [ ] **Step 2: Run test to verify it fails**

Run: `gradle :app:testDebugUnitTest --tests com.itsnomy.touch.PointerStateTest`
Expected: FAIL because `PointerState` does not exist. Not run: no JDK, Gradle, or Android SDK in container.

- [ ] **Step 3: Implement `PointerState`**

`setBounds` sanitizes non-finite values, clamps width/height to `0`, centers only on first bounds initialization, stores new bounds, re-clamps `x/y`. `move` ignores non-finite deltas, adds deltas, re-clamps. No rendering or Android types.

- [ ] **Step 4: Run test to verify it passes**

Run: `gradle :app:testDebugUnitTest --tests com.itsnomy.touch.PointerStateTest`
Expected: PASS. Not run: build tools unavailable.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/itsnomy/touch/PointerState.kt app/src/test/java/com/itsnomy/touch/PointerStateTest.kt
git commit -m "feat: add clamped pointer state"
```
Not run: no commit requested.

### Task 2: Key Mapping And Event Policy

**Files:**
- Create: `app/src/main/java/com/itsnomy/touch/TouchKeyMap.kt`
- Create: `app/src/test/java/com/itsnomy/touch/TouchKeyMapTest.kt`

**Interfaces:**
- Consumes: Android `KeyEvent` key-code and action integer constants
- Produces: `internal enum class TouchKeyAction`; `MOVE_LEFT`, `MOVE_RIGHT`, `MOVE_UP`, `MOVE_DOWN`, `CLICK`, `SCROLL_UP`, `SCROLL_DOWN`, `POWER_MENU`; `internal object TouchKeyMap`; `fun actionFor(keyCode: Int): TouchKeyAction?`; `fun shouldTriggerPowerMenu(action: Int, repeatCount: Int): Boolean`; `fun requiresOverlay(action: TouchKeyAction): Boolean`; `fun consumesWithoutOverlay(action: TouchKeyAction): Boolean`

- [ ] **Step 1: Write failing tests**

Test arrow key codes, Enter, Space, PageUp, PageDown, Volume Up, Volume Down, unhandled key codes, `shouldTriggerPowerMenu` true only for `ACTION_DOWN` + `repeatCount == 0`, `requiresOverlay` true for pointer keys, `requiresOverlay` false for `POWER_MENU`, and `consumesWithoutOverlay` false for pointer keys / true for `POWER_MENU`.

- [ ] **Step 2: Run test to verify it fails**

Run: `gradle :app:testDebugUnitTest --tests com.itsnomy.touch.TouchKeyMapTest`
Expected: FAIL because `TouchKeyMap` does not exist. Not run: no JDK, Gradle, or Android SDK.

- [ ] **Step 3: Implement `TouchKeyMap`**

Pure `when` mapping. `shouldTriggerPowerMenu(action, repeatCount) = action == KeyEvent.ACTION_DOWN && repeatCount == 0`. `requiresOverlay(action) = action != TouchKeyAction.POWER_MENU`. `consumesWithoutOverlay(action) = action == TouchKeyAction.POWER_MENU`. No Android service calls.

- [ ] **Step 4: Run test to verify it passes**

Run: `gradle :app:testDebugUnitTest --tests com.itsnomy.touch.TouchKeyMapTest`
Expected: PASS. Not run: build tools unavailable.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/itsnomy/touch/TouchKeyMap.kt app/src/test/java/com/itsnomy/touch/TouchKeyMapTest.kt
git commit -m "feat: classify touch keys"
```
Not run: no commit requested.

### Task 3: Android Project, Pointer Overlay, Accessibility Service

**Files:**
- Create: `settings.gradle`
- Create: `build.gradle`
- Create: `app/build.gradle`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/itsnomy/touch/PointerView.kt`
- Create: `app/src/main/java/com/itsnomy/touch/TouchAccessibilityService.kt`
- Create: `app/src/main/res/xml/accessibility_service_config.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `gradle/wrapper/gradle-wrapper.properties`

**Interfaces:**
- Consumes: `PointerState`, `TouchKeyMap`, `TouchKeyAction`
- Produces: `class MainActivity` later; `class TouchAccessibilityService : AccessibilityService`; `fun isConnected(): Boolean`; `internal class PointerView(context: Context) : View(context)`; Android metadata registering service and launcher activity `.MainActivity` when Task 4 adds it
- Constants: `POINTER_STEP_DP=24`, `SCROLL_DISTANCE_DP=240`, `POINTER_SIZE_DP=32`, `CLICK_DURATION_MS=50L`, `SCROLL_DURATION_MS=200L`, `POINTER_TAP...` not separate; `SCROLL_UP` / `SCROLL_DOWN` passed to `scroll`

- [ ] **Step 1: Write failing checks**

Verify no files exist. Runtime test cannot run without Android SDK. Unit tests from Tasks 1-2 remain. Service itself will be verified by Android compile plus manual runtime checklist in Task 5.

- [ ] **Step 2: Create Gradle scaffold**

Kotlin Android plugin, package `com.itsnomy.touch`, app name `Touch`, compileSdk/minSdk/targetSdk above, JDK 17, JUnit test dependency, no runtime dependency. `SYSTEM_ALERT_WINDOW`. Manifest service + launcher shell. Accessibility XML attributes listed above. `gradle-wrapper.properties` points at Gradle 8.2 binary distribution; binary `gradle-wrapper.jar` and `gradlew` are not created because no Gradle/JDK is installed; generate them with `gradle wrapper --gradle-version 8.2` when Gradle is available.

- [ ] **Step 3: Implement `PointerView`**

Draw a black-outlined white arrow pointer in a transparent 32dp view. No touch handling.

- [ ] **Step 4: Implement `TouchAccessibilityService`**

On `onServiceConnected`, set `connected=true`, preserve existing service flags, add `FLAG_REQUEST_FILTER_KEY_EVENTS`, update bounds, call `ensurePointer`. On `onDestroy`, `connected=false`, clear pressed keys, remove overlay. On `onConfigurationChanged`, update bounds and render. `onAccessibilityEvent` no-op; `onInterrupt` no-op.

`onKeyEvent` classifies only supported key codes. `ACTION_UP` returns `pressedKeys.remove(keyCode)`. `ACTION_DOWN` returns false for unhandled key action. Volume keys on first key-down call `performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)`; volume repeated key-downs do not re-trigger; consumed volume key-down/key-up events are tracked. Without `Settings.canDrawOverlays` or live pointer, pointer keys return false. With pointer ready, consume key-down. `pressedKeys.add(keyCode)`. `MOVE_LEFT`, `MOVE_RIGHT`, `MOVE_UP`, `MOVE_DOWN` move by `POINTER_STEP_DP`; arrow repeats keep moving. `CLICK` on `repeatCount==0` injects tap at current pointer. `SCROLL_UP` / `SCROLL_DOWN` on `repeatCount==0` inject vertical swipe at current pointer. Repeated click/scroll key-downs are consumed but do not re-inject in this version. `renderPointer` updates overlay `x/y`.

`ensurePointer` removes pointer if overlay permission is absent; returns existing pointer; otherwise creates `PointerView`, `WindowManager.LayoutParams`, `TYPE_APPLICATION_OVERLAY`, transparent `PixelFormat`, `Gravity.TOP or Gravity.LEFT`, `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCHABLE`, `FLAG_LAYOUT_IN_SCREEN`, `FLAG_LAYOUT_NO_LIMITS`; `windowManager.addView`. Runtime failure leaves pointer absent and returns; no app crash. `removePointer` removes attached view safely. `canUsePointer` checks overlay permission and live pointer. `updatePointerBounds` reads `resources.displayMetrics`, calls `pointerState.setBounds`, renders. `clickAtPointer` creates `Path` with `moveTo` + `lineTo` at clamped pointer; `GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, CLICK_DURATION_MS)).build()`; `dispatchGesture(gesture, null, null)`. Return value is not inspected. `scroll` creates vertical `Path`; `SCROLL_DOWN` ends at `startY - scrollDistancePx`, `SCROLL_UP` ends at `startY + scrollDistancePx`; `GestureDescription.StrokeDescription(path, 0, SCROLL_DURATION_MS)`; `dispatchGesture`. Runtime rejection cannot affect secure windows; no crash. No horizontal scrolling.

- [ ] **Step 5: Run compile check**

Run: `gradle :app:compileDebugKotlin`
Expected: PASS only after JDK, Gradle, Android SDK are installed. Not run: no build tools in container.

### Task 4: Launcher Permissions And Status

**Files:**
- Create: `app/src/main/java/com/itsnomy/touch/MainActivity.kt`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `TouchAccessibilityService.isConnected`, `Settings.canDrawOverlays`, `Settings.ACTION_ACCESSIBILITY_SETTINGS`, `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`
- Produces: `class MainActivity : Activity`; `fun requestOverlayPermission(): Unit`; `fun refreshStatus(): Unit`

- [ ] **Step 1: Implement `MainActivity`**

Plain Android views, no app framework. Title `Touch`. Instructions list key map. Buttons `Open accessibility settings`, `Allow display over other apps`, `Refresh status`. Status line reports accessibility service connected/not connected, display-over-other-apps granted/not granted. `onCreate` builds views. `onResume` refreshes. `requestOverlayPermission` checks `Settings.canDrawOverlays`; if false starts `ACTION_MANAGE_OVERLAY_PERMISSION` with `Uri.parse("package:$packageName")`. Accessibility button starts `ACTION_ACCESSIBILITY_SETTINGS`. Manifest registers `.MainActivity`, `android:exported=true`, `MAIN`, `LAUNCHER`, settings activity `com.itsnomy.touch.MainActivity`. No internet permission.

- [ ] **Step 2: Run compile check**

Run: `gradle :app:compileDebugKotlin`
Expected: PASS only after build tools and SDK are available. Not run: no build tools in container.

### Task 5: Full Verification And Handoff

**Files:**
- Create: `README.md`
- Modify: `docs/superpowers/specs/2026-12-08-touch-accessibility-design.md`

**Interfaces:**
- Consumes: completed app source
- Produces: user build and manual test instructions; accurate verification report

- [ ] **Step 1: Write README**

Build requirements JDK 17, Android SDK, Gradle 8.2, `gradle wrapper`, `./gradlew test`, `./gradlew assembleDebug`. If system Gradle exists, `gradle test`, `gradle assembleDebug`. Permission setup: install debug APK, enable Touch accessibility service, grant display over other apps. Key map. Scope: secure windows and apps can reject injection; power-menu and volume key filtering vary by device; no APK is included because build tools are unavailable. No AI attribution.

- [ ] **Step 2: Run full verification if tools exist**

Run: `gradle :app:testDebugUnitTest :app:assembleDebug`
Expected: all unit tests PASS and debug APK created. If tools are absent, run `command -v java javac gradle sdkmanager adb`, report blocked verification; do not claim success. Run static file checks. Manual device checklist in README, not claimed complete.

- [ ] **Step 3: Review against spec**

Check every requirement. Check no added runtime dependency. Check no secure-window claims. Check no event stream mismatch. Check service restart, rotation, permission revocation, key repeat, physical mouse non-interception. Check no comments invented. Check output paths.

---

## Self Review

- Spec coverage: virtual pointer, arrows, click anywhere Android permits, Enter/Space, vertical PageUp/PageDown, Volume Up/Down power menu, permissions, physical mouse, no root, secure-window limitation, service lifecycle, screen bounds, tests. No requirement omitted.
- Step scan: each implemented step names file, interface, test, command, or exact output. Conditional build steps are blocked by missing tools, not falsely passed.
- Type consistency: `PointerState`, `TouchKeyMap`, `TouchKeyAction`, `PointerView`, `TouchAccessibilityService`, `MainActivity`, method names match across tasks.
- Review Focus: tests cover pure pointer and key policy. Runtime-only failure modes are listed as manual verification and cannot be checked without Android. No test claims injected gestures overcome secure windows.
- Proportion: plan covers one small app, not independent subprojects.
- Calls made without user confirmation: Native execution because user said proceed; source can be created; APK cannot be built in current container. Fixed pointer step 24dp, scroll distance 240dp, scroll duration 200ms, click duration 50ms, minSdk 26, app name Touch. Repeated click/scroll keys are consumed but do not re-trigger; repeated arrows keep moving. PageUp/PageDown repeat handling may change only with user correction.

## Execution Status

- Android source, Gradle scaffold, launcher, accessibility service, virtual pointer, key handling, injected click/scroll gestures, power-menu trigger, permissions, docs, unit tests, source package created.
- Full verification command attempted: `gradle :app:testDebugUnitTest :app:assembleDebug`.
- Actual output: `/system/bin/sh: gradle: inaccessible or not found`, exit code `127`.
- Tool check `command -v java javac gradle sdkmanager adb || true` produced no output.
- Source-only fresh reviews found and fixed event-stream balance, per-source key tracking, stale overlay reset, pointer clamping, test correctness. No remaining Critical/Important findings in final source-only recheck.
- No unit tests, Kotlin compilation, Android lint, APK build, instrumentation test, XML machine validation, or device testing was performed. No test watched fail then pass. No runtime success is claimed.
- Source package verified by `tar -tzf` after creation.
