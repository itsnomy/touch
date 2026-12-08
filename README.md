# Touch

Android accessibility app. Package name `com.itsnomy.touch`. Source only; no APK is included.

## Build

Requirements: JDK 17, Android SDK, Gradle 8.2 or a generated Gradle wrapper, Android SDK Platform 34, and Android Build Tools. This container has no JDK, Gradle, Android SDK, or Android device tools in `PATH`.

The project uses Android Gradle Plugin 8.2.2, Kotlin 1.9.22, minSdk 26, targetSdk 34, compileSdk 34. It adds no runtime dependency. JUnit is used only for unit tests.

With system Gradle:

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

With a generated wrapper:

```bash
gradle wrapper --gradle-version 8.2
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Point `ANDROID_HOME` or `sdk.dir` at an Android SDK if Android Studio has not already configured it.

## Use

1. Install the debug APK.
2. Open Touch.
3. Tap `Open accessibility settings`.
4. Enable `Touch controls`.
5. Tap `Allow display over other apps`.
6. Grant display-over-other-apps permission for Touch.
7. Return to Touch. `Refresh status` should show accessibility service connected and display over other apps granted.

Volume key power menu needs accessibility permission only. Keyboard pointer keys need accessibility permission and display-over-other-apps permission. If display-over-other-apps is not granted, keyboard pointer keys pass through. If Android denies an overlay or injected gesture, Touch does not claim the action succeeded.

## Controls

- Arrow keys: move pointer
- Enter: click at pointer
- Space: click at pointer
- PageUp: scroll toward earlier content
- PageDown: scroll toward later content
- Volume Up: show power menu
- Volume Down: show power menu
- Physical mouse: normal Android click, scroll, and movement

Clicking and scrolling work only where Android permits injected accessibility gestures. Secure windows, apps that block accessibility, or apps that reject the gesture can refuse. Target scrolling direction and amount depend on the app. No horizontal scrolling is included. Power-menu access, volume key filtering, overlay rendering, and key event filtering vary by Android version, device, ROM, and key event source.

## Manual device checklist

- Enable accessibility and overlay permissions.
- Verify pointer appears at screen center.
- Move pointer with arrows; verify clamping at all four edges.
- Click with Enter and Space on buttons, links, empty areas, and apps without accessibility nodes where permitted.
- Scroll with PageUp and PageDown in a scrollable app; verify earlier/later direction.
- Verify physical mouse clicks, scrolling, and movement are unaffected.
- Trigger Volume Up and Volume Down; verify power menu on a supported device.
- Verify volume key repeat does not repeatedly open power menu.
- Verify unhandled keys still reach apps.
- Rotate screen; verify pointer re-clamps without recentering.
- Revoke overlay permission; verify pointer keys pass through and volume keys still work.
- Disable accessibility; verify overlay and key filtering stop.
- Re-enable accessibility; verify service reconnects.
- Verify secure screens fail safely.
