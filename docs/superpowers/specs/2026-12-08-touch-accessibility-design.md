# Touch Accessibility Design

## Intent

Build an Android accessibility app named Touch with package `com.itsnomy.touch`. It helps a user scroll and click anywhere on screen without relying on touch input. Accessibility permission is required. The app supplements physical keyboard and mouse input; it does not replace it.

## Goals

- Show a virtual mouse pointer anywhere on screen.
- Move the pointer with arrow keys.
- Click at the pointer with Enter or Space.
- Click and scroll anywhere a normal app permits, without requiring a target app's accessibility nodes.
- Scroll vertically at the pointer with PageUp and PageDown.
- Show Android's power menu when Volume Up or Volume Down is pressed.
- Provide a launcher screen for accessibility permission, display-over-other-apps permission, and service status.
- Keep physical mouse clicking, scrolling, and movement working normally.

## Non-goals

- No root access, app blocking, custom power menu, scripting, text injection, horizontal scrolling, multi-display support, or target-app changes.
- No replacement of physical mouse input.
- No support for Android secure windows that reject injected gestures.
- No build of an APK in the current container unless a JDK, Gradle, and Android SDK are provided.

## Constraints

- Android app in Kotlin with Gradle. Package name `com.itsnomy.touch`. No added dependency.
- AccessibilityService requires `BIND_ACCESSIBILITY_SERVICE`, user-enabled accessibility permission, `canPerformGestures`, and `canRequestFilterKeyEvents`.
- Virtual overlay requires `SYSTEM_ALERT_WINDOW`, checked with `Settings.canDrawOverlays`.
- Power menu uses `AccessibilityService.GLOBAL_ACTION_POWER_DIALOG`; actual availability depends on Android version and device.
- Key interception depends on Android and device. Volume key filtering is not guaranteed on every ROM.
- Injected gestures cannot affect secure content or apps that block accessibility.
- Pointer stays within current display bounds. Single display only.
- The current container has no JDK, Gradle, or Android SDK commands in `PATH`.

## Approaches

1. **Virtual pointer with injected gestures (picked).** Arrow keys move a visible pointer. Enter or Space injects a tap. PageUp and PageDown inject vertical swipes. Volume keys request Android power menu. This covers apps without usable accessibility nodes. Costs overlay permission and custom pointer/gesture code. Physical mouse remains independent.
2. **Keystroke scrolling plus native mouse (not picked).** Keystrokes scroll; physical mouse clicks and scrolls. No overlay. Keyboard clicking lacks a visible pointer. Fewer permissions and less code.
3. **Android built-in keyboard/mouse navigation (not picked).** Enable system keyboard navigation. No custom injection. Support depends on each app's accessibility implementation.

The picked approach serves clicking and scrolling anywhere Android permits, at the cost of overlay permission and custom input handling.

## Key Map

| Input | Action |
|---|---|
| Arrow Left / Right / Up / Down | Move pointer |
| Enter | Click at pointer |
| Space | Click at pointer |
| PageUp | Scroll up at pointer |
| PageDown | Scroll down at pointer |
| Volume Up | Show power menu |
| Volume Down | Show power menu |
| Physical mouse buttons and wheel | Native Android behavior |

PageUp means content moves toward earlier content. PageDown means content moves toward later content. Exact scrolling still depends on the target app. This key map is proposed; approval may correct it.

## Build Design

- `MainActivity`: plain Android views; no UI framework. Buttons open accessibility settings, request overlay permission, and refresh service/permission status.
- `TouchAccessibilityService`: receives key events when Android supplies them. Handles arrows, click keys, scroll keys, and volume keys. Unhandled keys pass through.
- `PointerView`: non-focusable, non-touchable overlay. Displays a small pointer. Requests `TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCHABLE`, `FLAG_LAYOUT_IN_SCREEN`, and `FLAG_LAYOUT_NO_LIMITS`. Created only when overlay permission exists. Removed when service stops or permission is lost.
- `PointerState`: current pointer coordinates. Arrow key press moves a fixed step. Holding an arrow uses Android key repeat. Pointer updates clamp to `0..screenWidth-1` and `0..screenHeight-1`. Long key presses for other keys are not repeated by this app.
- Click: `dispatchGesture` with a short stationary tap at current pointer coordinates. No requirement for a clickable `AccessibilityNodeInfo`. Clamping does not bypass secure or app restrictions.
- Scroll: `dispatchGesture` with a short vertical swipe at current pointer coordinates. PageDown swipes upward; PageUp swipes downward. Scroll distance is a fixed value chosen by the builder, not configurable.
- Power menu: on volume key `ACTION_DOWN` with `repeatCount == 0`, call `performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)`. Consume volume key events when handling them. No dependency on key event source.
- Key events: handle relevant keys on `ACTION_DOWN`, consume matching `ACTION_UP`. Repeated arrow `ACTION_DOWN` events continue moving. Repeated volume events are not re-triggered. Other keys pass through. Only `ACTION_DOWN` is used for Enter, Space, PageUp, PageDown, and volume unless `ACTION_UP` must be consumed to balance `ACTION_DOWN`.
- Overlay permission missing: arrow, click, and scroll keys pass through without consuming events; pointer is removed or not created. Volume keys still request power menu because no overlay is needed. Pointer keys are re-enabled when `Settings.canDrawOverlays` becomes true; no key state is retained.
- Accessibility XML: describe service, request filter key events, permit gestures, listen for window-state changes, use generic feedback, register launcher settings activity, require `BIND_ACCESSIBILITY_SERVICE`. `onAccessibilityEvent` is a no-op.
- Service lifecycle: `onServiceConnected` installs key-event flag and creates pointer if permission exists. `onDestroy` removes pointer. `onInterrupt` does nothing. Re-check permissions when shown service status. No persistent user data.
- Screen bounds: read current real display metrics on each movement. Re-clamp pointer after screen changes. Pointer starts at screen center. Basic screen-change handling needs no extra permission.

## Verification

- Unit test pure pointer movement: movement in each direction, fixed step, clamping at all four edges, re-clamping after bounds change.
- Unit test key classification and scroll direction for all handled keys; verify unhandled keys pass through.
- Unit test volume events: only first `ACTION_DOWN` triggers; repeat and `ACTION_UP` do not re-trigger; volume `ACTION_UP` is consumed if matching `ACTION_DOWN` was consumed.
- Unit test gating: without overlay permission, arrow/click/scroll keys pass through and volume keys still trigger power menu.
- Build debug APK with Android SDK and JDK.
- Install on a test Android device. Enable accessibility and overlay permissions. Verify pointer, click, scroll, physical mouse, volume keys, power-menu action, service restart, and screen rotation. Verify secure-window failure is harmless.
- No runtime verification is possible in the current container without Android SDK, JDK, Gradle, and a test device.

## Left To Builder

- App icon and pointer artwork, since none was requested.
- Fixed pointer step and scroll distance, documented in code.
- Minimum SDK choice, unless the user supplies a target Android version.
- Android version and device testing outside this container.
- No claim that Android or a device will allow `GLOBAL_ACTION_POWER_DIALOG`, volume key filtering, overlay rendering, or gesture injection until tested.

## Approval

User picked approach 1. User approved this design and key map without corrections. Confirmation: "go ahead all ok".
